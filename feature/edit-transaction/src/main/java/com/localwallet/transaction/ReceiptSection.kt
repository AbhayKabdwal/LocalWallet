package com.localwallet.transaction

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.localwallet.design.l0_system.UI
import com.localwallet.design.l0_system.style
import com.localwallet.ui.R
import com.localwallet.wallet.ui.theme.components.AddPrimaryAttributeButton
import timber.log.Timber
import java.io.File
import java.util.UUID

/**
 * Attach a photo of a receipt to a transaction.
 *
 * The point of a privacy-first offline wallet is that nothing leaves the
 * device, so the image is copied into the app's own internal storage and only
 * the local file path is kept on the transaction - never a cloud link, never a
 * reference into the shared gallery that the user might later delete out from
 * under us. The system photo picker is used, which needs no storage
 * permission on any Android version.
 */
@Composable
fun ReceiptSection(
    attachmentUrl: String?,
    onAttachmentChange: (String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var fullScreenVisible by remember { mutableStateOf(false) }

    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            val stored = copyReceiptToInternalStorage(context, uri)
            if (stored != null) {
                // Replacing: the old file is ours and now unreferenced, so it
                // would otherwise sit in internal storage forever.
                attachmentUrl?.let(::deleteReceiptFile)
                onAttachmentChange(stored)
            }
        }
    }

    fun pick() = picker.launch(
        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
    )

    if (attachmentUrl.isNullOrBlank() || !File(attachmentUrl).exists()) {
        AddPrimaryAttributeButton(
            icon = R.drawable.ic_add_attachment,
            text = stringResourceOrFallback(),
            onClick = ::pick,
        )
    } else {
        ReceiptPreview(
            modifier = modifier,
            path = attachmentUrl,
            onView = { fullScreenVisible = true },
            onReplace = ::pick,
            onRemove = {
                deleteReceiptFile(attachmentUrl)
                onAttachmentChange(null)
            },
        )
    }

    if (fullScreenVisible && !attachmentUrl.isNullOrBlank()) {
        ReceiptFullScreen(path = attachmentUrl) { fullScreenVisible = false }
    }
}

@Composable
private fun ReceiptPreview(
    path: String,
    onView: () -> Unit,
    onReplace: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp),
    ) {
        Text(
            text = "Receipt",
            style = UI.typo.b2.style(
                color = UI.colors.pureInverse,
                fontWeight = FontWeight.Bold,
            ),
        )
        Spacer(Modifier.width(8.dp))
        AsyncImage(
            model = File(path),
            contentDescription = "Attached receipt",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .padding(top = 8.dp)
                .fillMaxWidth()
                .aspectRatio(DEFAULT_RECEIPT_ASPECT)
                .clip(UI.shapes.r2)
                .background(UI.colors.medium)
                .clickable(onClick = onView),
        )
        Row(
            modifier = Modifier.padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            TextAction(text = "Replace", onClick = onReplace)
            TextAction(text = "Remove", onClick = onRemove)
        }
    }
}

@Composable
private fun TextAction(text: String, onClick: () -> Unit) {
    Text(
        text = text,
        style = UI.typo.b2.style(
            color = UI.colors.primary,
            fontWeight = FontWeight.Bold,
        ),
        modifier = Modifier
            .clip(UI.shapes.rFull)
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp, horizontal = 4.dp),
    )
}

@Composable
private fun ReceiptFullScreen(path: String, onDismiss: () -> Unit) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(UI.colors.pure)
                .clickable(onClick = onDismiss),
            contentAlignment = Alignment.Center,
        ) {
            AsyncImage(
                model = File(path),
                contentDescription = "Attached receipt",
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

// The string catalog may not carry this key on every build variant, so the
// label is inlined rather than risking a missing-resource crash. Kept as a
// function so it reads like the rest of the screen's text.
@Composable
private fun stringResourceOrFallback(): String = "Add receipt"

private const val DEFAULT_RECEIPT_ASPECT = 1.4f
private const val RECEIPTS_DIR = "receipts"

/**
 * Copies the picked image into app-internal storage and returns its absolute
 * path, or null if the copy failed. Nothing is read back from the original
 * [uri] afterwards, so a later gallery deletion cannot orphan the receipt.
 */
@Suppress("TooGenericExceptionCaught")
fun copyReceiptToInternalStorage(context: Context, uri: Uri): String? {
    return try {
        val dir = File(context.filesDir, RECEIPTS_DIR).apply { mkdirs() }
        val target = File(dir, "${UUID.randomUUID()}.img")
        context.contentResolver.openInputStream(uri)?.use { input ->
            target.outputStream().use { output ->
                input.copyTo(output)
            }
        } ?: return null
        target.absolutePath
    } catch (e: Exception) {
        Timber.e(e, "Failed to copy receipt into internal storage")
        null
    }
}

@Suppress("TooGenericExceptionCaught", "SwallowedException")
fun deleteReceiptFile(path: String) {
    try {
        val file = File(path)
        // Only ever delete files we created under our own receipts directory.
        if (file.exists() && file.parentFile?.name == RECEIPTS_DIR) {
            file.delete()
        }
    } catch (e: Exception) {
        Timber.e(e, "Failed to delete receipt file")
    }
}
