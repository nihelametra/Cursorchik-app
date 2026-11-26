package com.nihelametra.cursorchik

import android.annotation.SuppressLint
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.lifecycleScope
import com.nihelametra.cursorchik.settings.SettingsRepository
import com.nihelametra.cursorchik.ui.home.HomeScreen
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@SuppressLint("AutoboxingStateValueProperty")
class MainActivity : ComponentActivity() {

    private var isDataLoaded by mutableStateOf(false)
    private var isSplashMinimumElapsed by mutableStateOf(false)


    override fun onCreate(savedInstanceState: Bundle?) {

        val splashScreen = installSplashScreen()
        splashScreen.setKeepOnScreenCondition {
            !(isDataLoaded && isSplashMinimumElapsed)
        }

        lifecycleScope.launch {
            delay(600.milliseconds)
            isSplashMinimumElapsed = true
        }

        super.onCreate(savedInstanceState)
        lifecycleScope.launch(Dispatchers.IO) {
            SettingsRepository.load(this@MainActivity)
            withContext(Dispatchers.Main) {
                isDataLoaded = true
            }
            SettingsRepository.removeUnknownKeys(this@MainActivity)
        }
        enableEdgeToEdge()
        setContent {
            HomeScreen()
        }
    }
}
