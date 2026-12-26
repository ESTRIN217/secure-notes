package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import org.json.JSONArray
import org.json.JSONObject

@Entity(tableName = "notes", indices = [androidx.room.Index(value = ["parentId"])])
data class Note(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val content: String,
    val isEncrypted: Boolean = false,
    val salt: String = "",
    val iv: String = "",
    val lastModified: Long = System.currentTimeMillis(),
    val tagsJson: String = "[]",
    val backgroundColor: Int? = null,
    val backgroundImagePath: String? = null,
    val isArchived: Boolean = false,
    val isFavorite: Boolean = false,
    val categoryId: String? = null,
    val isPinned: Boolean = false,
    val isDeleted: Boolean = false,
    val deletedAt: Long = 0,
    val parentId: Int? = null,
    val sortOrder: Int = 0
)

fun Note.parseTags(): List<String> {
    return try {
        val arr = JSONArray(tagsJson)
        List(arr.length()) { arr.optString(it) }
    } catch (e: Exception) {
        emptyList()
    }
}

fun Note.toJson(): JSONObject = JSONObject().apply {
    put("id", id)
    put("title", title)
    put("content", content)
    put("isEncrypted", isEncrypted)
    put("salt", salt)
    put("iv", iv)
    put("lastModified", lastModified)
    put("tagsJson", tagsJson)
    put("isArchived", isArchived)
    put("isFavorite", isFavorite)
    put("isPinned", isPinned)
    put("isDeleted", isDeleted)
    put("deletedAt", deletedAt)
    put("backgroundColor", backgroundColor)
    put("backgroundImagePath", backgroundImagePath ?: "")
    put("categoryId", categoryId)
    parentId?.let { put("parentId", it) }
    put("sortOrder", sortOrder)
}

/**
 * La inversa de [toJson]: reconstruye la fila tal como se guardó, sin reinterpretar nada.
 *
 * La usa la restauración de copias: el `content` de una nota cifrada es ciphertext y hay que
 * escribirlo igual, no volver a cifrarlo. Un campo ausente cae a su valor por defecto de la fila.
 */
fun noteFromJson(obj: JSONObject): Note = Note(
    id = obj.optInt("id", 0),
    title = obj.optString("title", ""),
    content = obj.optString("content", ""),
    isEncrypted = obj.optBoolean("isEncrypted", false),
    salt = obj.optString("salt", ""),
    iv = obj.optString("iv", ""),
    lastModified = obj.optLong("lastModified", System.currentTimeMillis()),
    tagsJson = obj.optString("tagsJson", "[]"),
    backgroundColor = if (obj.has("backgroundColor") && !obj.isNull("backgroundColor")) {
        obj.optInt("backgroundColor")
    } else null,
    backgroundImagePath = obj.optString("backgroundImagePath", "").ifEmpty { null },
    isArchived = obj.optBoolean("isArchived", false),
    isFavorite = obj.optBoolean("isFavorite", false),
    categoryId = obj.optString("categoryId", "").ifEmpty { null },
    isPinned = obj.optBoolean("isPinned", false),
    isDeleted = obj.optBoolean("isDeleted", false),
    deletedAt = obj.optLong("deletedAt", 0),
    parentId = if (obj.has("parentId") && !obj.isNull("parentId")) obj.optInt("parentId") else null,
    sortOrder = obj.optInt("sortOrder", 0)
)

fun Note.cleanedTags(): List<String> = tagsJson
    .replace("[", "")
    .replace("]", "")
    .replace("\"", "")
    .split(",")
    .map { it.trim() }
    .filter { it.isNotEmpty() }

@Entity(tableName = "tags")
data class Tag(
    @PrimaryKey val name: String,
    val colorHex: String = "#7E57C2"
)

fun Tag.toJson(): JSONObject = JSONObject().apply {
    put("name", name)
    put("colorHex", colorHex)
}
