package com.localwallet.data.backup

import com.localwallet.data.repository.mapper.TagMapper
import com.localwallet.data.repository.mapper.CategoryMapper
import com.localwallet.data.repository.TagRepository
import com.localwallet.data.repository.CategoryRepository
import com.localwallet.base.TestDispatchersProvider
import com.localwallet.base.di.KotlinxSerializationModule
import com.localwallet.data.DataObserver
import com.localwallet.data.db.dao.fake.FakeAccountDao
import com.localwallet.data.db.dao.fake.FakeBudgetDao
import com.localwallet.data.db.dao.fake.FakeCategoryDao
import com.localwallet.data.db.dao.fake.FakeLoanDao
import com.localwallet.data.db.dao.fake.FakeLoanRecordDao
import com.localwallet.data.db.dao.fake.FakePlannedPaymentDao
import com.localwallet.data.db.dao.fake.FakeCategoryRuleDao
import com.localwallet.data.db.dao.fake.FakeSavingsGoalDao
import com.localwallet.data.db.dao.fake.FakeSettingsDao
import com.localwallet.data.db.dao.fake.FakeTagAssociationDao
import com.localwallet.data.db.dao.fake.FakeTagDao
import com.localwallet.data.db.dao.fake.FakeTransactionDao
import com.localwallet.data.db.entity.CategoryRuleEntity
import com.localwallet.data.db.entity.SavingsGoalEntity
import com.localwallet.data.file.FileSystem
import com.localwallet.data.file.ReceiptStore
import com.localwallet.data.repository.AccountRepository
import com.localwallet.data.repository.CurrencyRepository
import com.localwallet.data.repository.fake.fakeRepositoryMemoFactory
import com.localwallet.data.repository.mapper.AccountMapper
import com.localwallet.data.testResource
import io.kotest.matchers.ints.shouldBeGreaterThan
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import java.util.UUID
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayOutputStream
import java.io.File
import kotlin.random.Random

class BackupDataUseCaseTest {
    @get:Rule
    val temp = TemporaryFolder()

    private fun newCategoryRepository(dao: FakeCategoryDao) = CategoryRepository(
        mapper = CategoryMapper(),
        writeCategoryDao = dao,
        categoryDao = dao,
        dispatchersProvider = TestDispatchersProvider,
        memoFactory = fakeRepositoryMemoFactory(),
    )

    private fun newBackupDataUseCase(
        accountDao: FakeAccountDao = FakeAccountDao(),
        categoryDao: FakeCategoryDao = FakeCategoryDao(),
        transactionDao: FakeTransactionDao = FakeTransactionDao(),
        plannedPaymentDao: FakePlannedPaymentDao = FakePlannedPaymentDao(),
        budgetDao: FakeBudgetDao = FakeBudgetDao(),
        settingsDao: FakeSettingsDao = FakeSettingsDao(),
        loanDao: FakeLoanDao = FakeLoanDao(),
        loanRecordDao: FakeLoanRecordDao = FakeLoanRecordDao(),
        tagDao: FakeTagDao = FakeTagDao(),
        tagAssociationDao: FakeTagAssociationDao = FakeTagAssociationDao(),
        savingsGoalDao: FakeSavingsGoalDao = FakeSavingsGoalDao(),
        categoryRuleDao: FakeCategoryRuleDao = FakeCategoryRuleDao(),
        fileSystem: FileSystem = mockk(relaxed = true),
        filesDir: File = temp.newFolder(),
        sections: Set<BackupSection> = emptySet(),
        categoryRepository: CategoryRepository = newCategoryRepository(categoryDao),
    ): BackupDataUseCase {
        val accountMapper = AccountMapper(
            CurrencyRepository(
                settingsDao = settingsDao,
                writeSettingsDao = settingsDao,
                dispatchersProvider = TestDispatchersProvider,
            )
        )
        return BackupDataUseCase(
            accountDao = accountDao,
            accountMapper = accountMapper,
            accountRepository = AccountRepository(
                accountDao = accountDao,
                writeAccountDao = accountDao,
                mapper = accountMapper,
                dispatchersProvider = TestDispatchersProvider,
                memoFactory = fakeRepositoryMemoFactory(),
            ),
            categoryRepository = categoryRepository,
            tagRepository = TagRepository(
                mapper = TagMapper(),
                tagDao = tagDao,
                tagAssociationDao = tagAssociationDao,
                writeTagDao = tagDao,
                writeTagAssociationDao = tagAssociationDao,
                dispatchersProvider = TestDispatchersProvider,
                memoFactory = fakeRepositoryMemoFactory(),
            ),
            budgetDao = budgetDao,
            categoryDao = categoryDao,
            loanRecordDao = loanRecordDao,
            loanDao = loanDao,
            plannedPaymentRuleDao = plannedPaymentDao,
            transactionDao = transactionDao,
            transactionWriter = transactionDao,
            settingsDao = settingsDao,
            categoryWriter = categoryDao,
            settingsWriter = settingsDao,
            budgetWriter = budgetDao,
            loanWriter = loanDao,
            loanRecordWriter = loanRecordDao,
            plannedPaymentRuleWriter = plannedPaymentDao,

            sharedPrefs = mockk(relaxed = true),
            json = KotlinxSerializationModule.provideJson(),
            dispatchersProvider = TestDispatchersProvider,
            fileSystem = fileSystem,
            dataObserver = DataObserver(),
            tagsReader = tagDao,
            tagsWriter = tagDao,
            tagAssociationReader = tagAssociationDao,
            tagAssociationWriter = tagAssociationDao,
            savingsGoalDao = savingsGoalDao,
            savingsGoalWriter = savingsGoalDao,
            categoryRuleDao = categoryRuleDao,
            categoryRuleWriter = categoryRuleDao,
            receiptStore = ReceiptStore(mockk { every { this@mockk.filesDir } returns filesDir }),
            sections = sections,
        )
    }

