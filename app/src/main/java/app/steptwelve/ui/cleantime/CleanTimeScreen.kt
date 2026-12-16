package app.steptwelve.ui.cleantime

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.steptwelve.domain.CleanTime
import app.steptwelve.ui.MainViewModel
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

private const val SERENITY_PRAYER =
    "God, grant me the serenity\nto accept the things I cannot change,\ncourage to change the things I can,\nand wisdom to know the difference."

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CleanTimeScreen(viewModel: MainViewModel) {
    val context = LocalContext.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val sobrietyDate = settings?.sobrietyLocalDate
    val today = LocalDate.now()
    val cleanTime = sobrietyDate?.let { CleanTime.of(it, today) }
    var showPicker by remember { mutableStateOf(false) }
    val dateFormat = remember { DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG) }

    Scaffold(topBar = { TopAppBar(title = { Text("Clean time") }) }) { padding ->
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
                            val next = cleanTime.nextMilestone
                            Text(
                                "${next.label} in ${next.daysAway} ${if (next.daysAway == 1L) "day" else "days"}",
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

private fun utcToDate(utcMillis: Long): LocalDate = Instant.ofEpochMilli(utcMillis).atZone(ZoneOffset.UTC).toLocalDate()
