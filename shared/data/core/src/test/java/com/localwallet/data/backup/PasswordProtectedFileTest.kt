package com.localwallet.data.backup

import com.localwallet.data.backup.PasswordProtectedFile.Failure
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import org.junit.Test
import java.util.Base64

class PasswordProtectedFileTest {
    private val content = "Date,Title,Amount\n2026-12-24,Lidl,42.10".toByteArray(Charsets.UTF_16)

    private fun open(file: ByteArray, password: String) =
        PasswordProtectedFile.decrypt(file, password).map { it.toString(Charsets.UTF_16) }

    @Test
    fun `opens with the password it was saved with`() {
        val file = PasswordProtectedFile.encrypt(content, "pässwörd 123")

        PasswordProtectedFile.isProtected(file) shouldBe true
        open(file, "pässwörd 123").getOrNull() shouldBe content.toString(Charsets.UTF_16)
    }

    @Test
    fun `accents typed on another keyboard still match`() {
        val file = PasswordProtectedFile.encrypt(content, "caf\u00e9 2026")

        open(file, "cafe\u0301 2026").isRight() shouldBe true
    }

    @Test
    fun `a wrong password doesn't open it`() {
        val file = PasswordProtectedFile.encrypt(content, "password one")

        open(file, "password two").leftOrNull() shouldBe Failure.WrongPasswordOrDamaged
    }

    @Test
    fun `any changed part is detected`() {
        val file = PasswordProtectedFile.encrypt(content, "password one")
        // iterations, salt, nonce, ciphertext and tag
        for (index in listOf(7, 8, 24, 32, file.lastIndex)) {
            val damaged = file.copyOf().also { it[index] = (it[index] + 1).toByte() }
            open(damaged, "password one").leftOrNull() shouldBe Failure.WrongPasswordOrDamaged
        }
        open(file.copyOf(20), "password one").leftOrNull() shouldBe Failure.WrongPasswordOrDamaged
    }

    @Test
    fun `an absurd iteration count is refused instead of hanging`() {
        val file = PasswordProtectedFile.encrypt(content, "password one")
        file[4] = 0x7F

        open(file, "password one").leftOrNull() shouldBe Failure.WrongPasswordOrDamaged
    }

    @Test
    fun `an ordinary file is reported as not protected`() {
        PasswordProtectedFile.isProtected(byteArrayOf()) shouldBe false
        open(content, "password one").leftOrNull() shouldBe Failure.NotProtected
    }

    @Test
    fun `saving the same content twice gives different files`() {
        PasswordProtectedFile.encrypt(content, "password one").toList() shouldNotBe
            PasswordProtectedFile.encrypt(content, "password one").toList()
    }

    @Test
    fun `sizes around the edge of a chunk survive`() {
        val chunk = 1024 * 1024
        for (size in listOf(0, 1, chunk - 1, chunk, chunk + 1, 2 * chunk)) {
            val bytes = ByteArray(size) { (it % 251).toByte() }
            val file = PasswordProtectedFile.encrypt(bytes, "password one")
            PasswordProtectedFile.decrypt(file, "password one").getOrNull()!!
                .contentEquals(bytes) shouldBe true
        }
    }

    @Test
    fun `a missing or swapped chunk is detected`() {
        val chunk = 1024 * 1024 + 16
        val file = PasswordProtectedFile.encrypt(ByteArray(3 * 1024 * 1024) { it.toByte() }, "password one")
        val header = file.copyOf(31)
        val parts = (0..2).map { file.copyOfRange(31 + it * chunk, 31 + (it + 1) * chunk) }

        for (order in listOf(listOf(0, 1), listOf(0, 2), listOf(1, 0, 2))) {
            val changed = order.fold(header) { bytes, index -> bytes + parts[index] }
            open(changed, "password one").leftOrNull() shouldBe Failure.WrongPasswordOrDamaged
        }
    }

    @Test
    fun `opens a file written by another implementation of the format`() {
        // Made with Python's hashlib and cryptography, see docs/Encrypted-Exports.md
        val file = Base64.getDecoder().decode(
            "TFdFMQAAA+gAAQIDBAUGBwgJCgsMDQ4PAAECAwQFBgcICQoLED+sEbi4JOy4Owpv6HLFDxCOZB+wDVmUTByEblo=",
        )

        PasswordProtectedFile.decrypt(file, "pässwörd 123").getOrNull()
            ?.toString(Charsets.UTF_8) shouldBe "Hello, ledger"
    }
}
