package com.localwallet.budgets

import com.localwallet.wallet.ui.theme.components.NumberPill
import com.localwallet.wallet.ui.theme.components.ChoicePill
import com.localwallet.legacy.localWalletCtx
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.clickable
import java.time.format.FormatStyle
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.time.temporal.WeekFields
import java.time.temporal.TemporalAdjusters
import androidx.compose.material3.Switch
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Column
import java.time.LocalDate
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.localwallet.data.model.Category
import com.localwallet.data.model.CategoryId
import com.localwallet.data.model.primitive.ColorInt
import com.localwallet.data.model.primitive.IconAsset
import com.localwallet.data.model.primitive.NotBlankTrimmedString
import com.localwallet.design.l0_system.UI
import com.localwallet.design.l0_system.style
import com.localwallet.domain.legacy.ui.theme.components.ListItem
import com.localwallet.legacy.LocalWalletPreview
import com.localwallet.legacy.datamodel.Account
import com.localwallet.legacy.datamodel.Budget
import com.localwallet.legacy.legacy.ui.theme.modal.ModalNameInput
import com.localwallet.legacy.utils.isNotNullOrBlank
import com.localwallet.legacy.utils.selectEndTextFieldValue
import com.localwallet.ui.R
import com.localwallet.wallet.domain.deprecated.logic.model.CreateBudgetData
import com.localwallet.wallet.ui.theme.Green
import com.localwallet.wallet.ui.theme.Purple1Dark
import com.localwallet.wallet.ui.theme.Red3Light
import com.localwallet.wallet.ui.theme.modal.DeleteModal
import com.localwallet.wallet.ui.theme.modal.WalletModal
import com.localwallet.wallet.ui.theme.modal.ModalAddSave
import com.localwallet.wallet.ui.theme.modal.ModalAmountSection
import com.localwallet.wallet.ui.theme.modal.ModalDelete
import com.localwallet.wallet.ui.theme.modal.ModalTitle
import com.localwallet.wallet.ui.theme.modal.edit.AmountModal
import com.localwallet.wallet.ui.theme.toComposeColor
import java.util.UUID

@Deprecated("Old design system. Use `:wallet-design` and Material3")
data class BudgetModalData(
    val budget: Budget?,

    val baseCurrency: String,
    val categories: List<Category>,
    val accounts: List<Account>,

    val id: UUID = UUID.randomUUID(),
    val autoFocusKeyboard: Boolean = true,
)

