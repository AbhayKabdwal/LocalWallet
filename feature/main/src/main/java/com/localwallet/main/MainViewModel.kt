package com.localwallet.main

import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.localwallet.base.legacy.SharedPrefs
import com.localwallet.data.repository.CurrencyRepository
import com.localwallet.frp.test.TestIdlingResource
import com.localwallet.legacy.LocalWalletCtx
import com.localwallet.legacy.data.model.MainTab
import com.localwallet.legacy.domain.deprecated.logic.AccountCreator
import com.localwallet.legacy.utils.asLiveData
import com.localwallet.navigation.MainScreen
import com.localwallet.navigation.Navigation
import com.localwallet.wallet.domain.deprecated.logic.model.CreateAccountData
import com.localwallet.smsimport.domain.MoveLearnedRulesUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MainViewModel @Inject constructor(
    private val walletContext: LocalWalletCtx,
    private val nav: Navigation,
    private val accountCreator: AccountCreator,
    private val sharedPrefs: SharedPrefs,
    private val currencyRepository: CurrencyRepository,
    private val moveLearnedRules: MoveLearnedRulesUseCase,
) : ViewModel() {

    private val _currency = MutableLiveData<String>()
    val currency = _currency.asLiveData()

    fun start(screen: MainScreen) {
        nav.onBackPressed[screen] = {
            if (walletContext.mainTab == MainTab.ACCOUNTS) {
                walletContext.selectMainTab(MainTab.HOME)
                true
            } else {
                // Exiting (the backstack will close the app)
                false
            }
        }

        nav.leavesAppOnBack[screen] = { walletContext.mainTab == MainTab.HOME }

        viewModelScope.launch {
            TestIdlingResource.increment()

            val baseCurrency = currencyRepository.getBaseCurrency()
            _currency.value = baseCurrency.code

            walletContext.dataBackupCompleted =
                sharedPrefs.getBoolean(SharedPrefs.DATA_BACKUP_COMPLETED, false)

            moveLearnedRules.move()

            TestIdlingResource.decrement()
        }
    }

    fun selectTab(tab: MainTab) {
        walletContext.selectMainTab(tab)
    }

    fun createAccount(data: CreateAccountData) {
        viewModelScope.launch {
            TestIdlingResource.increment()

            accountCreator.createAccount(data) {}

            TestIdlingResource.decrement()
        }
    }
}
