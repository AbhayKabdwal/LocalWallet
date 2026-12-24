package com.localwallet.data.backup

import arrow.core.Either
import arrow.core.left
import arrow.core.right
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.io.PushbackInputStream
import java.nio.ByteBuffer
import java.security.GeneralSecurityException
import java.security.SecureRandom
import java.text.Normalizer
import javax.crypto.Cipher
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Encrypts an exported file with a password only the user knows.
 *
 * Layout ("LWE2"), all numbers big-endian:
 *
 * | Bytes | Content                                                       |
 * |-------|---------------------------------------------------------------|
 * | 4     | "LWE2"                                                        |
 * | 4     | PBKDF2 iterations                                             |
 * | 16    | salt                                                          |
 * | 7     | nonce prefix                                                  |
 * | rest  | chunks of 1 MiB, each AES-256-GCM encrypted with a 16 byte tag |
 *
 * A chunk's nonce is the prefix, its index (4 bytes) and 1 for the last chunk
 * or 0 for any other, so chunks can't be reordered and a file that was cut
 * short doesn't open. The header is authenticated with every chunk. Working in
 * chunks is what lets a backup with hundreds of photos be written and read
 * without holding it in memory.
 *
 * "LWE1", written by version 1.6.0, is the same with a 12 byte nonce and all
 * of the content in one piece. It can still be opened.
 *
 * The key is PBKDF2-HMAC-SHA256 of the password (UTF-8, NFC).
 * docs/Encrypted-Exports.md shows how to open both without the app.
 */
@Suppress("TooManyFunctions")
object PasswordProtectedFile {
    const val EXTENSION = ".lwe"
    const val MIN_PASSWORD_LENGTH = 8

    private val MagicV1 = "LWE1".toByteArray(Charsets.US_ASCII)
    private val MagicV2 = "LWE2".toByteArray(Charsets.US_ASCII)

    /** How many bytes [isProtected] needs to see. */
    const val MAGIC_BYTES = 4
    private const val ITERATIONS = 600_000
    private const val MAX_ITERATIONS = 10_000_000
    private const val SALT_BYTES = 16
    private const val NONCE_BYTES = 12
    private const val PREFIX_BYTES = 7
    private const val TAG_BYTES = 16
    private const val KEY_BITS = 256
    private const val CHUNK_BYTES = 1024 * 1024

    enum class Failure { NotProtected, WrongPasswordOrDamaged }

    /** The content turned out to be changed or cut short after it started out fine. */
    class DamagedFileException(cause: Throwable? = null) :
        IOException("The protected file is damaged.", cause)

    fun isProtected(bytes: ByteArray): Boolean =
        bytes.startsWith(MagicV1) || bytes.startsWith(MagicV2)

    fun encrypt(content: ByteArray, password: String): ByteArray {
        val out = ByteArrayOutputStream()
        encrypting(out, password).use { it.write(content) }
        return out.toByteArray()
    }

    fun decrypt(file: ByteArray, password: String): Either<Failure, ByteArray> =
        decrypting(ByteArrayInputStream(file), password).fold(
            ifLeft = { it.left() },
            ifRight = {
                try {
                    it.readBytes().right()
                } catch (@Suppress("SwallowedException") e: DamagedFileException) {
                    Failure.WrongPasswordOrDamaged.left()
                }
            },
        )

    /** Encrypts whatever is written to the result. Closing it is what completes the file. */
    fun encrypting(out: OutputStream, password: String): OutputStream {
        val random = SecureRandom()
        val salt = ByteArray(SALT_BYTES).also(random::nextBytes)
        val prefix = ByteArray(PREFIX_BYTES).also(random::nextBytes)
        val header = ByteBuffer.allocate(MAGIC_BYTES + Int.SIZE_BYTES + SALT_BYTES + PREFIX_BYTES)
            .put(MagicV2).putInt(ITERATIONS).put(salt).put(prefix)
            .array()
        out.write(header)
        return EncryptingStream(out, Chunks(key(password, salt, ITERATIONS), header, prefix))
    }

    /**
     * The decrypted content of [input]. The password is checked before this
     * returns; damage further into the file shows up as a
     * [DamagedFileException] while reading, so don't act on partial content.
     */
    fun decrypting(input: InputStream, password: String): Either<Failure, InputStream> {
        val magic = input.readUpTo(MAGIC_BYTES)
        val nonceBytes = when {
            magic.contentEquals(MagicV1) -> NONCE_BYTES
            magic.contentEquals(MagicV2) -> PREFIX_BYTES
            else -> return Failure.NotProtected.left()
        }
        val fields = input.readUpTo(Int.SIZE_BYTES + SALT_BYTES + nonceBytes)
        if (fields.size < Int.SIZE_BYTES + SALT_BYTES + nonceBytes) {
            return Failure.WrongPasswordOrDamaged.left()
        }
        val buffer = ByteBuffer.wrap(fields)
        val iterations = buffer.getInt()
        val salt = ByteArray(SALT_BYTES).also(buffer::get)
        val nonce = ByteArray(nonceBytes).also(buffer::get)
        // A damaged count must not hang the app deriving a key for hours.
        if (iterations !in 1..MAX_ITERATIONS) return Failure.WrongPasswordOrDamaged.left()

        val header = magic + fields
        val key = key(password, salt, iterations)
        return try {
            if (nonceBytes == NONCE_BYTES) {
                val content = cipher(Cipher.DECRYPT_MODE, key, nonce, header).doFinal(input.readBytes())
                ByteArrayInputStream(content).right()
            } else {
                DecryptingStream(input, Chunks(key, header, nonce)).also { it.loadNext() }.right()
            }
        } catch (@Suppress("SwallowedException") e: GeneralSecurityException) {
            Failure.WrongPasswordOrDamaged.left()
        } catch (@Suppress("SwallowedException") e: DamagedFileException) {
            Failure.WrongPasswordOrDamaged.left()
        }
    }

