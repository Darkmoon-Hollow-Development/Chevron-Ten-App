package xyz.chevronten.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import kotlinx.coroutines.launch
import xyz.chevronten.app.json.JSONObject
import xyz.chevronten.app.data.Api
import xyz.chevronten.app.data.ApiException
import xyz.chevronten.app.ui.Mute
import xyz.chevronten.app.ui.Toasts
import xyz.chevronten.app.ui.go

@Composable
fun SignInPrompt(nav: NavController, text: String) {
    Column(Modifier.fillMaxSize().padding(32.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text, style = MaterialTheme.typography.bodyLarge, color = Mute)
        Spacer(Modifier.height(18.dp))
        Button(onClick = { nav.go("login") }) { Text("Sign in") }
        TextButton(onClick = { nav.go("register") }) { Text("Create an account") }
    }
}

/** What's being reported: kind is post, thread, player, screenshot or gate. */
data class ReportTarget(val kind: String, val id: Int, val label: String)

private val REASONS = listOf("Spam", "Harassment", "Cheating or griefing", "Inappropriate content", "Other")

@Composable
fun ReportDialog(target: ReportTarget, onDone: () -> Unit) {
    var reason by remember { mutableStateOf(REASONS[0]) }
    var details by remember { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    AlertDialog(
        onDismissRequest = onDone,
        title = { Text("Report") },
        text = {
            Column {
                Text(target.label, color = Mute)
                Spacer(Modifier.height(8.dp))
                for (r in REASONS) {
                    Row(Modifier.fillMaxWidth().selectable(selected = reason == r, onClick = { reason = r }, role = Role.RadioButton).padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = reason == r, onClick = null); Text(r, Modifier.padding(start = 8.dp))
                    }
                }
                OutlinedTextField(details, { details = it.take(1000) }, label = { Text("Details (optional)") }, modifier = Modifier.fillMaxWidth(), minLines = 2)
                Text("Only staff see reports. The other player isn't told.", color = Mute, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 6.dp))
            }
        },
        confirmButton = {
            Button(enabled = !sending, onClick = {
                sending = true
                scope.launch {
                    try {
                        Api.post("/reports", JSONObject().put("kind", target.kind).put("targetId", target.id).put("reason", reason).put("details", details.trim()))
                        Toasts.show("Thanks. Staff will take a look."); onDone()
                    } catch (e: ApiException) { Toasts.show(e.message ?: "Couldn't send the report."); sending = false }
                }
            }) { Text("Send report") }
        },
        dismissButton = { TextButton(onClick = onDone) { Text("Cancel") } },
    )
}

@Composable
fun RowLink(title: String, subtitle: String? = null, onClick: () -> Unit) {
    Column(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 20.dp, vertical = 14.dp)) {
        Text(title, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyLarge)
        if (!subtitle.isNullOrBlank()) Text(subtitle, color = Mute, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
fun SmallOutlined(text: String, onClick: () -> Unit) = OutlinedButton(onClick = onClick) { Text(text) }