    private suspend fun backupTestCase(backupVersion: String) {
        // given
        val originalBackupUseCase = newBackupDataUseCase()
        val backupJsonData = testResource("backups/$backupVersion.json")
            .readText(Charsets.UTF_16)

        // when
        val importedDataRes = originalBackupUseCase.importJson(backupJsonData, onProgress = {})

        // then
        importedDataRes.accountsImported shouldBeGreaterThan 0
        importedDataRes.transactionsImported shouldBeGreaterThan 0
        importedDataRes.categoriesImported shouldBeGreaterThan 0
        importedDataRes.failedRows.size shouldBe 0

        // Also - exporting and re-importing the data should work
        // given
        val exportedJson = originalBackupUseCase.generateJsonBackup()

        // when
        val freshBackupUseCase = newBackupDataUseCase()
        val reImportedDataRes = freshBackupUseCase.importJson(exportedJson, onProgress = {})
        // then
        reImportedDataRes shouldBe importedDataRes

        // Finally, exporting again should yield the same result
        freshBackupUseCase.generateJsonBackup() shouldBe exportedJson
    }

    @Test
    fun `backup compatibility with 450 (150)`() = runTest {
        backupTestCase("450-150")
    }

    @Test
    fun `a password protected backup restores everything, savings goals included`() = runTest {
        // given
        val goal = SavingsGoalEntity(
            name = "New phone",
            targetAmount = 650.0,
            savedAmount = 180.0,
            currency = "EUR",
            colorArgb = null,
            iconName = null,
            targetDateMillis = null,
        )
        val original = newBackupDataUseCase(
            savingsGoalDao = FakeSavingsGoalDao().apply { save(goal) },
        )
        original.importJson(testResource("backups/450-150.json").readText(Charsets.UTF_16))

        // when
        val file = original.exported()
        val restored = newBackupDataUseCase()
        val result = restored.importBackup(opened(file), onProgress = {})

        // then
        result.transactionsImported shouldBeGreaterThan 0
        restored.generateJsonBackup() shouldBe original.generateJsonBackup()
    }

    @Test
    fun `a file that isn't a backup imports nothing`() = runTest {
        val result = newBackupDataUseCase().importBackup("hello".byteInputStream().buffered(), onProgress = {})

        result.transactionsImported shouldBe 0
    }

    @Test
    fun `receipt photos move to the new phone`() = runTest {
        // given a transaction with a photo, and one whose photo is gone
        val oldPhone = temp.newFolder()
        val photo = File(oldPhone, "receipts/7f1d-a.img").apply {
            parentFile!!.mkdirs()
            // More than one encrypted chunk.
            writeBytes(ByteArray(2_500_000) { (it % 251).toByte() })
        }
        val dao = FakeTransactionDao()
        val original = newBackupDataUseCase(transactionDao = dao, filesDir = oldPhone)
        original.importJson(testResource("backups/450-150.json").readText(Charsets.UTF_16))
        val (withPhoto, withoutPhoto) = dao.findAll().take(2)
        dao.save(withPhoto.copy(attachmentUrl = photo.absolutePath))
        dao.save(withoutPhoto.copy(attachmentUrl = File(oldPhone, "receipts/gone.img").absolutePath))

        // when
        val file = original.exported()
        val newPhone = temp.newFolder()
        val restoredDao = FakeTransactionDao()
        newBackupDataUseCase(transactionDao = restoredDao, filesDir = newPhone)
            .importBackup(opened(file), onProgress = {})

        // then
        val restored = File(restoredDao.findAll().first { it.id == withPhoto.id }.attachmentUrl!!)
        restored.parentFile shouldBe File(newPhone, "receipts")
        restored.readBytes().contentEquals(photo.readBytes()) shouldBe true
    }

