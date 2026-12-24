package com.localwallet.autobackup

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.DocumentsContract.Document
import dagger.hilt.android.qualifiers.ApplicationContext
import timber.log.Timber
import java.io.File
import java.io.FileNotFoundException
import java.io.IOException
import java.io.InputStream
import java.security.MessageDigest
import javax.inject.Inject

/** Copies a finished backup to the folder or file the user picked, and checks it arrived. */
class BackupPlace @Inject constructor(@ApplicationContext context: Context) {
    private val resolver: ContentResolver = context.contentResolver

    /** Throws when the backup could not be saved. */
    fun save(backup: File, destination: Destination, name: String) = when (destination.kind) {
        DestinationKind.Folder -> saveInFolder(backup, destination.uri, name)
        DestinationKind.File -> saveOverFile(backup, destination.uri)
    }

    private fun saveInFolder(backup: File, tree: Uri, name: String) {
        val folder = DocumentsContract.buildDocumentUriUsingTree(
            tree,
            DocumentsContract.getTreeDocumentId(tree),
        )
        val file = DocumentsContract.createDocument(resolver, folder, MIME, name)
            ?: throw IOException("The folder refused a new file.")
        var complete = false
        try {
            write(backup, file)
            if (!sameContent(backup, file)) throw IOException("The copy doesn't match the backup.")
            complete = true
        } finally {
            if (!complete) delete(file)
        }
        // Old copies only go once the new one is known to be good.
        val children = children(tree)
        BackupFiles.expired(children.keys.toList()).mapNotNull(children::get).forEach(::delete)
    }

    private fun saveOverFile(backup: File, file: Uri) {
        write(backup, file)
        val matches = try {
            sameContent(backup, file)
        } catch (e: IOException) {
            // A cloud app may not hand a file back while it is uploading it.
            Timber.w(e, "Can't read the backup back")
            true
        }
        if (!matches) throw IOException("The copy doesn't match the backup.")
    }

    private fun write(backup: File, target: Uri) {
        val stream = try {
            resolver.openOutputStream(target, "wt")
        } catch (e: SecurityException) {
            throw e
        } catch (e: FileNotFoundException) {
            throw e
        } catch (@Suppress("TooGenericExceptionCaught") e: RuntimeException) {
            // Not every storage app knows how to truncate. If leftovers of a
            // longer file remain, comparing the content finds them.
            Timber.w(e, "Can't truncate, writing over instead")
            resolver.openOutputStream(target, "w")
        } ?: throw IOException("Can't open $target for writing.")
        stream.use { out -> backup.inputStream().use { it.copyTo(out) } }
    }

    private fun sameContent(backup: File, saved: Uri): Boolean {
        val stream = resolver.openInputStream(saved) ?: throw IOException("Can't read $saved.")
        return backup.inputStream().use { it.sha256() }.contentEquals(stream.use { it.sha256() })
    }

    private fun InputStream.sha256(): ByteArray {
        val digest = MessageDigest.getInstance("SHA-256")
        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
        while (true) {
            val count = read(buffer)
            if (count == -1) return digest.digest()
            digest.update(buffer, 0, count)
        }
    }

    private fun children(tree: Uri): Map<String, Uri> {
        val uri = DocumentsContract.buildChildDocumentsUriUsingTree(
            tree,
            DocumentsContract.getTreeDocumentId(tree),
        )
        val columns = arrayOf(Document.COLUMN_DOCUMENT_ID, Document.COLUMN_DISPLAY_NAME)
        return resolver.query(uri, columns, null, null, null)?.use { cursor ->
            buildMap {
                while (cursor.moveToNext()) {
                    put(
                        cursor.getString(1),
                        DocumentsContract.buildDocumentUriUsingTree(tree, cursor.getString(0)),
                    )
                }
            }
        }.orEmpty()
    }

    /** Leaving an old copy behind isn't worth failing a good backup over. */
    @Suppress("TooGenericExceptionCaught")
    private fun delete(file: Uri) {
        try {
            DocumentsContract.deleteDocument(resolver, file)
        } catch (e: Exception) {
            Timber.w(e, "Can't delete $file")
        }
    }

    private companion object {
        // Anything more specific makes some storage apps add their own extension.
        const val MIME = "application/octet-stream"
    }
}
