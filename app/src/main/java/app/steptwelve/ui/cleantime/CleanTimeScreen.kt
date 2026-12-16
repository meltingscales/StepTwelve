package app.steptwelve.ui.cleantime

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.steptwelve.R
import app.steptwelve.domain.Chip
import app.steptwelve.domain.CleanTime
import app.steptwelve.ui.MainViewModel
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

private const val SERENITY_PRAYER =
    "God, grant me the serenity\nto accept the things I cannot change,\ncourage to change the things I can,\nand wisdom to know the difference."

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CleanTimeScreen(viewModel: MainViewModel) {
    val context = LocalContext.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val sobrietyDate = settings?.sobrietyLocalDate
    val today = LocalDate.now()
    val cleanTime = sobrietyDate?.let { CleanTime.of(it, today) }
    var showPicker by remember { mutableStateOf(false) }
    val dateFormat = remember { DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG) }

    // Matches the unlabeled tab when the discreet icon is on.
    val title = if (settings?.discreetIcon == true) "Counter" else "Clean time"
    Scaffold(topBar = { TopAppBar(title = { Text(title) }) }) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (sobrietyDate == null) {
                Text(
                    "Set your sobriety date to see your clean time.",
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = TextAlign.Center,
                )
                Button(onClick = { showPicker = true }) { Text("Set sobriety date") }
            } else {
                Card(Modifier.fillMaxWidth()) {
                    Column(
                        Modifier.fillMaxWidth().padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        if (cleanTime == null) {
                            Text("Your sobriety date is in the future.", textAlign = TextAlign.Center)
                        } else {
                            cleanTime.earned.lastOrNull()?.let { ChipImage(it, earned = true, size = 140.dp) }
                            Text(
                                "%,d".format(cleanTime.totalDays),
                                style = MaterialTheme.typography.displayLarge,
                                modifier = Modifier.semantics { heading() },
                            )
                            Text(if (cleanTime.totalDays == 1L) "day clean" else "days clean", style = MaterialTheme.typography.titleMedium)
                            Text(CleanTime.describe(cleanTime.period), style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
                            Text(
                                "Since ${sobrietyDate.format(dateFormat)}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            val days = cleanTime.daysToNext
                            Text(
                                "${cleanTime.next.label} in $days ${if (days == 1L) "day" else "days"}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 8.dp),
                            )
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { showPicker = true }) { Text("Change date") }
                    TextButton(onClick = { viewModel.updateSettings(context) { it.copy(sobrietyDate = null) } }) { Text("Clear") }
                }
                if (cleanTime != null) {
                    Text(
                        "Your chips",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp).semantics { heading() },
                    )
                    // Every early chip, then each earned anniversary and the one coming up.
                    val shown = remember(sobrietyDate, cleanTime.earned.size) {
                        CleanTime.milestones(sobrietyDate).take(maxOf(EARLY_CHIPS, cleanTime.earned.size + 1)).toList()
                    }
                    FlowRow(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        shown.forEachIndexed { i, m ->
                            val earned = i < cleanTime.earned.size
                            Column(Modifier.width(88.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                ChipImage(m, earned, size = 80.dp)
                                Text(
                                    m.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (earned) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                    }
                }
            }

            Text(
                SERENITY_PRAYER,
                style = MaterialTheme.typography.bodyLarge,
                fontStyle = FontStyle.Italic,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 16.dp),
            )
        }
    }

    if (showPicker) {
        val state = rememberDatePickerState(
            // DatePicker works in UTC midnight millis.
            initialSelectedDateMillis = (sobrietyDate ?: today).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long) = !utcToDate(utcTimeMillis).isAfter(LocalDate.now())
                override fun isSelectableYear(year: Int) = year <= LocalDate.now().year
            },
        )
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { millis ->
                        val date = utcToDate(millis).toString()
                        viewModel.updateSettings(context) { it.copy(sobrietyDate = date) }
                    }
                    showPicker = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { showPicker = false }) { Text("Cancel") } },
        ) { DatePicker(state = state, title = { Text("Sobriety date", Modifier.padding(start = 24.dp, top = 16.dp)) }) }
    }
}

private const val EARLY_CHIPS = 11

private val unearnedFilter = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })

/** A chip; unearned ones are grey and faded. Anniversary chips carry their year count in the middle. */
@Composable
private fun ChipImage(milestone: CleanTime.Milestone, earned: Boolean, size: Dp) {
    val description = "${milestone.label} chip, ${if (earned) "earned" else "not yet earned"}"
    Box(Modifier.size(size).alpha(if (earned) 1f else 0.4f), contentAlignment = Alignment.Center) {
        Image(
            painter = painterResource(milestone.chip.drawable),
            contentDescription = description,
            colorFilter = if (earned) null else unearnedFilter,
            modifier = Modifier.size(size),
        )
        milestone.years?.let { years ->
            Text(
                years.toString(),
                color = if (earned) Color(0xFFF2D27A) else Color(0xFFDDDDDD),
                fontWeight = FontWeight.Bold,
                fontSize = (size.value * 0.26f).sp,
            )
        }
    }
}

private val Chip.drawable: Int
    get() = when (this) {
        Chip.DAY_ONE -> R.drawable.chip_day_one
        Chip.WEEK_1 -> R.drawable.chip_week_1
        Chip.WEEK_2 -> R.drawable.chip_week_2
        Chip.WEEK_3 -> R.drawable.chip_week_3
        Chip.MONTH_1 -> R.drawable.chip_month_1
        Chip.MONTH_2 -> R.drawable.chip_month_2
        Chip.MONTH_3 -> R.drawable.chip_month_3
        Chip.MONTH_6 -> R.drawable.chip_month_6
        Chip.MONTH_9 -> R.drawable.chip_month_9
        Chip.YEAR_1 -> R.drawable.chip_year_1
        Chip.MONTH_18 -> R.drawable.chip_month_18
        Chip.YEARS -> R.drawable.chip_years
    }

private fun utcToDate(utcMillis: Long): LocalDate = Instant.ofEpochMilli(utcMillis).atZone(ZoneOffset.UTC).toLocalDate()
