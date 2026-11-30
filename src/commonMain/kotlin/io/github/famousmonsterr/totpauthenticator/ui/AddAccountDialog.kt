package io.github.famousmonsterr.totpauthenticator.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.unit.dp
import io.github.famousmonsterr.totpauthenticator.core.Base32

@Composable
fun AddAccountDialog(onDismiss: () -> Unit, onSave: (name: String, secret: String) -> Unit) {
    var name by remember { mutableStateOf("") }
    var secret by remember { mutableStateOf("") }
    val key = Base32.normalize(secret)
    val valid = key.isNotEmpty()
    val short = valid && key.length < 16
    val clipboard = LocalClipboardManager.current

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Outlined.Key, contentDescription = null) },
        title = { Text("Add account") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Name, for example GitHub") },
                    singleLine = true,
                )
                OutlinedTextField(
                    value = secret,
                    onValueChange = { secret = it },
                    label = { Text("Setup key") },
                    supportingText = {
                        Text(
                            when {
                                secret.isEmpty() -> "The key the service shows next to its QR code"
                                short -> "Only ${key.length} characters; usual keys have 16 or more, check it for typos"
                                else -> "Valid key, ${key.length} characters"
                            },
                        )
                    },
                    isError = secret.isNotEmpty() && !valid,
                    singleLine = true,
                    trailingIcon = {
                        IconButton(onClick = { secret = clipboard.getText()?.text.orEmpty() }) {
                            Icon(Icons.Outlined.ContentPaste, contentDescription = "Paste from clipboard")
                        }
                    },
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(name.trim().ifEmpty { "Account" }, key) }, enabled = valid) {
                Text("Save")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
