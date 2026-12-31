package com.example

import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.os.StrictMode
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.repository.SettingsRepository
import com.example.data.update.UpdateCheckResult
import com.example.data.update.UpdateChecker
import com.example.domain.model.AppSettings
import com.example.domain.model.ThemeMode
import com.example.ui.navigation.TraceNavHost
import com.example.ui.theme.TraceTheme
import kotlinx.coroutines.flow.first
import java.util.concurrent.atomic.AtomicBoolean

class MainActivity : ComponentActivity() {
    private val isFirstFrameReady = AtomicBoolean(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        splashScreen.setKeepOnScreenCondition { !isFirstFrameReady.get() }
        super.onCreate(savedInstanceState)

        if (BuildConfig.DEBUG) {
            StrictMode.setThreadPolicy(
                StrictMode.ThreadPolicy.Builder()
                    .detectDiskReads()
                    .detectDiskWrites()
                    .detectNetwork()
                    .penaltyLog()
                    .build()
            )
            StrictMode.setVmPolicy(
                StrictMode.VmPolicy.Builder()
                    .detectLeakedSqlLiteObjects()
                    .detectLeakedClosableObjects()
                    .penaltyLog()
                    .build()
            )
        }

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(
                lightScrim = Color.TRANSPARENT,
                darkScrim = Color.TRANSPARENT
            ),
            navigationBarStyle = SystemBarStyle.auto(
                lightScrim = Color.TRANSPARENT,
                darkScrim = Color.TRANSPARENT
            )
        )
        val settingsRepository = SettingsRepository.getInstance(applicationContext)

        setContent {
            val appSettings by settingsRepository.settingsFlow.collectAsStateWithLifecycle(
                initialValue = AppSettings()
            )
            SideEffect {
                isFirstFrameReady.set(true)
            }

            val isDark = when (appSettings.themeMode) {
                ThemeMode.DARK -> true
                ThemeMode.LIGHT -> false
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
            }

            // Keep system bar icon contrast accurate whenever in-app Light/Dark overrides system theme.
            DisposableEffect(isDark) {
                val barStyle = if (isDark) {
                    SystemBarStyle.dark(Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                }
                enableEdgeToEdge(
                    statusBarStyle = barStyle,
                    navigationBarStyle = barStyle
                )
                onDispose {}
            }

            val snackbarHostState = remember { SnackbarHostState() }
            val context = LocalContext.current
            val updateAvailableText = stringResource(R.string.update_available_snackbar)
            val updateActionText = stringResource(R.string.update_action)

            // Silent once-per-24h automatic update check on app open.
            LaunchedEffect(Unit) {
                if (BuildConfig.GITHUB_REPO.isBlank()) return@LaunchedEffect
                val latestSettings = settingsRepository.settingsFlow.first()
                if (!latestSettings.autoCheckUpdates) return@LaunchedEffect
                val now = System.currentTimeMillis()
                if (now - latestSettings.lastUpdateCheckEpochMs < UpdateChecker.AUTO_CHECK_INTERVAL_MS) {
                    return@LaunchedEffect
                }
                settingsRepository.setLastUpdateCheckEpochMs(now)
                val result = UpdateChecker.checkForUpdate(
                    githubRepo = BuildConfig.GITHUB_REPO,
                    currentVersionName = BuildConfig.VERSION_NAME
                )
                if (result is UpdateCheckResult.UpdateAvailable) {
                    val action = snackbarHostState.showSnackbar(
                        message = updateAvailableText,
                        actionLabel = updateActionText,
                        duration = SnackbarDuration.Long
                    )
                    if (action == SnackbarResult.ActionPerformed) {
                        runCatching {
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(result.downloadUrl)).apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            context.startActivity(intent)
                        }
                    }
                }
            }

            TraceTheme(
                darkTheme = isDark,
                dynamicColor = appSettings.dynamicColor,
                contrastMode = appSettings.contrastMode
            ) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        TraceNavHost()
                        SnackbarHost(
                            hostState = snackbarHostState,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .navigationBarsPadding()
                                .padding(horizontal = 16.dp, vertical = 16.dp)
                        )
                    }
                }
            }
        }
    }
}
