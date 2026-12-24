package com.localwallet.loans.loan

import com.localwallet.legacy.ui.component.ItemBadge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.localwallet.base.legacy.Theme
import com.localwallet.data.model.LoanType
import com.localwallet.design.l0_system.UI
import com.localwallet.design.l0_system.style
import com.localwallet.legacy.LocalWalletPreview
import com.localwallet.legacy.datamodel.Loan
import com.localwallet.legacy.humanReadableType
import com.localwallet.legacy.localWalletCtx
import com.localwallet.legacy.utils.getDefaultFIATCurrency
import com.localwallet.legacy.utils.horizontalSwipeListener
import com.localwallet.legacy.utils.rememberSwipeListenerState
import com.localwallet.loans.loan.Constants.SWIPE_HORIZONTAL_THRESHOLD
import com.localwallet.loans.loan.data.DisplayLoan
import com.localwallet.navigation.LoanDetailsScreen
import com.localwallet.navigation.LoansScreen
import com.localwallet.navigation.navigation
import com.localwallet.ui.R
import com.localwallet.ui.rememberScrollPositionListState
import com.localwallet.wallet.ui.theme.Blue
import com.localwallet.wallet.ui.theme.Gray
import com.localwallet.wallet.ui.theme.components.BalanceRow
import com.localwallet.wallet.ui.theme.components.CircleButtonFilled
import com.localwallet.wallet.ui.theme.components.WalletIcon
import com.localwallet.wallet.ui.theme.components.ProgressBar
import com.localwallet.wallet.ui.theme.components.ReorderButton
import com.localwallet.wallet.ui.theme.components.ReorderModalSingleType
import com.localwallet.wallet.ui.theme.modal.LoanModal
import com.localwallet.wallet.ui.theme.toComposeColor
import kotlinx.collections.immutable.persistentListOf
import java.time.Instant
import java.time.LocalDateTime

@Composable
fun BoxWithConstraintsScope.LoansScreen(screen: LoansScreen) {
    val viewModel: LoanViewModel = viewModel()
    val state = viewModel.uiState()
    UI(
        state = state,
        onEventHandler = viewModel::onEvent
    )
}

@Composable
private fun BoxWithConstraintsScope.UI(
    state: LoanScreenState,
    onEventHandler: (LoanScreenEvent) -> Unit = {}
) {
    val nav = navigation()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding()
            .horizontalSwipeListener(
                sensitivity = SWIPE_HORIZONTAL_THRESHOLD,
                state = rememberSwipeListenerState(),
                onSwipeLeft = {
                    onEventHandler.invoke(LoanScreenEvent.OnTabChanged(LoanTab.COMPLETED))
                },
                onSwipeRight = {
                    onEventHandler.invoke(LoanScreenEvent.OnTabChanged(LoanTab.PENDING))
                }
            )
    ) {
        Spacer(Modifier.height(32.dp))

        Toolbar(
            onDismiss = { nav.back() },
            setReorderModalVisible = { onEventHandler.invoke(LoanScreenEvent.OnReOrderModalShow(show = it)) },
            state.totalOweAmount,
            state.totalOwedAmount
        )

        Spacer(Modifier.height(8.dp))

        val scrollState = rememberScrollPositionListState(
            key = "loans_lazy_column",
            initialFirstVisibleItemIndex = localWalletCtx()
                .loanListState?.firstVisibleItemIndex ?: 0,
            initialFirstVisibleItemScrollOffset = localWalletCtx()
                .loanListState?.firstVisibleItemScrollOffset ?: 0
        )

        val loans = if (state.selectedTab == LoanTab.PENDING) {
            state.pendingLoans
        } else {
            state.completedLoans
        }

        LazyColumn(state = scrollState) {
            items(loans) { item ->
                Spacer(Modifier.height(16.dp))

                LoanItem(
                    displayLoan = item
                ) {
                    nav.navigateTo(
                        screen = LoanDetailsScreen(
                            loanId = item.loan.id
                        )
                    )
                }
            }

            item {
                Spacer(Modifier.height(150.dp)) // scroll hack
            }
        }

        if (loans.isEmpty()) {
            Spacer(Modifier.weight(1f))

            NoLoansEmptyState(
                emptyStateTitle = stringResource(R.string.no_loans),
                emptyStateText = stringResource(R.string.no_loans_description)
            )

            Spacer(Modifier.weight(1f))
        }

        Spacer(Modifier.height(150.dp)) // scroll hack
    }

    LoanBottomBar(
        tab = state.selectedTab,
        selectTab = { onEventHandler.invoke(LoanScreenEvent.OnTabChanged(it)) },
        onAdd = {
            onEventHandler.invoke(LoanScreenEvent.OnAddLoan)
        }
    )

    ReorderModalSingleType(
        visible = state.reorderModalVisible,
        initialItems = if (state.selectedTab == LoanTab.PENDING) state.pendingLoans else state.completedLoans,
        dismiss = {
            onEventHandler.invoke(LoanScreenEvent.OnReOrderModalShow(show = false))
        },
        onReordered = {
            onEventHandler.invoke(LoanScreenEvent.OnReordered(reorderedList = it))
        }
    ) { _, item ->
        Text(
            modifier = Modifier
                .fillMaxWidth()
                .padding(end = 24.dp)
                .padding(vertical = 8.dp),
            text = item.loan.name,
            style = UI.typo.b1.style(
                color = UI.colors.pureInverse,
                fontWeight = FontWeight.Bold
            )
        )
    }

    if (state.loanModalData != null) {
        LoanModal(
            accounts = state.accounts,
            onCreateAccount = {
                onEventHandler.invoke(LoanScreenEvent.OnCreateAccount(accountData = it))
            },
            modal = state.loanModalData,
            onCreateLoan = {
                onEventHandler.invoke(LoanScreenEvent.OnLoanCreate(createLoanData = it))
            },
            onEditLoan = { _, _ -> },
            dismiss = {
                onEventHandler.invoke(LoanScreenEvent.OnLoanModalDismiss)
            },
            dateTime = state.dateTime,
            onSetDate = {
                onEventHandler.invoke(LoanScreenEvent.OnChangeDate)
            },
            onSetTime = {
                onEventHandler.invoke(LoanScreenEvent.OnChangeTime)
            }
        )
    }
}

