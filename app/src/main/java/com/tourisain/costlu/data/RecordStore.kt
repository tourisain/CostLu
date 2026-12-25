package com.tourisain.costlu.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * Local-only archive. One JSON document plus a folder of compressed photos.
 * All writes are atomic; backups are portable ZIP files.
 */
class RecordStore(private val context: Context) {
    private val dataFile = File(context.filesDir, "costlu.json")
    private val backupFile = File(context.filesDir, "costlu.json.bak")
    private val photoDir = File(context.filesDir, "photos")

    @Synchronized
    fun load(): List<Record> {
        val primary = if (dataFile.isFile) parse(dataFile) else null
        if (primary != null) return primary
        return if (backupFile.isFile) parse(backupFile) ?: emptyList() else emptyList()
    }

    private fun parse(file: File): List<Record>? = runCatching {
        val root = JSONObject(file.readText())
        val array = root.optJSONArray("records") ?: JSONArray()
        buildList {
            for (i in 0 until array.length()) {
                runCatching { Record.fromJson(array.getJSONObject(i)) }
                    .getOrNull()
                    ?.let { add(it) }
            }
        }
    }.getOrNull()

    @Synchronized
    fun save(records: List<Record>) {
        dataFile.parentFile?.mkdirs()
        val root = JSONObject().apply {
            put("schema", SCHEMA)
            put("savedAt", System.currentTimeMillis())
            put("records", JSONArray().apply {
                records.forEach { put(it.toJson()) }
            })
        }
        if (dataFile.isFile) {
            runCatching { dataFile.copyTo(backupFile, overwrite = true) }
        }
        val temp = File(dataFile.parentFile, dataFile.name + ".tmp")
        temp.writeText(root.toString(2))
        if (!temp.renameTo(dataFile)) {
            dataFile.writeText(root.toString(2))
            temp.delete()
        }
    }

    fun photoFile(name: String?): File? {
        if (name.isNullOrBlank()) return null
        val file = File(photoDir, name)
        return runCatching {
            val canonical = file.canonicalFile
            val root = photoDir.canonicalFile
            if (canonical.path.startsWith(root.path + File.separator) && canonical.isFile) canonical else null
        }.getOrNull()
    }

