package com.localwallet.data.file

import android.content.Context
import android.net.Uri
import arrow.core.Either
import com.localwallet.data.backup.PasswordProtectedFile
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.BufferedInputStream
import java.io.BufferedReader
import java.io.FileInputStream
import java.io.FileNotFoundException
import java.io.IOException
import java.io.InputStream
import java.io.InputStreamReader
import java.io.OutputStream
import java.nio.charset.Charset
import javax.inject.Inject

class FileSystem @Inject constructor(
    @ApplicationContext
    private val appContext: Context
) {
    fun writeToFile(uri: Uri, content: String): Either<Failure, Unit> =
        writeBytes(uri, content.toByteArray(Charsets.UTF_16))

    fun writeBytes(uri: Uri, content: ByteArray): Either<Failure, Unit> = write(uri) { it.write(content) }

    /** Replaces the content of [uri] with what [block] writes. */
    fun write(uri: Uri, block: (OutputStream) -> Unit): Either<Failure, Unit> = attempt {
        // "wt" because plain "w" leaves the old tail behind when the user saves
        // over a longer file.
        val stream = appContext.contentResolver.openOutputStream(uri, "wt")
            ?: throw IOException("Can't open $uri for writing.")
        stream.use(block)
    }

    fun readBytes(uri: Uri): Either<Failure, ByteArray> = attempt {
        openStream(uri).use { it.readBytes() }
    }

    /** The caller closes the stream. */
    fun open(uri: Uri): Either<Failure, BufferedInputStream> = attempt { openStream(uri).buffered() }

    fun isProtected(uri: Uri): Boolean = open(uri).getOrNull()?.use { stream ->
        val start = ByteArray(PasswordProtectedFile.MAGIC_BYTES)
        stream.read(start)
        PasswordProtectedFile.isProtected(start)
    } ?: false

    private fun openStream(uri: Uri): InputStream = appContext.contentResolver.openInputStream(uri)
        ?: throw IOException("Can't open $uri for reading.")

    private inline fun <T> attempt(block: () -> T): Either<Failure, T> = try {
        Either.Right(block())
    } catch (e: FileNotFoundException) {
        Either.Left(Failure.FileNotFound(e))
    } catch (e: Exception) {
        Either.Left(Failure.IO(e))
    }

    fun read(
        uri: Uri,
        charset: Charset = Charsets.UTF_8
    ): Either<Failure, String> {
        return try {
            val contentResolver = appContext.contentResolver
            var fileContent: String? = null

            contentResolver.openFileDescriptor(uri, "r")?.use {
                FileInputStream(it.fileDescriptor).use { fileInputStream ->
                    fileContent = readFileContent(
                        fileInputStream = fileInputStream,
                        charset = charset
                    )
                }
            }

            Either.Right(fileContent!!)
        } catch (e: FileNotFoundException) {
            Either.Left(Failure.FileNotFound(e))
        } catch (e: Exception) {
            Either.Left(Failure.IO(e))
        }
    }

    @Throws(IOException::class)
    private fun readFileContent(
        fileInputStream: FileInputStream,
        charset: Charset
    ): String {
        BufferedReader(InputStreamReader(fileInputStream, charset)).use { br ->
            val sb = StringBuilder()
            var line: String?
            while (br.readLine().also { line = it } != null) {
                sb.append(line)
                sb.append('\n')
            }
            return sb.toString()
        }
    }

    sealed interface Failure {
        val e: Throwable

        data class FileNotFound(override val e: Throwable) : Failure
        data class IO(override val e: Throwable) : Failure
    }
}
