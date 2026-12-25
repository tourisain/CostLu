package com.tourisain.costlu

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.view.WindowInsets
import android.view.WindowManager
import android.view.inputmethod.InputMethodManager
import android.widget.FrameLayout
import android.widget.Toast
import com.tourisain.costlu.data.Record
import com.tourisain.costlu.data.RecordStore
import com.tourisain.costlu.ui.AboutDialog
import com.tourisain.costlu.ui.BackdropView
import com.tourisain.costlu.ui.ConfirmDialog
import com.tourisain.costlu.ui.DetailScreen
import com.tourisain.costlu.ui.EditorScreen
import com.tourisain.costlu.ui.HomeScreen
import com.tourisain.costlu.ui.SettingsSheet
import com.tourisain.costlu.ui.dp
import com.tourisain.costlu.ui.formatDate
import java.util.concurrent.Executors
import kotlin.math.max

class MainActivity : Activity(), EditorScreen.EditorHost {
    private lateinit var root: FrameLayout
    private lateinit var contentHost: FrameLayout
    private lateinit var overlayHost: FrameLayout
    private lateinit var backdrop: BackdropView
    private lateinit var store: RecordStore

    private var records: List<Record> = emptyList()
    private var current: View? = null
    private var home: HomeScreen? = null
    private var detail: DetailScreen? = null
    private var editor: EditorScreen? = null

    private var settingsSheet: SettingsSheet? = null
    private var aboutDialog: AboutDialog? = null
    private var confirmDialog: ConfirmDialog? = null

    private var pendingEditor: EditorScreen? = null
    private var pendingPhotoId: String? = null
    private var pendingPhotoSide = 0