@Deprecated("Old design system. Use `:wallet-design` and Material3")
@Composable
fun BoxWithConstraintsScope.BudgetModal(
    modal: BudgetModalData?,

    onCreate: (CreateBudgetData) -> Unit,
    onEdit: (Budget) -> Unit,
    onDelete: (Budget) -> Unit,
    dismiss: () -> Unit
) {
    val initialBudget = modal?.budget
    var nameTextFieldValue by remember(modal) {
        mutableStateOf(selectEndTextFieldValue(initialBudget?.name))
    }
    var amount by remember(modal) {
        mutableDoubleStateOf(initialBudget?.amount ?: 0.0)
    }
    var categoryIds by remember(modal) {
        mutableStateOf(modal?.budget?.parseCategoryIds() ?: emptyList())
    }
    var accountIds by remember(modal) {
        mutableStateOf(modal?.budget?.parseAccountIds() ?: emptyList())
    }

    var rolloverFrom by remember(modal) {
        mutableStateOf(initialBudget?.rolloverFrom)
    }

    var periodDays by remember(modal) {
        mutableStateOf(initialBudget?.periodDays)
    }
    var periodStart by remember(modal) {
        mutableStateOf(initialBudget?.periodStart ?: startOfWeek())
    }

    var amountModalVisible by remember(modal) { mutableStateOf(false) }
    var deleteModalVisible by remember(modal) { mutableStateOf(false) }

    WalletModal(
        id = modal?.id,
        visible = modal != null,
        dismiss = dismiss,
        PrimaryAction = {
            ModalAddSave(
                item = modal?.budget,
                enabled = nameTextFieldValue.text.isNotNullOrBlank() && amount > 0.0
            ) {
                if (initialBudget != null) {
                    onEdit(
                        initialBudget.copy(
                            name = nameTextFieldValue.text.trim(),
                            amount = amount,
                            categoryIdsSerialized = Budget.serialize(categoryIds),
                            accountIdsSerialized = Budget.serialize(accountIds),
                            rolloverFrom = rolloverFrom,
                            periodDays = periodDays,
                            periodStart = periodStart.takeIf { periodDays != null },
                        )
                    )
                } else {
                    onCreate(
                        CreateBudgetData(
                            name = nameTextFieldValue.text.trim(),
                            amount = amount,
                            categoryIdsSerialized = Budget.serialize(categoryIds),
                            accountIdsSerialized = Budget.serialize(accountIds),
                            rolloverFrom = rolloverFrom,
                            periodDays = periodDays,
                            periodStart = periodStart.takeIf { periodDays != null },
                        )
                    )
                }

                dismiss()
            }
        }
    ) {
        Spacer(Modifier.height(32.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            ModalTitle(
                text = if (modal?.budget != null) {
                    stringResource(
                        R.string.edit_budget
                    )
                } else {
                    stringResource(R.string.create_budget)
                }
            )

            if (initialBudget != null) {
                Spacer(Modifier.weight(1f))

                ModalDelete {
                    deleteModalVisible = true
                }

                Spacer(Modifier.width(24.dp))
            }
        }

        Spacer(Modifier.height(24.dp))

        ModalNameInput(
            hint = stringResource(R.string.budget_name),
            autoFocusKeyboard = modal?.autoFocusKeyboard ?: true,
            textFieldValue = nameTextFieldValue,
            setTextFieldValue = {
                nameTextFieldValue = it
            }
        )

        Spacer(Modifier.height(24.dp))

        CategoriesRow(
            categories = modal?.categories ?: emptyList(),
            budgetCategoryIds = categoryIds,
            onSetBudgetCategoryIds = {
                categoryIds = it
            }
        )

        Spacer(Modifier.height(24.dp))

        ModalAmountSection(
            label = stringResource(R.string.budget_amount_uppercase),
            currency = modal?.baseCurrency ?: "",
            amount = amount,
            amountPaddingTop = 24.dp,
            amountPaddingBottom = 0.dp
        ) {
            amountModalVisible = true
        }

        Spacer(Modifier.height(16.dp))

        PeriodSelector(
            days = periodDays,
            start = periodStart,
            onDaysChange = { periodDays = it },
            onStartChange = { periodStart = it },
        )

        Spacer(Modifier.height(16.dp))

        RolloverSwitch(
            // Switched off and on again before saving, it carries on where it was.
            enabled = rolloverFrom != null,
            onChange = { on ->
                rolloverFrom = if (on) initialBudget?.rolloverFrom ?: LocalDate.now() else null
            }
        )

        Spacer(Modifier.height(16.dp))
    }

    val amountModalId = remember(modal, amount) {
        UUID.randomUUID()
    }
    AmountModal(
        id = amountModalId,
        visible = amountModalVisible,
        currency = modal?.baseCurrency ?: "",
        initialAmount = amount,
        dismiss = { amountModalVisible = false }
    ) {
        amount = it
    }

    DeleteModal(
        visible = deleteModalVisible,
        title = stringResource(R.string.confirm_deletion),
        description = stringResource(
            R.string.confirm_budget_deletion_warning,
            nameTextFieldValue.text
        ),
        dismiss = { deleteModalVisible = false }
    ) {
        if (initialBudget != null) {
            onDelete(initialBudget)
        }
        deleteModalVisible = false
        dismiss()
    }
}

private const val WEEK = 7
private const val TWO_WEEKS = 14
private const val MAX_PERIOD_DAYS = 366

private fun startOfWeek(): LocalDate = LocalDate.now()
    .with(TemporalAdjusters.previousOrSame(WeekFields.of(Locale.getDefault()).firstDayOfWeek))

/** How often the budget starts over. Anything but a month also needs a day to count from. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PeriodSelector(
    days: Int?,
    start: LocalDate,
    onDaysChange: (Int?) -> Unit,
    onStartChange: (LocalDate) -> Unit,
) {
    var custom by remember { mutableStateOf(days != null && days != WEEK) }
    val walletContext = localWalletCtx()
    Column(modifier = Modifier.padding(horizontal = 24.dp)) {
        Text(
            modifier = Modifier.padding(start = 8.dp),
            text = stringResource(R.string.budget_period),
            style = UI.typo.b2.style(fontWeight = FontWeight.Bold, color = UI.colors.pureInverse)
        )
        Spacer(Modifier.height(8.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ChoicePill(stringResource(R.string.budget_period_month), selected = days == null) {
                custom = false
                onDaysChange(null)
            }
            ChoicePill(stringResource(R.string.budget_period_week), selected = days != null && !custom) {
                custom = false
                onDaysChange(WEEK)
            }
            ChoicePill(stringResource(R.string.budget_period_custom), selected = custom) {
                if (!custom) onDaysChange(TWO_WEEKS)
                custom = true
            }
        }
        if (custom && days != null) {
            Spacer(Modifier.height(12.dp))
            NumberPill(
                value = days,
                label = stringResource(R.string.budget_period_days),
                range = 1..MAX_PERIOD_DAYS,
                onChange = onDaysChange,
            )
        }
        if (days != null) {
            Spacer(Modifier.height(4.dp))
            Text(
                modifier = Modifier
                    .clickable(role = Role.Button) {
                        walletContext.datePicker(initialDate = start) { onStartChange(it) }
                    }
                    .padding(horizontal = 8.dp, vertical = 14.dp),
                text = stringResource(
                    R.string.budget_period_counted_from,
                    DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).format(start),
                ),
                style = UI.typo.nB2.style(fontWeight = FontWeight.Medium, color = UI.colors.primary)
            )
        }
    }
}

@Composable
private fun RolloverSwitch(
    enabled: Boolean,
    onChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(value = enabled, role = Role.Switch, onValueChange = onChange)
            .padding(horizontal = 32.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.budget_rollover),
                style = UI.typo.b2.style(
                    fontWeight = FontWeight.Bold,
                    color = UI.colors.pureInverse
                )
            )
            Text(
                text = stringResource(R.string.budget_rollover_description),
                style = UI.typo.nC.style(
                    fontWeight = FontWeight.Normal,
                    color = UI.colors.gray
                )
            )
        }
        Spacer(Modifier.width(16.dp))
        Switch(checked = enabled, onCheckedChange = null)
    }
}

@Composable
private fun CategoriesRow(
    categories: List<Category>,
    budgetCategoryIds: List<UUID>,

    onSetBudgetCategoryIds: (List<UUID>) -> Unit,
) {
    Text(
        modifier = Modifier.padding(start = 32.dp),
        text = determineBudgetType(budgetCategoryIds.size),
        style = UI.typo.b1.style(
            fontWeight = FontWeight.Medium,
            color = UI.colors.pureInverse
        )
    )

    Spacer(Modifier.height(16.dp))

    LazyRow(
        modifier = Modifier.testTag("budget_categories_row")
    ) {
        item {
            Spacer(Modifier.width(24.dp))
        }

        items(items = categories) { category ->
            ListItem(
                icon = category.icon?.id,
                defaultIcon = R.drawable.ic_custom_category_s,
                text = category.name.value,
                selectedColor = category.color.value.toComposeColor().takeIf {
                    budgetCategoryIds.contains(category.id.value)
                }
            ) { selected ->
                if (selected) {
                    // remove category
                    onSetBudgetCategoryIds(budgetCategoryIds.filter { it != category.id.value })
                } else {
                    // add category
                    onSetBudgetCategoryIds(budgetCategoryIds.plus(category.id.value))
                }
            }
        }

        item {
            Spacer(Modifier.width(24.dp))
        }
    }
}

@Preview
@Composable
private fun Preview_create() {
    LocalWalletPreview {
        val cat1 = Category(
            name = NotBlankTrimmedString.unsafe("Science"),
            color = ColorInt(Purple1Dark.toArgb()),
            icon = IconAsset.unsafe("atom"),
            id = CategoryId(UUID.randomUUID()),
            orderNum = 0.0,
        )

        BudgetModal(
            modal = BudgetModalData(
                budget = null,
                baseCurrency = "BGN",
                categories = listOf(
                    cat1,
                    Category(
                        name = NotBlankTrimmedString.unsafe("Pet"),
                        color = ColorInt(Red3Light.toArgb()),
                        icon = IconAsset.unsafe("pet"),
                        id = CategoryId(UUID.randomUUID()),
                        orderNum = 0.0,
                    ),
                    Category(
                        name = NotBlankTrimmedString.unsafe("Home"),
                        color = ColorInt(Green.toArgb()),
                        icon = null,
                        id = CategoryId(UUID.randomUUID()),
                        orderNum = 0.0,
                    ),
                ),
                accounts = emptyList()
            ),
            onCreate = {},
            onEdit = {},
            onDelete = {}
        ) {
        }
    }
}

@Preview
@Composable
private fun Preview_edit() {
    LocalWalletPreview {
        val cat1 = Category(
            name = NotBlankTrimmedString.unsafe("Science"),
            color = ColorInt(Purple1Dark.toArgb()),
            icon = IconAsset.unsafe("atom"),
            id = CategoryId(UUID.randomUUID()),
            orderNum = 0.0,
        )

        BudgetModal(
            modal = BudgetModalData(
                budget = Budget(
                    name = "Shopping",
                    amount = 1250.0,
                    accountIdsSerialized = null,
                    categoryIdsSerialized = null,
                    orderId = 0.0
                ),
                baseCurrency = "BGN",
                categories = listOf(
                    cat1,
                    Category(
                        name = NotBlankTrimmedString.unsafe("Pet"),
                        color = ColorInt(Red3Light.toArgb()),
                        icon = IconAsset.unsafe("pet"),
                        id = CategoryId(UUID.randomUUID()),
                        orderNum = 0.0,
                    ),
                    Category(
                        name = NotBlankTrimmedString.unsafe("Home"),
                        color = ColorInt(Green.toArgb()),
                        icon = null,
                        id = CategoryId(UUID.randomUUID()),
                        orderNum = 0.0,
                    ),
                ),
                accounts = emptyList()
            ),
            onCreate = {},
            onEdit = {},
            onDelete = {}
        ) {
        }
    }
}