    /** Copies a gallery image into the private archive, downsampled and upright. */
    fun importPhoto(uri: Uri, recordId: String): String? {
        photoDir.mkdirs()
        val bitmap = runCatching { decodeUpright(uri) }.getOrNull() ?: return null
        // A unique name keeps an unsaved replacement from overwriting the
        // image still referenced by the stored record.
        val name = "$recordId-${UUID.randomUUID().toString().take(8)}.jpg"
        val temp = File(photoDir, "$name.tmp")
        val target = File(photoDir, name)
        return runCatching {
            FileOutputStream(temp).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)
            }
            if (target.exists()) target.delete()
            if (!temp.renameTo(target)) {
                temp.copyTo(target, overwrite = true)
                temp.delete()
            }
            name
        }.getOrElse {
            temp.delete()
            null
        }.also {
            bitmap.recycle()
        }
    }

    @Synchronized
    fun deletePhoto(name: String?) {
        photoFile(name)?.delete()
    }

    @Synchronized
    fun exportBackup(uri: Uri): Int {
        val records = load()
        val root = JSONObject().apply {
            put("schema", SCHEMA)
            put("exportedAt", System.currentTimeMillis())
            put("records", JSONArray().apply { records.forEach { put(it.toJson()) } })
        }
        val output = context.contentResolver.openOutputStream(uri)
            ?: throw IllegalStateException("无法写入所选文件")
        output.use { stream ->
            ZipOutputStream(BufferedOutputStream(stream)).use { zip ->
                zip.putNextEntry(ZipEntry("costlu.json"))
                zip.write(root.toString(2).toByteArray(Charsets.UTF_8))
                zip.closeEntry()
                for (record in records) {
                    val sides = listOfNotNull(record.photo, record.photoBack).distinct()
                    for (side in sides) {
                        val file = photoFile(side) ?: continue
                        zip.putNextEntry(ZipEntry("photos/${file.name}"))
                        file.inputStream().use { it.copyTo(zip) }
                        zip.closeEntry()
                    }
                }
            }
        }
        return records.size
    }

    @Synchronized
    fun importBackup(uri: Uri): Int {
        val temp = File(context.cacheDir, "costlu-import-${System.currentTimeMillis()}")
        temp.mkdirs()
        try {
            val input = context.contentResolver.openInputStream(uri)
                ?: throw IllegalStateException("无法读取所选文件")
            input.use { stream -> unzipSafely(stream, temp) }

            val manifestFile = File(temp, "costlu.json")
            if (!manifestFile.isFile) throw IllegalStateException("备份中缺少 costlu.json")
            val root = JSONObject(manifestFile.readText())
            val array = root.optJSONArray("records") ?: throw IllegalStateException("备份数据为空")

            val parsed = buildList {
                for (i in 0 until array.length()) {
                    runCatching { Record.fromJson(array.getJSONObject(i)) }.getOrNull()?.let { add(it) }
                }
            }
            if (parsed.isEmpty() && array.length() > 0) {
                throw IllegalStateException("备份数据无法识别")
            }

            fun importSide(sourceName: String?, id: String, suffix: String): String? {
                if (sourceName.isNullOrBlank()) return null
                val source = File(temp, "photos/${File(sourceName).name}")
                if (!source.isFile) return null
                photoDir.mkdirs()
                val name = "$id-$suffix.jpg"
                source.copyTo(File(photoDir, name), overwrite = true)
                return name
            }

            val usedIds = mutableSetOf<String>()
            val imported = parsed.map { record ->
                val id = if (usedIds.add(record.id)) record.id else UUID.randomUUID().toString()
                record.copy(
                    id = id,
                    photo = importSide(record.photo, id, "front"),
                    photoBack = importSide(record.photoBack, id, "back"),
                    updatedAt = if (record.updatedAt > 0L) record.updatedAt else System.currentTimeMillis(),
                    createdAt = if (record.createdAt > 0L) record.createdAt else System.currentTimeMillis(),
                )
            }

            val previous = load()
            try {
                save(imported)
                cleanupPhotos(imported)
            } catch (error: Exception) {
                runCatching { save(previous) }
                throw error
            }
            return imported.size
        } catch (error: Exception) {
            throw IllegalArgumentException(error.message ?: "无法导入备份")
        } finally {
            temp.deleteRecursively()
        }
    }

    private fun cleanupPhotos(records: List<Record>) {
        val keep = records.flatMap { listOfNotNull(it.photo, it.photoBack) }.toSet()
        photoDir.listFiles()?.forEach { file ->
            if (file.isFile && file.name !in keep) file.delete()
        }
    }

    private fun unzipSafely(input: InputStream, dest: File) {
        val destPath = dest.canonicalPath + File.separator
        var entries = 0
        var total = 0L
        ZipInputStream(BufferedInputStream(input)).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                if (++entries > MAX_ENTRIES) throw IllegalStateException("备份条目过多")
                if (entry.isDirectory) {
                    zip.closeEntry()
                    continue
                }
                val out = File(dest, entry.name).canonicalFile
                if (!out.path.startsWith(destPath)) {
                    throw IllegalStateException("备份包含非法路径")
                }
                out.parentFile?.mkdirs()
                FileOutputStream(out).use { target ->
                    val buffer = ByteArray(16 * 1024)
                    var written = 0L
                    while (true) {
                        val read = zip.read(buffer)
                        if (read <= 0) break
                        written += read
                        total += read
                        if (written > MAX_ENTRY_BYTES || total > MAX_TOTAL_BYTES) {
                            throw IllegalStateException("备份文件过大")
                        }
                        target.write(buffer, 0, read)
                    }
                }
                zip.closeEntry()
            }
        }
    }

    private fun decodeUpright(uri: Uri): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, bounds)
        }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        var sample = 1
        while (bounds.outWidth / sample > MAX_PHOTO_EDGE || bounds.outHeight / sample > MAX_PHOTO_EDGE) {
            sample *= 2
        }
        val options = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val bitmap = context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, options)
        } ?: return null

        val orientation = runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL,
                )
            } ?: ExifInterface.ORIENTATION_NORMAL
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
        }
        if (matrix.isIdentity) return bitmap
        return runCatching {
            Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
                .also { rotated -> if (rotated !== bitmap) bitmap.recycle() }
        }.getOrDefault(bitmap)
    }

    private companion object {
        const val SCHEMA = 1
        const val MAX_PHOTO_EDGE = 2000
        const val MAX_ENTRIES = 2000
        const val MAX_ENTRY_BYTES = 24L * 1024L * 1024L
        const val MAX_TOTAL_BYTES = 320L * 1024L * 1024L
    }
}