package com.localwallet.home

import com.localwallet.navigation.RecapScreen
import com.localwallet.navigation.StreaksScreen
import com.localwallet.navigation.OwedScreen
import androidx.compose.foundation.layout.size
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.localwallet.base.legacy.Theme
import com.localwallet.design.l0_system.UI
import com.localwallet.design.l0_system.style
import com.localwallet.design.utils.thenIf
import com.localwallet.legacy.localWalletCtx
import com.localwallet.legacy.utils.clickableNoIndication
import com.localwallet.legacy.utils.colorLerp
import com.localwallet.legacy.utils.lerp
import com.localwallet.legacy.utils.navigationBarInset
import com.localwallet.legacy.utils.rememberInteractionSource
import com.localwallet.legacy.utils.rememberSwipeListenerState
import com.localwallet.legacy.utils.springBounce
import com.localwallet.legacy.utils.statusBarInset
import com.localwallet.legacy.utils.toDensityPx
import com.localwallet.legacy.utils.verticalSwipeListener
import com.localwallet.navigation.AppearanceScreen
import com.localwallet.navigation.BudgetScreen
import com.localwallet.navigation.CategoriesScreen
import com.localwallet.navigation.WalletPreview
import com.localwallet.navigation.LoansScreen
import com.localwallet.navigation.PlannedPaymentsScreen
import com.localwallet.navigation.ReportScreen
import com.localwallet.navigation.SearchScreen
import com.localwallet.navigation.SettingsScreen
import com.localwallet.navigation.navigation
import com.localwallet.ui.R
import com.localwallet.wallet.ui.theme.Gray
import com.localwallet.home.savings.SavingsGoalEvent
import com.localwallet.home.savings.SavingsGoalUi
import com.localwallet.home.savings.SavingsGoalsSection
import com.localwallet.home.savings.SavingsGoalsState
import kotlinx.collections.immutable.persistentListOf
import com.localwallet.wallet.ui.theme.components.CircleButtonFilled
import com.localwallet.wallet.ui.theme.components.WalletIcon
import com.localwallet.wallet.ui.theme.modal.AddModalBackHandling
import java.util.UUID
import kotlin.math.roundToInt

private const val SWIPE_UP_THRESHOLD_CLOSE_MORE_MENU = 300

