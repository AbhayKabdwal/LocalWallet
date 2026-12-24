package com.localwallet.data.file

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.InputStream
import javax.inject.Inject

/** The app's own folder of receipt photos. Transactions hold the full path of theirs. */
class ReceiptStore @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val dir: File get() = File(context.filesDir, DIR)

    /** The photo at [path], unless it is missing or isn't one of ours. */
    fun find(path: String): File? =
        file(File(path).name)?.takeIf { it.isFile && it.absolutePath == File(path).absolutePath }

    /** Where a receipt called [name] belongs, or null if we would never have named one that. */
    fun file(name: String): File? = if (Name.matches(name)) File(dir, name) else null

    /** Saves [content] under [name]. False if there is one already: names are random, so it's the same. */
    fun add(name: String, content: InputStream): Boolean {
        val target = file(name) ?: return false
        if (target.exists()) return false
        dir.mkdirs()
        // Under another name until complete, so a failure can't leave half a photo.
        val partial = File(dir, "$name.part")
        try {
            partial.outputStream().use { content.copyTo(it) }
            return partial.renameTo(target)
        } finally {
            partial.delete()
        }
    }

    fun delete(name: String) {
        file(name)?.delete()
    }

    fun deleteAll() {
        dir.deleteRecursively()
    }

    private companion object {
        const val DIR = "receipts"
        val Name = Regex("[A-Za-z0-9-]+\\.img")
    }
}
