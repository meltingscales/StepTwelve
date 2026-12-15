package app.steptwelve.ui.common

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Message
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import app.steptwelve.data.ScheduledCall
import app.steptwelve.domain.OutreachContact
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit

/** What the schedule sheet is editing: a new scheduled call (maybe at a suggested time) or an existing one. */
data class ScheduleTarget(
    val contact: OutreachContact,
    val existing: ScheduledCall? = null,
    val suggestedAt: Long? = null,
)

private val dayChoices = listOf(1L to "Tomorrow", 3L to "In 3 days", 7L to "Next week")

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ScheduleSheet(
    target: ScheduleTarget,
    calendarTitle: String,
    onDismiss: () -> Unit,
    onSave: (call: ScheduledCall, addToCalendar: Boolean) -> Unit,
    onDelete: (ScheduledCall) -> Unit,
    onText: (at: Long) -> Unit,
) {
    val context = LocalContext.current
    val zone = ZoneId.systemDefault()
    val existing = target.existing
    var at by remember {
        mutableLongStateOf(initialTime(existing?.scheduledAt ?: target.suggestedAt, ZonedDateTime.now(zone)))
    }
    var note by remember { mutableStateOf(existing?.note.orEmpty()) }
    var addToCalendar by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    val inFuture = at > System.currentTimeMillis()

    // Ask up front, while the sheet is open, so the reminder can show.
    val notificationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .imePadding()
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(if (existing != null) "Scheduled call" else "Schedule a call", style = MaterialTheme.typography.titleLarge)
            Text(
                target.contact.contact.displayName,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val today = LocalDate.now(zone)
                val date = Instant.ofEpochMilli(at).atZone(zone).toLocalDate()
                dayChoices.forEach { (days, label) ->
                    val day = today.plusDays(days)
                    FilterChip(
                        selected = date == day,
                        onClick = { at = withDate(at, day, zone) },
                        label = { Text(label) },
                    )
                }
            }
            DateTimeButtons(timestamp = at, onChange = { at = it })
            if (!inFuture) {
                Text("Pick a time in the future.", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("What about? (optional)") },
            )

            OutlinedButton(
                onClick = { onText(at) },
                enabled = target.contact.contact.primaryNumber != null,
            ) {
                Icon(Icons.AutoMirrored.Filled.Message, contentDescription = null)
                Text("  Text them to check this time works")
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .toggleable(value = addToCalendar, role = Role.Checkbox, onValueChange = { addToCalendar = it }),
                verticalAlignment = Alignment.Top,
            ) {
                Checkbox(checked = addToCalendar, onCheckedChange = null, modifier = Modifier.padding(top = 2.dp, end = 12.dp))
                Column {
                    Text("Also add to my calendar app")
                    Text(
                        "Calendars often sync to the cloud. The event will be called \"$calendarTitle\", " +
                            "without tags or notes, and you can change it before saving.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
            ) {
                if (existing != null) {
                    TextButton(onClick = { confirmDelete = true }) { Text("Delete") }
                    Spacer(Modifier.weight(1f))
                }
                TextButton(onClick = onDismiss) { Text("Cancel") }
                Button(enabled = inFuture, onClick = {
                    val contact = target.contact.contact
                    val base = existing ?: ScheduledCall(
                        contactLookupKey = contact.lookupKey,
                        contactName = contact.displayName,
                        normalizedNumber = contact.numberKeys.firstOrNull().orEmpty(),
                        scheduledAt = at,
                    )
                    onSave(base.copy(scheduledAt = at, note = note.trim()), addToCalendar)
                }) { Text("Save") }
            }
            Spacer(Modifier.height(8.dp))
        }
    }

    if (confirmDelete && existing != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete this scheduled call?") },
            text = { Text("An event you added to your calendar app stays there.") },
            confirmButton = { TextButton(onClick = { onDelete(existing) }) { Text("Delete") } },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } },
        )
    }
}

/**
 * Where the sheet starts: [preferred] if it's still ahead, the same time of day on the next
 * day that is (for rescheduling a missed call), or tomorrow at the next whole hour.
 */
internal fun initialTime(preferred: Long?, now: ZonedDateTime): Long {
    if (preferred != null) {
        var time = Instant.ofEpochMilli(preferred).atZone(now.zone)
        if (time.isAfter(now)) return preferred
        time = now.toLocalDate().atTime(time.toLocalTime()).atZone(now.zone)
        while (!time.isAfter(now)) time = time.plusDays(1)
        return time.toInstant().toEpochMilli()
    }
    return now.truncatedTo(ChronoUnit.HOURS).plusHours(1).plusDays(1).toInstant().toEpochMilli()
}

private fun withDate(millis: Long, date: LocalDate, zone: ZoneId): Long =
    date.atTime(Instant.ofEpochMilli(millis).atZone(zone).toLocalTime()).atZone(zone).toInstant().toEpochMilli()

/** A date button and a time button that edit [timestamp] in the local time zone. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateTimeButtons(timestamp: Long, onChange: (Long) -> Unit) {
    val zone = ZoneId.systemDefault()
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        OutlinedButton(onClick = { showDatePicker = true }) { Text(Format.dayOf(timestamp)) }
        OutlinedButton(onClick = { showTimePicker = true }) { Text(Format.time(timestamp)) }
    }

    if (showDatePicker) {
        val initial = Instant.ofEpochMilli(timestamp).atZone(zone).toLocalDate()
        val state = rememberDatePickerState(
            initialSelectedDateMillis = initial.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { utcMillis ->
                        onChange(withDate(timestamp, Instant.ofEpochMilli(utcMillis).atZone(ZoneOffset.UTC).toLocalDate(), zone))
                    }
                    showDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("Cancel") } },
        ) { DatePicker(state = state) }
    }

    if (showTimePicker) {
        val current = Instant.ofEpochMilli(timestamp).atZone(zone)
        val state = rememberTimePickerState(initialHour = current.hour, initialMinute = current.minute)
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    onChange(
                        current.toLocalDate().atTime(LocalTime.of(state.hour, state.minute)).atZone(zone).toInstant().toEpochMilli()
                    )
                    showTimePicker = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { showTimePicker = false }) { Text("Cancel") } },
            text = { TimePicker(state = state) },
        )
    }
}