    @Test
    fun `a backup that was cut short changes nothing`() = runTest {
        val oldPhone = temp.newFolder()
        val photo = File(oldPhone, "receipts/7f1d-a.img").apply {
            parentFile!!.mkdirs()
            writeBytes(Random(1).nextBytes(2_500_000))
        }
        val dao = FakeTransactionDao()
        val original = newBackupDataUseCase(transactionDao = dao, filesDir = oldPhone)
        original.importJson(testResource("backups/450-150.json").readText(Charsets.UTF_16))
        dao.save(dao.findAll().first().copy(attachmentUrl = photo.absolutePath))
        val file = original.exported()

        // when it ends exactly where a chunk does, the least obvious place
        val cut = file.copyOf(31 + 2 * (1024 * 1024 + 16))
        val newPhone = temp.newFolder()
        val restoredDao = FakeTransactionDao()
        val result = newBackupDataUseCase(transactionDao = restoredDao, filesDir = newPhone)
            .importBackup(opened(cut), onProgress = {})

        // then
        result.transactionsImported shouldBe 0
        restoredDao.findAll() shouldBe emptyList()
        File(newPhone, "receipts").listFiles().orEmpty().toList() shouldBe emptyList()
    }

    private suspend fun BackupDataUseCase.exported(): ByteArray =
        ByteArrayOutputStream().also { export(it, PASSWORD) }.toByteArray()

    private fun opened(file: ByteArray) =
        PasswordProtectedFile.decrypting(file.inputStream(), PASSWORD).getOrNull()!!.buffered()

    private companion object {
        const val PASSWORD = "correct horse"
    }

    @Test
    fun `category rules survive a backup`() = runTest {
        val rule = CategoryRuleEntity(text = "Uber", categoryId = UUID.randomUUID(), id = UUID.randomUUID())
        val backup = newBackupDataUseCase(
            categoryRuleDao = FakeCategoryRuleDao().apply { saveMany(listOf(rule)) },
        ).generateJsonBackup()
        val restored = FakeCategoryRuleDao()

        newBackupDataUseCase(categoryRuleDao = restored).importJson(backup, onProgress = {})

        restored.findAll() shouldBe listOf(rule)
    }

    private class FakeSection(
        override val key: String,
        var data: JsonElement? = null,
        private val broken: Boolean = false,
    ) : BackupSection {
        override suspend fun export() = data
        override suspend fun restore(data: JsonElement) {
            if (broken) error("unreadable")
            this.data = data
        }
    }

    @Test
    fun `what other features save survives a backup`() = runTest {
        val backup = newBackupDataUseCase(
            sections = setOf(FakeSection("formats", JsonPrimitive("taught"))),
        ).generateJsonBackup()
        val restored = FakeSection("formats")

        newBackupDataUseCase(sections = setOf(restored)).importJson(backup)

        restored.data shouldBe JsonPrimitive("taught")
    }

    @Test
    fun `a section that can't be read doesn't lose the transactions`() = runTest {
        val original = newBackupDataUseCase(
            sections = setOf(FakeSection("formats", JsonPrimitive("taught"))),
        )
        original.importJson(testResource("backups/450-150.json").readText(Charsets.UTF_16))
        val restoredDao = FakeTransactionDao()

        newBackupDataUseCase(
            transactionDao = restoredDao,
            sections = setOf(FakeSection("formats", broken = true)),
        ).importJson(original.generateJsonBackup())

        restoredDao.findAll().size shouldBeGreaterThan 0
    }

    @Test
    fun `a backup zip from Ivy Wallet restores`() = runTest {
        val accounts = FakeAccountDao()
        val transactions = FakeTransactionDao()
        val file = testResource("backups/450-150.zip").readBytes()

        val result = newBackupDataUseCase(accountDao = accounts, transactionDao = transactions)
            .importBackup(file.inputStream().buffered(), onProgress = {})

        result.transactionsImported shouldBeGreaterThan 0
        transactions.findAll().size shouldBe result.transactionsImported
        accounts.findAll().size shouldBe result.accountsImported
    }

    @Test
    fun `categories read before an import don't hide the imported ones`() = runTest {
        val dao = FakeCategoryDao()
        val categories = newCategoryRepository(dao)
        // A widget, for example, that was placed before the app was set up.
        categories.findAll().size shouldBe 0
        val file = testResource("backups/450-150.zip").readBytes()

        val result = newBackupDataUseCase(categoryDao = dao, categoryRepository = categories)
            .importBackup(file.inputStream().buffered(), onProgress = {})

        categories.findAll().size shouldBe result.categoriesImported
    }
}
