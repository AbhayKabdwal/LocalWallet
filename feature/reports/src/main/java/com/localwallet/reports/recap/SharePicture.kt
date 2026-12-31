package com.localwallet.reports.recap

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Picture
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.drawscope.draw
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

private const val QUALITY = 100

/** Draws as usual and keeps what was drawn in [picture]. */
internal fun Modifier.recordInto(picture: Picture): Modifier = drawWithCache {
    val width = size.width.toInt()
    val height = size.height.toInt()
    onDrawWithContent {
        val canvas = Canvas(picture.beginRecording(width, height))
        draw(this, layoutDirection, canvas, size) { this@onDrawWithContent.drawContent() }
        picture.endRecording()
        drawIntoCanvas { it.nativeCanvas.drawPicture(picture) }
    }
}

/** Hands [picture] to an app the user picks. Only that app can read it, and only this file. */
internal suspend fun sharePicture(context: Context, picture: Picture, name: String) {
    val file = withContext(Dispatchers.IO) {
        // One at a time: the picture shared before is of no use any more.
        val folder = File(context.cacheDir, "shared_pictures").apply {
            deleteRecursively()
            mkdirs()
        }
        File(folder, "$name.png").also { file ->
            file.outputStream().use {
                Bitmap.createBitmap(picture).compress(Bitmap.CompressFormat.PNG, QUALITY, it)
            }
        }
    }
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.pictures", file)
    val send = Intent(Intent.ACTION_SEND)
        .setType("image/png")
        .putExtra(Intent.EXTRA_STREAM, uri)
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    // The preview in Android's share sheet needs it too.
    send.clipData = ClipData.newRawUri(null, uri)
    context.startActivity(Intent.createChooser(send, null))
}