    private class Chunks(
        private val key: SecretKey,
        private val header: ByteArray,
        private val prefix: ByteArray,
    ) {
        private var index = 0

        fun next(mode: Int, last: Boolean): Cipher {
            val nonce = ByteBuffer.allocate(NONCE_BYTES)
                .put(prefix).putInt(index++).put(if (last) 1 else 0)
                .array()
            return cipher(mode, key, nonce, header)
        }
    }

    private class EncryptingStream(
        private val out: OutputStream,
        private val chunks: Chunks,
    ) : OutputStream() {
        private val buffer = ByteArray(CHUNK_BYTES)
        private var filled = 0
        private var closed = false

        override fun write(b: Int) = write(byteArrayOf(b.toByte()), 0, 1)

        override fun write(b: ByteArray, off: Int, len: Int) {
            var from = off
            var left = len
            while (left > 0) {
                // Only once more is coming, or this would have been the last chunk.
                if (filled == CHUNK_BYTES) flushChunk(last = false)
                val count = minOf(left, CHUNK_BYTES - filled)
                b.copyInto(buffer, filled, from, from + count)
                filled += count
                from += count
                left -= count
            }
        }

        private fun flushChunk(last: Boolean) {
            out.write(chunks.next(Cipher.ENCRYPT_MODE, last).doFinal(buffer, 0, filled))
            filled = 0
        }

        override fun close() {
            if (closed) return
            closed = true
            out.use { flushChunk(last = true) }
        }
    }

    private class DecryptingStream(
        input: InputStream,
        private val chunks: Chunks,
    ) : InputStream() {
        private val input = PushbackInputStream(input, 1)
        private var chunk = byteArrayOf()
        private var position = 0
        private var ended = false

        fun loadNext() {
            val encrypted = input.readUpTo(CHUNK_BYTES + TAG_BYTES)
            val following = input.read()
            ended = following == -1
            if (!ended) input.unread(following)
            if (encrypted.size < TAG_BYTES) throw DamagedFileException()
            chunk = try {
                chunks.next(Cipher.DECRYPT_MODE, last = ended).doFinal(encrypted)
            } catch (e: GeneralSecurityException) {
                throw DamagedFileException(e)
            }
            position = 0
        }

        override fun read(): Int {
            val one = ByteArray(1)
            return if (read(one, 0, 1) == -1) -1 else one[0].toInt() and BYTE_MASK
        }

        override fun read(b: ByteArray, off: Int, len: Int): Int {
            if (len == 0) return 0
            while (position == chunk.size) {
                if (ended) return -1
                loadNext()
            }
            val count = minOf(len, chunk.size - position)
            chunk.copyInto(b, off, position, position + count)
            position += count
            return count
        }

        override fun close() = input.close()
    }

    private const val BYTE_MASK = 0xFF

    private fun ByteArray.startsWith(magic: ByteArray): Boolean =
        size >= magic.size && magic.indices.all { this[it] == magic[it] }

    /** Up to [count] bytes; fewer only at the end of the stream. */
    private fun InputStream.readUpTo(count: Int): ByteArray {
        val bytes = ByteArray(count)
        var filled = 0
        while (filled < count) {
            val read = read(bytes, filled, count - filled)
            if (read == -1) break
            filled += read
        }
        return if (filled == count) bytes else bytes.copyOf(filled)
    }

    private fun key(password: String, salt: ByteArray, iterations: Int): SecretKey {
        // Keyboards differ in how they compose accents; NFC makes them agree.
        val chars = Normalizer.normalize(password, Normalizer.Form.NFC).toCharArray()
        val spec = PBEKeySpec(chars, salt, iterations, KEY_BITS)
        return try {
            val bytes = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
            SecretKeySpec(bytes, "AES")
        } finally {
            spec.clearPassword()
            chars.fill('\u0000')
        }
    }

    private fun cipher(mode: Int, key: SecretKey, nonce: ByteArray, header: ByteArray): Cipher =
        Cipher.getInstance("AES/GCM/NoPadding").apply {
            init(mode, key, GCMParameterSpec(TAG_BYTES * Byte.SIZE_BITS, nonce))
            updateAAD(header)
        }
}