@Composable
private fun Toolbar(
    onDismiss: () -> Unit,
    setReorderModalVisible: (Boolean) -> Unit,
    totalOweAmount: String,
    totalOwedAmount: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(start = 24.dp, end = 16.dp)
        ) {
            Text(
                text = stringResource(R.string.loans),
                style = UI.typo.h2.style(
                    color = UI.colors.pureInverse,
                    fontWeight = FontWeight.ExtraBold
                )
            )
            if (totalOweAmount.isNotEmpty()) {
                Text(
                    text = stringResource(R.string.you_owe, totalOweAmount),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
            }
            if (totalOwedAmount.isNotEmpty()) {
                Text(
                    text = stringResource(R.string.you_are_owed, totalOwedAmount),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        CircleButtonFilled(
            modifier = Modifier,
            icon = R.drawable.ic_dismiss,
            onClick = onDismiss
        )

        Spacer(Modifier.width(8.dp))

        ReorderButton {
            setReorderModalVisible(true)
        }

        Spacer(Modifier.width(24.dp))
    }
}

@Composable
private fun LoanItem(
    displayLoan: DisplayLoan,
    onClick: () -> Unit
) {
    val loan = displayLoan.loan

    Column(
        modifier = Modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            .clip(UI.shapes.r4)
            .background(UI.colors.medium)
            .testTag("loan_item")
            .clickable(onClick = onClick)
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ItemBadge(
                color = loan.color.toComposeColor(),
                iconName = loan.icon,
                defaultIcon = R.drawable.ic_custom_loan_s,
            )
            Spacer(Modifier.width(12.dp))
            Text(
                modifier = Modifier.weight(1f, fill = false),
                text = loan.name,
                style = UI.typo.b2.style(
                    color = UI.colors.pureInverse,
                    fontWeight = FontWeight.Bold
                )
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = loan.humanReadableType(),
                style = UI.typo.c.style(color = UI.colors.gray)
            )
        }

        Spacer(Modifier.height(12.dp))

        BalanceRow(
            currency = displayLoan.currencyCode ?: getDefaultFIATCurrency().currencyCode,
            balance = displayLoan.loanTotalAmount - displayLoan.amountPaid,
            balanceFontSize = 28.sp,
            currencyFontSize = 28.sp,
            currencyUpfront = false
        )

        Spacer(Modifier.height(12.dp))

        ProgressBar(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp),
            notFilledColor = UI.colors.pure,
            percent = displayLoan.percentPaid
        )

        if (displayLoan.formattedDisplayText.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = displayLoan.formattedDisplayText,
                style = UI.typo.nC.style(
                    color = UI.colors.gray,
                    fontWeight = FontWeight.Normal
                )
            )
        }
    }
}

@Composable
private fun NoLoansEmptyState(
    emptyStateTitle: String,
    emptyStateText: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(32.dp))

        WalletIcon(
            icon = R.drawable.ic_custom_loan_l,
            tint = Gray
        )

        Spacer(Modifier.height(24.dp))

        Text(
            text = emptyStateTitle,
            style = UI.typo.b1.style(
                color = Gray,
                fontWeight = FontWeight.ExtraBold
            )
        )

        Spacer(Modifier.height(8.dp))

        Text(
            modifier = Modifier.padding(horizontal = 32.dp),
            text = emptyStateText,
            style = UI.typo.b2.style(
                color = Gray,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center
            )
        )

        Spacer(Modifier.height(96.dp))
    }
}

/** For Preview purpose **/
private val testDateTime = LocalDateTime.of(2023, 4, 20, 0, 35)

@Preview
@Composable
private fun Preview(theme: Theme = Theme.LIGHT) {
    val state = LoanScreenState(
        baseCurrency = "BGN",
        selectedTab = LoanTab.PENDING,
        completedLoans = persistentListOf(
            DisplayLoan(
                loan = Loan(
                    name = "Loan 3",
                    icon = "bank",
                    color = Blue.toArgb(),
                    amount = 7000.0,
                    type = LoanType.LEND,
                    dateTime = testDateTime
                ),
                loanTotalAmount = 7000.0,
                amountPaid = 8000.0,
                percentPaid = 0.8
            ),
        ),
        pendingLoans = persistentListOf(
            DisplayLoan(
                loan = Loan(
                    name = "Loan 3",
                    icon = "bank",
                    color = Blue.toArgb(),
                    amount = 7000.0,
                    type = LoanType.LEND,
                    dateTime = testDateTime
                ),
                loanTotalAmount = 7000.0,
                amountPaid = 8000.0,
                percentPaid = 0.8
            ),
        ),
        accounts = persistentListOf(),
        totalOweAmount = "1000.00 INR",
        totalOwedAmount = "1500.0 INR",
        loanModalData = null,
        reorderModalVisible = false,
        selectedAccount = null,
        paidOffLoanVisibility = true,
        dateTime = Instant.now()
    )
    LocalWalletPreview(theme) {
        UI(
            state = state
        ) {}
    }
}

/** For screenshot testing */
@Composable
fun LoanScreenUiTest(isDark: Boolean) {
    val theme = when (isDark) {
        true -> Theme.DARK
        false -> Theme.LIGHT
    }
    Preview(theme)
}