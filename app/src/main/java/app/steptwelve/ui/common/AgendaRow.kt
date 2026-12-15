package app.steptwelve.ui.common

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import app.steptwelve.domain.AgendaItem
import app.steptwelve.domain.ScheduleStatus

/**
 * One upcoming or missed scheduled call. Upcoming calls get a Call button; missed ones offer
 * Reschedule or Dismiss, worded plainly with no guilt.
 */
@Composable
fun AgendaRow(
    item: AgendaItem,
    showName: Boolean,
    onClick: () -> Unit,
    onCall: () -> Unit,
    onReschedule: () -> Unit,
    onDismiss: () -> Unit,
    transparent: Boolean = false,
) {
    val missed = item.status == ScheduleStatus.MISSED
    val name = item.contact.contact.displayName
    val note = item.call.note.takeIf { it.isNotBlank() }
    ListItem(
        modifier = Modifier.clickable(onClick = onClick),
        colors = if (transparent) ListItemDefaults.colors(containerColor = Color.Transparent) else ListItemDefaults.colors(),
        leadingContent = {
            Icon(
                if (missed) Icons.Filled.EventBusy else Icons.Filled.Schedule,
                contentDescription = if (missed) "Missed scheduled call" else "Scheduled call",
                tint = if (missed) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary,
            )
        },
        overlineContent = {
            Text((if (missed) "Missed · " else "") + Format.dateTime(item.call.scheduledAt))
        },
        headlineContent = { Text(if (showName) name else note ?: "Scheduled call") },
        supportingContent = if (showName && note != null) ({ Text(note) }) else null,
        trailingContent = {
            if (missed) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = onReschedule) { Text("Reschedule") }
                    IconButton(onClick = onDismiss) { Icon(Icons.Filled.Close, contentDescription = "Dismiss") }
                }
            } else if (item.contact.contact.primaryNumber != null) {
                IconButton(onClick = onCall) { Icon(Icons.Filled.Call, contentDescription = "Call $name") }
            }
        },
    )
}
