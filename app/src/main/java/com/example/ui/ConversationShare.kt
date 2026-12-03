package com.example.ui

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.example.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import java.io.File

/** Lanza la hoja de compartir con el fichero de texto exportado (o no hace nada si `path == null`). */
fun startConversationShare(context: Context, scope: CoroutineScope, path: String?) {
    if (path == null) return
    scope.launch {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_STREAM, FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", File(path)))
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(sendIntent, context.getString(R.string.chat_export)))
    }
}
