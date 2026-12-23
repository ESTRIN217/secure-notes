package com.example.util.export

import android.content.Context
import android.net.Uri
import android.util.Log
import android.widget.Toast
import androidx.core.content.FileProvider
import com.example.R
import com.example.data.backup.RawBackup
import com.example.data.model.DecryptedNote
import com.example.data.model.Note
import com.example.util.BackupAttachmentHelper
import com.example.util.Exporter
import java.io.File

/**
 * Export JSON crudo de notas (v3): la **fila completa** de cada nota más sus adjuntos en el zip.
 *
 * No deriva nada: ni resumen, ni bloques procesados, ni una segunda copia del contenido. Lo
 * exportado es exactamente lo que la app guarda, así que el importador de la copia de seguridad
 * puede restaurarlo. El contenido de una nota cifrada viaja cifrado, junto a su `salt`/`iv`.
 */
class JsonExporter : Exporter {
    override val formatKey = "JSON"

    override fun export(context: Context, notes: List<DecryptedNote>) {
        try {
            val tempDir = File(context.cacheDir, "json_export_temp").apply { mkdirs() }
            val pathMap = mutableMapOf<String, String>()
            notes.forEach { collectAttachments(it, context, tempDir, pathMap) }

            val rows = notes.map { exportedRow(it, pathMap) }
            val jsonString = RawBackup.root(rows, System.currentTimeMillis()).toString(4)

            val zipName = if (notes.size == 1) {
                notes[0].title.replace("[^a-zA-Z0-9]".toRegex(), "_") + "JSON" + ".zip"
            } else {
                "Exported_Notes.zip"
            }
            val zipFile = File(context.cacheDir, zipName)
            val success = BackupAttachmentHelper.buildBackupZip(jsonString, pathMap, tempDir, zipFile)
            tempDir.deleteRecursively()

            if (!success || !zipFile.exists()) {
                Toast.makeText(context, context.getString(R.string.toast_export_error, context.getString(R.string.export_err_zip)), Toast.LENGTH_LONG).show()
                return
            }
            shareFile(context, zipFile, "application/zip", context.getString(R.string.share_title_json))
        } catch (e: Exception) {
            Log.e(TAG, "JSON export failed", e)
            Toast.makeText(context, context.getString(R.string.toast_export_error, e.localizedMessage), Toast.LENGTH_LONG).show()
        }
    }

    /**
     * Copia los adjuntos de la nota al zip. El contenido de una nota cifrada no se recorre: sus
     * rutas viven dentro del ciphertext y no se pueden reescribir sin romperlo; solo se copia la
     * imagen de fondo, que es una columna en claro.
     */
    private fun collectAttachments(
        dec: DecryptedNote,
        context: Context,
        attachmentsDir: File,
        pathMap: MutableMap<String, String>
    ) {
        val content = if (dec.note.isEncrypted) "" else dec.content
        BackupAttachmentHelper
            .collectAndCopyAttachments(content, dec.note.backgroundImagePath, context, attachmentsDir)
            .forEach { (path, relative) -> pathMap[path] = relative }
    }

    /**
     * La fila que se exporta. En una nota cifrada es la guardada tal cual (ciphertext, título
     * cifrado, `salt`/`iv`): firmar otra cosa sería un formato que no restaura. En una nota en
     * claro se toman el título y el contenido vivos del editor, que es lo que el usuario ve, y
     * solo las rutas de adjuntos se reescriben a relativas.
     */
    private fun exportedRow(dec: DecryptedNote, pathMap: Map<String, String>): Note {
        val encrypted = dec.note.isEncrypted
        val content = if (encrypted) dec.note.content else dec.content
        return dec.note.copy(
            title = if (encrypted) dec.note.title else dec.title,
            content = if (encrypted) content else BackupAttachmentHelper.rewriteContentPaths(content, pathMap),
            backgroundImagePath = dec.note.backgroundImagePath?.let { pathMap[it] ?: it }
        )
    }

    private fun shareFile(context: Context, file: File, mimeType: String, title: String) {
        val authority = "${context.packageName}.fileprovider"
        val uri: Uri = FileProvider.getUriForFile(context, authority, file)
        val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(android.content.Intent.EXTRA_STREAM, uri)
            putExtra(android.content.Intent.EXTRA_SUBJECT, file.name)
            addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(android.content.Intent.createChooser(intent, title).apply {
            addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
        })
    }

    companion object {
        private const val TAG = "JsonExporter"
        val instance = JsonExporter()
    }
}
