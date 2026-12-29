package com.famispace.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.navigation.compose.rememberNavController
import com.famispace.app.ui.components.StarryNightBackground
import com.famispace.app.ui.components.SunnySkyBackground
import com.famispace.app.ui.navigation.FamiSpaceNavGraph
import com.famispace.app.ui.screens.splash.SplashScreen
import com.famispace.app.ui.theme.FamiSpaceTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val app = application as FamiSpaceApp
        val repository = app.repository
        handleIncomingIntent(intent, repository)

        setContent {
            val themeMode by repository.getPreferences().themeModeFlow.collectAsState()
            val darkTheme = when (themeMode) {
                "DARK" -> true
                "LIGHT" -> false
                else -> isSystemInDarkTheme()
            }
            var showSplash by rememberSaveable { mutableStateOf(true) }
            FamiSpaceTheme(darkTheme = darkTheme) {
                Box(modifier = Modifier.fillMaxSize()) {
                    if (darkTheme) {
                        StarryNightBackground(modifier = Modifier.fillMaxSize())
                    } else {
                        SunnySkyBackground(modifier = Modifier.fillMaxSize())
                    }
                    val navController = rememberNavController()
                    FamiSpaceNavGraph(
                        navController = navController,
                        repository = repository
                    )
                    AnimatedVisibility(
                        visible = showSplash,
                        exit = fadeOut()
                    ) {
                        SplashScreen(
                            darkTheme = darkTheme,
                            onFinished = { showSplash = false }
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val app = application as FamiSpaceApp
        handleIncomingIntent(intent, app.repository)
    }

    private fun handleIncomingIntent(intent: Intent?, repository: com.famispace.app.data.repository.FamiSpaceRepository) {
        if (intent == null) return
        if (intent.action == Intent.ACTION_SEND && intent.type?.startsWith("text/") == true) {
            val shared = intent.getStringExtra(Intent.EXTRA_TEXT)
                ?: intent.getStringExtra(Intent.EXTRA_SUBJECT)
            if (!shared.isNullOrBlank()) {
                repository.emitSharedText(shared)
            }
            intent.removeExtra(Intent.EXTRA_TEXT)
            intent.action = Intent.ACTION_MAIN
            return
        }
        val data = intent.data ?: return
        if (data.scheme == "famispace" && data.host == "auth-callback") {
            repository.emitOAuthCallback(data)
            intent.data = null
        }
    }
}
