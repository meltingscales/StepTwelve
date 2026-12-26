package app.steptwelve.ui.inventory

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.os.PersistableBundle
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.steptwelve.ui.MainViewModel
import app.steptwelve.ui.common.SERENITY_PRAYER
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

val INVENTORY_PROMPTS = listOf(
    "Resentful?",
    "Selfish in action?",
    "Dishonest?",
    "Afraid?",
    "Owe an apology?",
    "Kind and loving towards all?",
    "Could have done better?",
    "Thinking of myself most of the time?",
)

private const val CLOSING = "Ask God for instruction."

/** The typed answers as plain text, one prompt per paragraph, for pasting into a journal. */
fun inventoryText(date: LocalDate, answers: List<String>): String = buildString {
    append("Nightly inventory, ").append(date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG)))
    INVENTORY_PROMPTS.forEachIndexed { i, prompt ->
        append("\n\n").append(prompt)
        answers.getOrNull(i)?.trim()?.takeIf { it.isNotEmpty() }?.let { append('\n').append(it) }
    }
    append('\n')
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InventoryScreen(viewModel: MainViewModel) {
    val context = LocalContext.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    // Typed answers live only on this screen. They are never written to storage.
    var typing by rememberSaveable { mutableStateOf(false) }
    var answers by rememberSaveable { mutableStateOf(List(INVENTORY_PROMPTS.size) { "" }) }

    // Matches the unlabeled tab when the discreet icon is on.
    val title = if (settings?.discreetIcon == true) "Review" else "Nightly inventory"
    Scaffold(
        topBar = { TopAppBar(title = { Text(title) }) },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).imePadding().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "This works best written by hand. Take a notebook and write a few honest lines for each question.",
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    Row(
                        Modifier.fillMaxWidth().toggleable(value = typing, role = Role.Switch, onValueChange = { typing = it }),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("Type here instead", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Answers aren't saved. Copy them somewhere before you leave.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(checked = typing, onCheckedChange = null)
                    }
                }
            }

            INVENTORY_PROMPTS.forEachIndexed { i, prompt ->
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(prompt, style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
                    if (typing) {
                        OutlinedTextField(
                            value = answers[i],
                            onValueChange = { text -> answers = answers.toMutableList().also { it[i] = text } },
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 2,
                            label = { Text("Your answer") },
                        )
                    }
                }
            }

            if (typing) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = {
                        copySensitive(context, inventoryText(LocalDate.now(), answers))
                        // Android 13 and up shows its own copy confirmation.
                        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) scope.launch { snackbar.showSnackbar("Copied") }
                    }) { Text("Copy answers") }
                    OutlinedButton(onClick = { answers = List(INVENTORY_PROMPTS.size) { "" } }) { Text("Clear") }
                }
            }

            HorizontalDivider()
            Text(
                SERENITY_PRAYER,
                style = MaterialTheme.typography.bodyLarge,
                fontStyle = FontStyle.Italic,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                CLOSING,
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
            )
        }
    }
}

/** Copies [text], flagged sensitive so Android hides it from the clipboard preview. */
private fun copySensitive(context: Context, text: String) {
    val clip = ClipData.newPlainText("Inventory", text).apply {
        description.extras = PersistableBundle().apply {
            val key = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) ClipDescription.EXTRA_IS_SENSITIVE else "android.content.extra.IS_SENSITIVE"
            putBoolean(key, true)
        }
    }
    context.getSystemService(ClipboardManager::class.java).setPrimaryClip(clip)
}
