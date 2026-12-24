package com.localwallet

import com.localwallet.planned.calendar.BillCalendarScreenImpl
import com.localwallet.reports.recap.RecapScreenImpl
import com.localwallet.autobackup.AutoBackupScreenImpl
import com.localwallet.navigation.BillCalendarScreen
import com.localwallet.navigation.RecapScreen
import com.localwallet.navigation.AutoBackupScreen
import com.localwallet.navigation.StreaksScreen
import com.localwallet.navigation.OwedScreen
import com.localwallet.navigation.CategoryRulesScreen
import com.localwallet.loans.owed.OwedScreenImpl
import com.localwallet.categories.rules.CategoryRulesScreenImpl
import com.localwallet.streaks.StreaksScreenImpl
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.runtime.Composable
import com.localwallet.attributions.AttributionsScreenImpl
import com.localwallet.balance.BalanceScreen
import com.localwallet.budgets.BudgetScreen
import com.localwallet.categories.CategoriesScreen
import com.localwallet.disclaimer.DisclaimerScreenImpl
import com.localwallet.exchangerates.ExchangeRatesScreen
import com.localwallet.features.FeaturesScreenImpl
import com.localwallet.importdata.csv.CSVScreen
import com.localwallet.importdata.csvimport.ImportCSVScreen
import com.localwallet.loans.loan.LoansScreen
import com.localwallet.loans.loandetails.LoanDetailsScreen
import com.localwallet.main.MainScreen
import com.localwallet.appearance.AppearanceScreenImpl
import com.localwallet.navigation.AppearanceScreen
import com.localwallet.navigation.SmsFormatsScreen
import com.localwallet.navigation.SmsReviewScreen
import com.localwallet.navigation.SmsTeachFormatScreen
import com.localwallet.smsimport.ui.SmsReviewScreenImpl
import com.localwallet.smsimport.ui.formats.SmsFormatsScreenImpl
import com.localwallet.smsimport.ui.formats.SmsTeachFormatScreenImpl
import com.localwallet.navigation.AttributionsScreen
import com.localwallet.navigation.BalanceScreen
import com.localwallet.navigation.BudgetScreen
import com.localwallet.navigation.CSVScreen
import com.localwallet.navigation.CategoriesScreen
import com.localwallet.navigation.DisclaimerScreen
import com.localwallet.navigation.EditPlannedScreen
import com.localwallet.navigation.EditTransactionScreen
import com.localwallet.navigation.ExchangeRatesScreen
import com.localwallet.navigation.FeaturesScreen
import com.localwallet.navigation.ImportScreen
import com.localwallet.navigation.LoanDetailsScreen
import com.localwallet.navigation.LoansScreen
import com.localwallet.navigation.MainScreen
import com.localwallet.navigation.OnboardingScreen
import com.localwallet.navigation.PieChartStatisticScreen
import com.localwallet.navigation.PlannedPaymentsScreen
import com.localwallet.navigation.ReportScreen
import com.localwallet.navigation.Screen
import com.localwallet.navigation.SearchScreen
import com.localwallet.navigation.SettingsScreen
import com.localwallet.navigation.TransactionsScreen
import com.localwallet.onboarding.OnboardingScreen
import com.localwallet.piechart.PieChartStatisticScreen
import com.localwallet.planned.edit.EditPlannedScreen
import com.localwallet.planned.list.PlannedPaymentsScreen
import com.localwallet.reports.ReportScreen
import com.localwallet.search.SearchScreen
import com.localwallet.settings.SettingsScreen
import com.localwallet.transaction.EditTransactionScreen
import com.localwallet.transactions.TransactionsScreen

@ExperimentalFoundationApi
@ExperimentalAnimationApi
@Composable
@Suppress("CyclomaticComplexMethod", "FunctionNaming")
fun BoxWithConstraintsScope.WalletNavGraph(screen: Screen?) {
    when (screen) {
        null -> {
            // show nothing
        }

        is MainScreen -> MainScreen(screen = screen)
        is OnboardingScreen -> OnboardingScreen(screen = screen)
        is ExchangeRatesScreen -> ExchangeRatesScreen()
        is EditTransactionScreen -> EditTransactionScreen(screen = screen)
        is TransactionsScreen -> TransactionsScreen(screen = screen)
        is PieChartStatisticScreen -> PieChartStatisticScreen(screen = screen)
        is CategoriesScreen -> CategoriesScreen(screen = screen)
        is SettingsScreen -> SettingsScreen()
        is PlannedPaymentsScreen -> PlannedPaymentsScreen(screen = screen)
        is EditPlannedScreen -> EditPlannedScreen(screen = screen)
        is BalanceScreen -> BalanceScreen(screen = screen)
        is ImportScreen -> ImportCSVScreen(screen = screen)
        is ReportScreen -> ReportScreen(screen = screen)
        is BudgetScreen -> BudgetScreen(screen = screen)
        is LoansScreen -> LoansScreen(screen = screen)
        is LoanDetailsScreen -> LoanDetailsScreen(screen = screen)
        is SearchScreen -> SearchScreen(screen = screen)
        is CSVScreen -> CSVScreen(screen = screen)
        StreaksScreen -> StreaksScreenImpl()
        OwedScreen -> OwedScreenImpl()
        CategoryRulesScreen -> CategoryRulesScreenImpl()
        AutoBackupScreen -> AutoBackupScreenImpl()
        RecapScreen -> RecapScreenImpl()
        BillCalendarScreen -> BillCalendarScreenImpl()
        FeaturesScreen -> FeaturesScreenImpl()
        AttributionsScreen -> AttributionsScreenImpl()
        DisclaimerScreen -> DisclaimerScreenImpl()
        AppearanceScreen -> AppearanceScreenImpl()
        SmsReviewScreen -> SmsReviewScreenImpl()
        SmsFormatsScreen -> SmsFormatsScreenImpl()
        is SmsTeachFormatScreen -> SmsTeachFormatScreenImpl(screen = screen)
    }
}
