package io.github.famousmonsterr.totpauthenticator

import androidx.compose.runtime.remember
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import io.github.famousmonsterr.totpauthenticator.core.AccountRepository
import io.github.famousmonsterr.totpauthenticator.ui.App

fun main() = application {
    val repository = remember { AccountRepository(createSecretStore()) }

    Window(
        onCloseRequest = ::exitApplication,
        title = "TOTP Authenticator",
        icon = painterResource("icon/app.png"),
        state = rememberWindowState(size = DpSize(420.dp, 560.dp)),
    ) {
        App(repository)
    }
}