    private val io = Executors.newSingleThreadExecutor()
    private val requestPhoto = 41
    private val requestExport = 42
    private val requestImport = 43

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        store = RecordStore(this)
        records = sorted(store.load())
        setupWindow()
        buildRoot()
        setContentView(root)
        applySystemBarIcons()
        showHome(animate = false)
    }

    override fun onDestroy() {
        io.shutdownNow()
        super.onDestroy()
    }

    override fun onResume() {
        super.onResume()
        applySystemBarIcons()
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        when {
            aboutDialog != null -> aboutDialog?.dismiss()
            confirmDialog != null -> confirmDialog?.dismiss()
            settingsSheet != null -> settingsSheet?.dismiss()
            editor != null -> requestCloseEditor()
            detail != null -> showHome()
            else -> moveTaskToBack(true)
        }
    }

    override fun openPhotoPicker(recordId: String, side: Int) {
        pendingEditor = editor
        pendingPhotoId = recordId
        pendingPhotoSide = side
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "image/*"
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        runCatching { startActivityForResult(intent, requestPhoto) }
            .onFailure {
                pendingEditor = null
                pendingPhotoId = null
                pendingPhotoSide = 0
                toast("没有可用的相册")
            }
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        val uri = data?.data
        when (requestCode) {
            requestPhoto -> {
                val target = pendingEditor
                val id = pendingPhotoId
                val side = pendingPhotoSide
                pendingEditor = null
                pendingPhotoId = null
                pendingPhotoSide = 0
                if (resultCode != RESULT_OK || uri == null || target == null || id == null) return
                io.execute {
                    val name = runCatching { store.importPhoto(uri, id) }.getOrNull()
                    runOnUiThread {
                        if (isFinishing || isDestroyed) return@runOnUiThread
                        if (name == null) {
                            toast("无法读取这张图片")
                        } else if (editor !== target) {
                            store.deletePhoto(name)
                        } else {
                            target.setPhoto(side, name)
                        }
                    }
                }
            }
            requestExport -> {
                if (resultCode != RESULT_OK || uri == null) return
                io.execute {
                    val result = runCatching { store.exportBackup(uri) }
                    runOnUiThread {
                        if (isFinishing || isDestroyed) return@runOnUiThread
                        result.onSuccess { count -> toast("已导出 $count 件收藏") }
                            .onFailure { toast(it.message ?: "导出失败") }
                    }
                }
            }
            requestImport -> {
                if (resultCode != RESULT_OK || uri == null) return
                io.execute {
                    val result = runCatching { store.importBackup(uri) }
                    runOnUiThread {
                        if (isFinishing || isDestroyed) return@runOnUiThread
                        result.onSuccess { count ->
                            records = sorted(store.load())
                            showHome()
                            Haptics.success(this)
                            toast("已导入 $count 件收藏")
                        }.onFailure {
                            toast(it.message ?: "导入失败")
                        }
                    }
                }
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) applySystemBarIcons()
    }

    private fun setupWindow() {
        window.statusBarColor = Color.TRANSPARENT
        window.navigationBarColor = Color.TRANSPARENT
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
            window.isStatusBarContrastEnforced = false
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes = window.attributes.apply {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            window.setDecorFitsSystemWindows(false)
        } else {
            @Suppress("DEPRECATION")
            window.decorView.systemUiVisibility =
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
                    View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
                    View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
        }
        window.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(0xFFF4F2EB.toInt()))
    }

    private fun applySystemBarIcons() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val mask = android.view.WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS or
                android.view.WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS
            window.insetsController?.setSystemBarsAppearance(mask, mask)
        } else {
            @Suppress("DEPRECATION")
            window.decorView.systemUiVisibility =
                window.decorView.systemUiVisibility or
                    View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or
                    View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
        }
    }

    private fun buildRoot() {
        root = FrameLayout(this)
        backdrop = BackdropView(this)
        root.addView(
            backdrop,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            ),
        )

        contentHost = FrameLayout(this)
        overlayHost = FrameLayout(this)
        root.addView(
            contentHost,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            ),
        )
        root.addView(
            overlayHost,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            ),
        )

        root.setOnApplyWindowInsetsListener { _, insets ->
            val top: Int
            val bottom: Int
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val bars = insets.getInsets(WindowInsets.Type.systemBars())
                val ime = insets.getInsets(WindowInsets.Type.ime())
                top = bars.top
                bottom = max(bars.bottom, ime.bottom)
            } else {
                @Suppress("DEPRECATION")
                top = insets.systemWindowInsetTop
                @Suppress("DEPRECATION")
                bottom = insets.systemWindowInsetBottom
            }
            contentHost.setPadding(0, top, 0, bottom)
            overlayHost.setPadding(0, top, 0, bottom)
            insets
        }
    }

    private fun sorted(list: List<Record>): List<Record> =
        list.sortedWith(compareByDescending<Record> { it.date }.thenByDescending { it.updatedAt })

    private fun showScreen(view: View, forward: Boolean = true) {
        hideKeyboard()
        contentHost.removeAllViews()
        contentHost.addView(
            view,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            ),
        )
        current = view
        val distance = dp(if (forward) 16f else -10f).toFloat()
        view.alpha = 0f
        view.translationY = distance
        view.animate()
            .alpha(1f)
            .translationY(0f)
            .setDuration(280L)
            .setInterpolator(android.view.animation.DecelerateInterpolator())
            .start()
    }

    private fun showHome(animate: Boolean = true) {
        editor = null
        detail = null
        val screen = HomeScreen(
            this,
            onOpen = { record -> showDetail(record) },
            onAdd = { showEditor(null) },
            onSettings = { openSettings() },
        )
        screen.render(records)
        home = screen
        if (animate) showScreen(screen, forward = false) else {
            contentHost.removeAllViews()
            contentHost.addView(screen, FrameLayout.LayoutParams(-1, -1))
            current = screen
        }
    }

    private fun showDetail(record: Record) {
        editor = null
        val screen = DetailScreen(
            this,
            store,
            onBack = { showHome() },
            onEdit = { showEditor(it) },
        )
        screen.render(record)
        detail = screen
        showScreen(screen)
    }

    private fun showEditor(existing: Record?) {
        detail = null
        val screen = EditorScreen(
            this,
            store,
            existing,
            onCancel = { requestCloseEditor() },
            onSave = { saveRecord(it) },
            onDelete = { confirmDelete(it) },
        )
        editor = screen
        showScreen(screen)
    }

    private fun requestCloseEditor() {
        val currentEditor = editor ?: return
        if (!currentEditor.hasUnsavedChanges()) {
            discardEditor()
            return
        }
        confirm(
            title = "放弃这次编辑？",
            message = "尚未保存的内容会消失。",
            confirmLabel = "放弃",
            danger = true,
            onConfirm = { discardEditor() },
        )
    }

    private fun discardEditor() {
        val currentEditor = editor
        val original = currentEditor?.originalRecord()
        editor = null
        if (currentEditor != null) {
            val current = currentEditor.currentPhotoNames().filterNotNull().toSet()
            val original = currentEditor.originalPhotoNames().filterNotNull().toSet()
            (current - original).forEach { store.deletePhoto(it) }
        }
        hideKeyboard()
        if (original != null) showDetail(original) else showHome()
    }

    private fun saveRecord(record: Record) {
        val oldEditor = editor
        val oldPhotos = oldEditor?.originalPhotoNames().orEmpty().filterNotNull().toSet()
        val list = records.toMutableList()
        val index = list.indexOfFirst { it.id == record.id }
        if (index >= 0) list[index] = record else list.add(record)
        val next = sorted(list)
        runCatching { store.save(next) }
            .onFailure {
                toast("保存失败")
                return
            }
        records = next
        val newPhotos = listOfNotNull(record.photo, record.photoBack).toSet()
        (oldPhotos - newPhotos).forEach { store.deletePhoto(it) }
        editor = null
        Haptics.success(this)
        showDetail(record)
    }

    private fun confirmDelete(record: Record) {
        confirm(
            title = "删除这件收藏？",
            message = "「${record.title}」与它的影像会从本机移除，无法撤销。",
            confirmLabel = "删除",
            danger = true,
            onConfirm = {
                val draftPhotos = editor?.currentPhotoNames().orEmpty().filterNotNull()
                val next = records.filterNot { it.id == record.id }
                if (runCatching { store.save(next) }.isSuccess) {
                    records = next
                    editor = null
                    (draftPhotos + listOfNotNull(record.photo, record.photoBack))
                        .distinct()
                        .forEach { store.deletePhoto(it) }
                    Haptics.success(this)
                    showHome()
                } else {
                    toast("删除失败，请稍后重试")
                }
            },
        )
    }

    private fun openSettings() {
        val sheet = SettingsSheet(
            this,
            onExport = {
                settingsSheet?.dismiss()
                root.postDelayed({ launchExport() }, 230L)
            },
            onImport = {
                settingsSheet?.dismiss()
                root.postDelayed({
                    confirm(
                        title = "导入备份？",
                        message = "当前全部收藏会被备份中的内容替换。",
                        confirmLabel = "选择备份",
                        danger = true,
                        onConfirm = { launchImport() },
                    )
                }, 230L)
            },
            onAbout = {
                settingsSheet?.dismiss()
                root.postDelayed({ openAbout() }, 230L)
            },
            onDismissed = { settingsSheet = null },
        )
        settingsSheet = sheet
        overlayHost.removeAllViews()
        overlayHost.addView(sheet, FrameLayout.LayoutParams(-1, -1))
        sheet.show()
    }

    private fun openAbout() {
        val version = runCatching {
            packageManager.getPackageInfo(packageName, 0).versionName
        }.getOrNull() ?: "1.0.0"
        val dialog = AboutDialog(
            this,
            version,
            onDismissed = { aboutDialog = null },
        )
        aboutDialog = dialog
        overlayHost.removeAllViews()
        overlayHost.addView(dialog, FrameLayout.LayoutParams(-1, -1))
        dialog.show()
    }

    private fun confirm(
        title: String,
        message: String,
        confirmLabel: String,
        danger: Boolean,
        onConfirm: () -> Unit,
    ) {
        val dialog = ConfirmDialog(
            this,
            title,
            message,
            confirmLabel,
            danger,
            onConfirm = {
                confirmDialog = null
                onConfirm()
            },
            onCancel = { confirmDialog = null },
        )
        confirmDialog = dialog
        overlayHost.removeAllViews()
        overlayHost.addView(dialog, FrameLayout.LayoutParams(-1, -1))
    }

    private fun launchExport() {
        val name = "CostLu-backup-${formatDate(System.currentTimeMillis()).replace(".", "")}.zip"
        val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "application/zip"
            putExtra(Intent.EXTRA_TITLE, name)
        }
        runCatching { startActivityForResult(intent, requestExport) }
            .onFailure { toast("没有可用的文件应用") }
    }

    private fun launchImport() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "*/*"
            putExtra(
                Intent.EXTRA_MIME_TYPES,
                arrayOf("application/zip", "application/x-zip-compressed", "application/octet-stream"),
            )
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        runCatching { startActivityForResult(intent, requestImport) }
            .onFailure { toast("没有可用的文件应用") }
    }

    private fun hideKeyboard() {
        val imm = getSystemService(INPUT_METHOD_SERVICE) as? InputMethodManager ?: return
        imm.hideSoftInputFromWindow(root.windowToken, 0)
        currentFocus?.clearFocus()
    }

    private fun toast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }
}