@Composable
fun BoxWithConstraintsScope.MoreMenu(
    expanded: Boolean,

    balance: Double,
    currency: String,
    theme: Theme,

    savingsGoals: SavingsGoalsState,
    streak: Int,
    owedToMe: String?,

    setExpanded: (Boolean) -> Unit,
    onSwitchTheme: () -> Unit,
    onCurrencyClick: () -> Unit,
    onSavingsGoalEvent: (SavingsGoalEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val walletContext = localWalletCtx()

    val percentExpanded by animateFloatAsState(
        targetValue = if (expanded) 1f else 0f,
        animationSpec = springBounce(),
        label = ""
    )
    val iconRotation by animateFloatAsState(
        targetValue = if (expanded) -180f else 0f,
        animationSpec = springBounce(),
        label = ""
    )

    val buttonSizePx = 40.dp.toDensityPx()

    val xBase = walletContext.screenWidth - 24.dp.toDensityPx()
    val yBaseCollapsed = 20.dp.toDensityPx() + statusBarInset()
    val yBaseExpanded = walletContext.screenHeight - 48.dp.toDensityPx() - navigationBarInset()

    val yButton = lerp(
        start = yBaseCollapsed,
        end = yBaseExpanded - buttonSizePx,
        fraction = percentExpanded
    )

    // Background
    val colorMedium = UI.colors.medium
    if (percentExpanded > 0.01f) {
        Canvas(
            modifier = modifier
                .fillMaxSize()
                .clickableNoIndication(rememberInteractionSource()) {
                    // do nothing
                }
                .zIndex(500f)
        ) {
            val radiusCollapsed = buttonSizePx / 2f
            val radiusExpanded = walletContext.screenHeight * 1.5f
            val radius = lerp(radiusCollapsed, radiusExpanded, percentExpanded)

            val yBackground = lerp(
                start = yBaseCollapsed + radius,
                end = yBaseExpanded,
                fraction = percentExpanded
            )

            drawCircle(
                color = colorMedium,
                center = Offset(
                    x = xBase - buttonSizePx / 2f,
                    y = yBackground
                ),
                radius = radius
            )
        }
    }

    if (percentExpanded > 0.01f) {
        Column(
            modifier = modifier
                .statusBarsPadding()
                .navigationBarsPadding()
                .fillMaxSize()
                .alpha(percentExpanded)
                .verticalScroll(rememberScrollState())
                .zIndex(510f)
                .verticalSwipeListener(
                    sensitivity = SWIPE_UP_THRESHOLD_CLOSE_MORE_MENU,
                    state = rememberSwipeListenerState(),
                    onSwipeUp = {
                        setExpanded(false)
                    }
                )
        ) {
            val modalId = remember {
                UUID.randomUUID()
            }

            AddModalBackHandling(
                modalId = modalId,
                visible = expanded
            ) {
                setExpanded(false)
            }

            Content(
                theme = theme,
                onSwitchTheme = onSwitchTheme,
                balance = balance,
                currency = currency,
                savingsGoals = savingsGoals,
                streak = streak,
                owedToMe = owedToMe,
                onCurrencyClick = onCurrencyClick,
                onSavingsGoalEvent = onSavingsGoalEvent
            )
        }
    }

    CircleButtonFilled(
        modifier = Modifier
            .layout { measurable, constraints ->
                val placeable = measurable.measure(constraints)

                layout(placeable.width, placeable.height) {
                    placeable.place(
                        x = xBase.roundToInt() - buttonSizePx.roundToInt(),
                        y = yButton.roundToInt()
                    )
                }
            }
            .rotate(iconRotation)
            .thenIf(expanded) {
                zIndex(520f)
            }
            .testTag("home_more_menu_arrow"),
        backgroundColor = colorLerp(UI.colors.medium, UI.colors.pure, percentExpanded),
        icon = R.drawable.ic_expandarrow,
        contentDescription = stringResource(if (expanded) R.string.close else R.string.open_menu)
    ) {
        setExpanded(!expanded)
    }
}

@Composable
private fun ColumnScope.Content(
    balance: Double,
    currency: String,
    theme: Theme,
    savingsGoals: SavingsGoalsState,
    streak: Int,
    owedToMe: String?,

    onSwitchTheme: () -> Unit,
    onCurrencyClick: () -> Unit,
    onSavingsGoalEvent: (SavingsGoalEvent) -> Unit,
) {
    Spacer(Modifier.height(24.dp))

    val nav = navigation()
    SearchButton {
        nav.navigateTo(
            screen = SearchScreen
        )
    }

    Spacer(Modifier.height(16.dp))

    QuickAccess(
        theme = theme,
        streak = streak,
        owedToMe = owedToMe,
        onSwitchTheme = onSwitchTheme
    )

    Spacer(Modifier.height(40.dp))

    // Replaces the single savings-goal figure. One number could not say how
    // far along any individual thing the user is saving for actually is.
    SavingsGoalsSection(
        state = savingsGoals,
        onEvent = onSavingsGoalEvent,
    )

    Spacer(Modifier.weight(1f))
}

@Composable
private fun SearchButton(
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(UI.shapes.rFull)
            .background(UI.colors.pure)
            .border(1.dp, Gray, UI.shapes.rFull)
            .clickable {
                onClick()
            },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Spacer(Modifier.width(12.dp))

        WalletIcon(icon = R.drawable.ic_search)

        Spacer(Modifier.width(12.dp))

        Text(
            modifier = Modifier.padding(
                vertical = 12.dp,
            ),
            text = stringResource(R.string.search_transactions),
            style = UI.typo.b2.style(
                fontWeight = FontWeight.SemiBold,
                color = UI.colors.pureInverse
            )
        )

        Spacer(Modifier.width(16.dp))
    }
}

