package com.localwallet.legacy.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.localwallet.design.l0_system.UI
import com.localwallet.design.l0_system.style
import com.localwallet.ui.R
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.time.temporal.WeekFields
import java.util.Locale

/** The days of [month] under their weekdays, in weeks that start as they do where the user lives. */
@Composable
fun MonthGrid(month: YearMonth, modifier: Modifier = Modifier, day: @Composable RowScope.(LocalDate) -> Unit) {
    val firstDay = WeekFields.of(Locale.getDefault()).firstDayOfWeek
    val lead = (month.atDay(1).dayOfWeek.value - firstDay.value + DAYS) % DAYS
    val weeks = (lead + month.lengthOfMonth() + DAYS - 1) / DAYS

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(CELL_GAP)) {
        Row(horizontalArrangement = Arrangement.spacedBy(CELL_GAP)) {
            repeat(DAYS) { column ->
                Text(
                    modifier = Modifier.weight(1f),
                    text = firstDay.plus(column.toLong())
                        .getDisplayName(TextStyle.NARROW, Locale.getDefault()),
                    textAlign = TextAlign.Center,
                    style = UI.typo.nC.style(color = UI.colors.gray, fontWeight = FontWeight.Normal),
                )
            }
        }
        repeat(weeks) { week ->
            Row(horizontalArrangement = Arrangement.spacedBy(CELL_GAP)) {
                repeat(DAYS) { column ->
                    val number = week * DAYS + column - lead + 1
                    if (number in 1..month.lengthOfMonth()) {
                        day(month.atDay(number))
                    } else {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
fun MonthArrow(pointsLeft: Boolean, label: String, enabled: Boolean, onClick: () -> Unit) {
    IconButton(onClick = onClick, enabled = enabled) {
        Icon(
            modifier = Modifier.rotate(if (pointsLeft) HALF_TURN else 0f),
            painter = painterResource(R.drawable.ic_arrow_right),
            contentDescription = label,
            tint = UI.colors.pureInverse.copy(alpha = if (enabled) 1f else DISABLED_ALPHA),
        )
    }
}

private val CELL_GAP = 3.dp
private const val DAYS = 7
private const val HALF_TURN = 180f
private const val DISABLED_ALPHA = 0.3f
