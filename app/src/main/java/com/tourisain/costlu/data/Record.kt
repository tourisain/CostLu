package com.tourisain.costlu.data

import org.json.JSONObject
import java.util.UUID

enum class Kind(
    val wire: String,
    val zh: String,
    val en: String,
    val categories: List<String>,
) {
    CERTIFICATE(
        "certificate", "证件", "CERTIFICATE",
        listOf("身份", "出行", "驾驶", "学历", "职业", "房产", "保险", "其他"),
    ),
    RECEIPT(
        "receipt", "收据", "RECEIPT",
        listOf("购物", "餐饮", "交通", "医疗", "教育", "住宿", "服务", "其他"),
    );

    companion object {
        fun fromWire(value: String?): Kind =
            entries.firstOrNull { it.wire == value } ?: CERTIFICATE
    }
}

data class Record(
    val id: String,
    val kind: Kind,
    val category: String,
    val title: String,
    val issuer: String,
    val number: String,
    val date: Long,
    val expiry: Long?,
    val amountCents: Long?,
    val notes: String,
    val photo: String?,
    val createdAt: Long,
    val updatedAt: Long,
    /** Optional reverse side of the same document or receipt. */
    val photoBack: String? = null,
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("kind", kind.wire)
        put("category", category)
        put("title", title)
        put("issuer", issuer)
        put("number", number)
        put("date", date)
        put("expiry", expiry ?: JSONObject.NULL)
        put("amountCents", amountCents ?: JSONObject.NULL)
        put("notes", notes)
        put("photo", photo ?: JSONObject.NULL)
        put("photoBack", photoBack ?: JSONObject.NULL)
        put("createdAt", createdAt)
        put("updatedAt", updatedAt)
    }

    companion object {
        fun fromJson(obj: JSONObject): Record {
            val kind = Kind.fromWire(obj.optString("kind"))
            return Record(
                id = obj.optString("id").ifBlank { UUID.randomUUID().toString() },
                kind = kind,
                category = obj.optString("category").ifBlank { kind.categories.first() },
                title = obj.optString("title"),
                issuer = obj.optString("issuer"),
                number = obj.optString("number"),
                date = obj.optLong("date", System.currentTimeMillis()),
                expiry = if (obj.isNull("expiry")) null else obj.optLong("expiry").takeIf { it > 0L },
                amountCents = if (obj.isNull("amountCents")) null else obj.optLong("amountCents"),
                notes = obj.optString("notes"),
                photo = if (obj.isNull("photo")) null else obj.optString("photo").takeIf { it.isNotBlank() },
                createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
                updatedAt = obj.optLong("updatedAt", System.currentTimeMillis()),
                photoBack = if (obj.isNull("photoBack")) null else obj.optString("photoBack").takeIf { it.isNotBlank() },
            )
        }

        fun create(
            kind: Kind,
            category: String,
            title: String,
            issuer: String,
            number: String,
            date: Long,
            expiry: Long?,
            amountCents: Long?,
            notes: String,
            photo: String?,
            photoBack: String? = null,
        ): Record {
            val now = System.currentTimeMillis()
            return Record(
                id = UUID.randomUUID().toString(),
                kind = kind,
                category = category,
                title = title,
                issuer = issuer,
                number = number,
                date = date,
                expiry = expiry,
                amountCents = amountCents,
                notes = notes,
                photo = photo,
                createdAt = now,
                updatedAt = now,
                photoBack = photoBack,
            )
        }
    }
}