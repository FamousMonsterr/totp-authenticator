@file:OptIn(ExperimentalMaterial3Api::class)

package io.github.famousmonsterr.totpauthenticator.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.famousmonsterr.totpauthenticator.core.Account
import io.github.famousmonsterr.totpauthenticator.core.AccountRepository
import io.github.famousmonsterr.totpauthenticator.core.Base32
import io.github.famousmonsterr.totpauthenticator.core.Totp
import io.github.famousmonsterr.totpauthenticator.core.currentTimeSeconds
import io.github.famousmonsterr.totpauthenticator.core.newAccountId
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private fun Account.codeAt(nowSeconds: Long): String =
    Base32.decode(secret).let { Totp.code(it, nowSeconds) }

@Composable
fun App(repository: AccountRepository) {
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) darkColorScheme() else lightColorScheme()) {
        var accounts by remember { mutableStateOf(repository.load()) }
        var now by remember { mutableLongStateOf(currentTimeSeconds()) }
        var showAdd by remember { mutableStateOf(accounts.isEmpty()) }
        var pendingDelete by remember { mutableStateOf<Account?>(null) }
        val notice = remember { arrayOfNulls<Job>(1) }
        val snackbar = remember { SnackbarHostState() }
        val clipboard = LocalClipboardManager.current
        val scope = rememberCoroutineScope()

        LaunchedEffect(Unit) {
            while (true) {
                now = currentTimeSeconds()
                delay(250)
            }
        }

        fun persist(next: List<Account>) {
            accounts = next
            repository.save(next)
        }

        fun copy(account: Account) {
            clipboard.setText(AnnotatedString(account.codeAt(now)))
            notice[0]?.cancel()
            notice[0] = scope.launch { snackbar.showSnackbar("Code for ${account.name} copied") }
        }

        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("TOTP Authenticator") },
                    actions = {
                        IconButton(onClick = { showAdd = true }) {
                            Icon(Icons.Outlined.Add, contentDescription = "Add account")
                        }
                    },
                )
            },
            snackbarHost = { SnackbarHost(snackbar) },
        ) { padding ->
            if (accounts.isEmpty()) {
                EmptyState(Modifier.padding(padding), onAdd = { showAdd = true })
            } else {
                LazyColumn(Modifier.padding(padding), contentPadding = PaddingValues(vertical = 8.dp)) {
                    items(accounts, key = { it.id }) { account ->
                        AccountRow(
                            account = account,
                            now = now,
                            onCopy = { copy(account) },
                            onDelete = { pendingDelete = account },
                        )
                        HorizontalDivider()
                    }
                }
            }
        }

        if (showAdd) {
            AddAccountDialog(
                onDismiss = { showAdd = false },
                onSave = { name, secret ->
                    persist(accounts + Account(newAccountId(), name, secret))
                    showAdd = false
                },
            )
        }

        pendingDelete?.let { account ->
            AlertDialog(
                onDismissRequest = { pendingDelete = null },
                title = { Text("Remove \"${account.name}\"?") },
                text = {
                    Text("The key is deleted from this device. Keep recovery codes or another copy of the key, or you will lose access to that account.")
                },
                confirmButton = {
                    TextButton(onClick = {
                        persist(accounts.filterNot { it.id == account.id })
                        pendingDelete = null
                    }) { Text("Remove") }
                },
                dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text("Cancel") } },
            )
        }
    }
}

@Composable
private fun AccountRow(account: Account, now: Long, onCopy: () -> Unit, onDelete: () -> Unit) {
    ListItem(
        modifier = Modifier.clickable(onClick = onCopy),
        headlineContent = { Text(account.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        supportingContent = {
            Text(
                text = account.codeAt(now),
                fontSize = 32.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 2.sp,
                fontFamily = FontFamily.Monospace,
            )
        },
        leadingContent = {
            CircularProgressIndicator(
                progress = { Totp.remainingSeconds(now).toFloat() / Totp.periodSeconds },
                modifier = Modifier.size(28.dp),
                strokeWidth = 3.dp,
            )
        },
        trailingContent = {
            Row {
                IconButton(onClick = onCopy) {
                    Icon(Icons.Outlined.ContentCopy, contentDescription = "Copy code")
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Outlined.Delete, contentDescription = "Remove account")
                }
            }
        },
    )
}

@Composable
private fun EmptyState(modifier: Modifier = Modifier, onAdd: () -> Unit) {
    Column(
        modifier = modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = Icons.Outlined.Key,
            contentDescription = null,
            modifier = Modifier.size(56.dp),
            tint = MaterialTheme.colorScheme.primary,
        )
        Spacer(Modifier.height(16.dp))
        Text("No accounts yet", style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(8.dp))
        Text(
            "Add the setup key a service shows next to its QR code. Keys never leave this device.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(24.dp))
        Button(onClick = onAdd) { Text("Add account") }
    }
}