@Composable
private fun QuickAccess(
    theme: Theme,
    streak: Int,
    owedToMe: String?,
    onSwitchTheme: () -> Unit
) {
    Column {
        val nav = navigation()

        Text(
            modifier = Modifier.padding(start = 24.dp),
            text = stringResource(R.string.quick_access),
            style = UI.typo.b2.style()
        )

        Spacer(Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Start,
            verticalAlignment = Alignment.Top
        ) {
            Spacer(Modifier.weight(1f))

            MoreMenuButton(
                icon = R.drawable.home_more_menu_settings,
                label = stringResource(R.string.settings)
            ) {
                nav.navigateTo(SettingsScreen)
            }

            Spacer(Modifier.weight(1f))

            MoreMenuButton(
                icon = R.drawable.home_more_menu_categories,
                label = stringResource(R.string.categories)
            ) {
                nav.navigateTo(CategoriesScreen)
            }

            Spacer(Modifier.weight(1f))

            MoreMenuButton(
                icon = when (theme) {
                    Theme.LIGHT -> R.drawable.home_more_menu_light_mode
                    Theme.DARK -> R.drawable.home_more_menu_dark_mode
                    Theme.AMOLED_DARK -> R.drawable.home_more_menu_amoled_dark_mode
                    Theme.AUTO -> R.drawable.home_more_menu_auto_mode
                },
                label = when (theme) {
                    Theme.LIGHT -> stringResource(R.string.light_mode)
                    Theme.DARK -> stringResource(R.string.dark_mode)
                    Theme.AMOLED_DARK -> stringResource(R.string.amoled_mode)
                    Theme.AUTO -> stringResource(R.string.auto_mode)
                },
                backgroundColor = when (theme) {
                    Theme.LIGHT -> UI.colors.pure
                    Theme.DARK -> UI.colors.pureInverse
                    Theme.AMOLED_DARK -> UI.colors.pureInverse
                    Theme.AUTO -> UI.colors.pure
                },
                tint = when (theme) {
                    Theme.LIGHT -> UI.colors.pureInverse
                    Theme.DARK -> UI.colors.pure
                    Theme.AMOLED_DARK -> UI.colors.pure
                    Theme.AUTO -> UI.colors.pureInverse
                }
            ) {
                onSwitchTheme()
            }

            Spacer(Modifier.weight(1f))

            MoreMenuButton(
                icon = R.drawable.home_more_menu_planned_payments,
                label = stringResource(R.string.planned_payments)
            ) {
                nav.navigateTo(PlannedPaymentsScreen)
            }

            Spacer(Modifier.weight(1f))
        }

        Spacer(Modifier.height(16.dp))

        // Second Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Start,
            verticalAlignment = Alignment.Top
        ) {
            Spacer(Modifier.weight(1f))

            MoreMenuButton(
                icon = R.drawable.ic_vue_design_color_swatch,
                label = stringResource(R.string.appearance)
            ) {
                nav.navigateTo(AppearanceScreen)
            }

            Spacer(Modifier.weight(1f))

            MoreMenuButton(
                icon = R.drawable.home_more_menu_reports,
                label = stringResource(R.string.reports),
            ) {
                nav.navigateTo(ReportScreen)
            }

            Spacer(Modifier.weight(1f))

            MoreMenuButton(
                icon = R.drawable.home_more_menu_budgets,
                label = stringResource(R.string.budgets),
            ) {
                nav.navigateTo(BudgetScreen)
            }

            Spacer(Modifier.weight(1f))

            MoreMenuButton(
                icon = R.drawable.home_more_menu_loans,
                label = stringResource(R.string.loans),
            ) {
                nav.navigateTo(LoansScreen)
            }

            Spacer(Modifier.weight(1f))
        }

        Spacer(Modifier.height(16.dp))

        MenuRow(
            icon = R.drawable.ic_vue_money_recive,
            text = stringResource(R.string.owed_to_me),
            value = owedToMe
        ) { nav.navigateTo(OwedScreen) }

        Spacer(Modifier.height(8.dp))

        MenuRow(
            icon = R.drawable.ic_vue_main_cup,
            text = stringResource(R.string.streaks),
            value = streak.takeIf { it > 0 }?.let { pluralStringResource(R.plurals.streak_days, it, it) }
        ) { nav.navigateTo(StreaksScreen) }

        Spacer(Modifier.height(8.dp))

        MenuRow(
            icon = R.drawable.ic_vue_main_calendar,
            text = stringResource(R.string.monthly_recap),
            value = null
        ) { nav.navigateTo(RecapScreen) }
    }
}

