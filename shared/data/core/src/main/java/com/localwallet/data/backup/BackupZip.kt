package com.localwallet.data.backup

import com.localwallet.data.file.ReceiptStore
import java.io.BufferedInputStream
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * A backup is a ZIP with one UTF-16 JSON file and the receipt photos. It is
 * streamed: the photos may not fit in memory, and nothing should touch the
 * disk unencrypted on the way.
 */
internal object BackupZip {
    private const val DATA = "data.json"
    private const val RECEIPTS = "receipts/"

    fun write(out: OutputStream, json: String, receipts: List<File>) {
        ZipOutputStream(out).use { zip ->
            zip.putNextEntry(ZipEntry(DATA))
            zip.write(json.toByteArray(Charsets.UTF_16))
            zip.closeEntry()
            receipts.forEach { receipt ->
                zip.putNextEntry(ZipEntry(RECEIPTS + receipt.name))
                receipt.inputStream().use { it.copyTo(zip) }
                zip.closeEntry()
            }
        }
    }

    class Content(val json: String, val receipts: List<String>)

    /**
     * Reads all of [input], saving its receipts to [store]. If anything is
     * wrong with the file, the receipts it added are removed again.
     */
    @Suppress("TooGenericExceptionCaught")
    fun read(input: InputStream, store: ReceiptStore): Content {
        val json = mutableListOf<String>()
        val receipts = mutableListOf<String>()
        val added = mutableListOf<String>()
        try {
            ZipInputStream(input).let { zip ->
                generateSequence { zip.nextEntry }.filter { !it.isDirectory }.forEach { entry ->
                    if (entry.name.startsWith(RECEIPTS)) {
                        // Just the name, whatever path the file claims.
                        val name = entry.name.substringAfterLast('/')
                        if (store.add(name, zip)) added += name
                        if (store.file(name)?.exists() == true) receipts += name
                    } else if (entry.name.endsWith(".json", ignoreCase = true)) {
                        json += zip.readBytes().toString(Charsets.UTF_16)
                    }
                }
            }
            // To the very end, so a protected file that was cut short is noticed.
            while (input.read(ByteArray(DEFAULT_BUFFER_SIZE)) != -1) Unit
            return Content(
                json = json.singleOrNull() ?: error("Expected exactly one JSON file in the backup."),
                receipts = receipts,
            )
        } catch (e: Exception) {
            added.forEach(store::delete)
            throw e
        }
    }

    /** Looks at the first bytes of [input] without using them up. */
    fun isZip(input: BufferedInputStream): Boolean {
        input.mark(2)
        val isZip = input.read() == 'P'.code && input.read() == 'K'.code
        input.reset()
        return isZip
    }
}
