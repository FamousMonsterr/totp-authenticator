package io.github.famousmonsterr.totpauthenticator

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import io.github.famousmonsterr.totpauthenticator.core.AccountRepository
import io.github.famousmonsterr.totpauthenticator.ui.App

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            App(AccountRepository(AndroidSecretStore(applicationContext)))
        }
    }
}