/** Not more round buttons: they would leave a third row half empty. */
@Composable
private fun MenuRow(@DrawableRes icon: Int, text: String, value: String?, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            .clip(UI.shapes.r4)
            .background(UI.colors.medium)
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        WalletIcon(
            modifier = Modifier.size(24.dp),
            icon = icon,
            tint = UI.colors.pureInverse
        )
        Spacer(Modifier.width(12.dp))
        Text(
            modifier = Modifier.weight(1f),
            text = text,
            style = UI.typo.b2.style(
                color = UI.colors.pureInverse,
                fontWeight = FontWeight.Bold
            )
        )
        if (value != null) {
            Spacer(Modifier.width(12.dp))
            Text(
                text = value,
                style = UI.typo.nB2.style(
                    color = UI.colors.gray,
                    fontWeight = FontWeight.Normal
                )
            )
        }
    }
}

@Composable
private fun MoreMenuButton(
    @DrawableRes icon: Int,
    label: String,

    backgroundColor: Color = UI.colors.pure,
    tint: Color = UI.colors.pureInverse,
    expandPadding: Dp = 14.dp,

    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        CircleButtonFilled(
            icon = icon,
            contentDescription = label,
            backgroundColor = backgroundColor,
            tint = tint,
            clickAreaPadding = expandPadding,
            onClick = onClick
        )

        Spacer(Modifier.height(8.dp))

        Text(
            modifier = Modifier
                .defaultMinSize(minWidth = 92.dp)
                .clickableNoIndication(rememberInteractionSource()) {
                    onClick()
                },
            text = label,
            style = UI.typo.c.style(
                color = UI.colors.pureInverse,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center
            )
        )
    }
}

@Preview
@Composable
private fun BoxWithConstraintsScope.Preview_Expanded() {
    WalletPreview {
        MoreMenu(
            expanded = true,
            balance = 7523.43,
            savingsGoals = SavingsGoalsState(
                goals = persistentListOf(
                    SavingsGoalUi(
                        id = UUID.randomUUID(),
                        name = "New phone",
                        saved = 18000.0,
                        target = 65000.0,
                        currency = "INR",
                    ),
                    SavingsGoalUi(
                        id = UUID.randomUUID(),
                        name = "Monitor",
                        saved = 12000.0,
                        target = 12000.0,
                        currency = "INR",
                    ),
                ),
                currency = "INR",
            ),
            streak = 5,
            owedToMe = null,
            onSavingsGoalEvent = {},
            currency = "BGN",
            theme = Theme.LIGHT,
            setExpanded = {
            },
            onSwitchTheme = {},
            onCurrencyClick = {}
        )
    }
}

@Preview
@Composable
private fun BoxWithConstraintsScope.Preview() {
    WalletPreview {
        var expanded by remember { mutableStateOf(false) }

        MoreMenu(
            expanded = expanded,
            balance = 7523.43,
            savingsGoals = SavingsGoalsState(
                goals = persistentListOf(
                    SavingsGoalUi(
                        id = UUID.randomUUID(),
                        name = "New phone",
                        saved = 18000.0,
                        target = 65000.0,
                        currency = "INR",
                    ),
                    SavingsGoalUi(
                        id = UUID.randomUUID(),
                        name = "Monitor",
                        saved = 12000.0,
                        target = 12000.0,
                        currency = "INR",
                    ),
                ),
                currency = "INR",
            ),
            streak = 5,
            owedToMe = null,
            onSavingsGoalEvent = {},
            currency = "BGN",
            theme = Theme.LIGHT,
            setExpanded = {
                expanded = it
            },
            onSwitchTheme = {},
            onCurrencyClick = {}
        )
    }
}
