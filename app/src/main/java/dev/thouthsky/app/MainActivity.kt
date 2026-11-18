package dev.thouthsky.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import dev.thouthsky.app.ui.AppNavHost
import dev.thouthsky.app.ui.theme.ThouthskyTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val container = (application as ThouthskyApplication).container
        setContent {
            ThouthskyTheme {
                AppNavHost(container)
            }
        }
    }
}
