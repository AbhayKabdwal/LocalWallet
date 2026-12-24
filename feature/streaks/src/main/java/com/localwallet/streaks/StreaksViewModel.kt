package com.localwallet.streaks

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewModelScope
import com.localwallet.base.time.TimeProvider
import com.localwallet.data.db.dao.read.SavingsGoalDao
import com.localwallet.domain.usecase.streak.StreakUseCase
import com.localwallet.ui.ComposeViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.temporal.WeekFields
import java.util.Locale
import javax.inject.Inject

/** Null until loaded. */
@Stable
@HiltViewModel
class StreaksViewModel @Inject constructor(
    private val streakUseCase: StreakUseCase,
    private val savingsGoalDao: SavingsGoalDao,
    private val timeProvider: TimeProvider,
) : ComposeViewModel<StreaksState?, NothingSpentToday>() {

    private var state by mutableStateOf<StreaksState?>(null)

    @Composable
    override fun uiState(): StreaksState? {
        LaunchedEffect(Unit) { load() }
        return state
    }

    override fun onEvent(event: NothingSpentToday) {
        streakUseCase.setNoSpend(timeProvider.localDateNow(), event.yes)
        viewModelScope.launch { load() }
    }

    private suspend fun load() {
        state = withContext(Dispatchers.IO) {
            StreaksCalculator.calculate(
                recorded = streakUseCase.days(),
                goalsReached = savingsGoalDao.findAllIncludingArchived()
                    .count { it.targetAmount > 0 && it.savedAmount >= it.targetAmount },
                today = timeProvider.localDateNow(),
                firstDayOfWeek = WeekFields.of(Locale.getDefault()).firstDayOfWeek,
            )
        }
    }
}
