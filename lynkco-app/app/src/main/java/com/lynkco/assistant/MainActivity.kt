package com.lynkco.assistant

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import com.lynkco.assistant.ui.AppUpdateSheet
import com.lynkco.assistant.ui.DashboardScreen
import com.lynkco.assistant.ui.LoginScreen
import com.lynkco.assistant.ui.MainViewModel
import com.lynkco.assistant.ui.SettingsScreen
import com.lynkco.assistant.ui.SettingsSubpage
import com.lynkco.assistant.data.ThemeMode
import com.lynkco.assistant.ui.theme.LynkCoGalleryTheme

class MainActivity : ComponentActivity() {
    private val vm: MainViewModel by viewModels()

    private val requestNotifPerm = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { _ -> }

    override fun onResume() {
        super.onResume()
        vm.onHostActivityResumed()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT >= 33) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                requestNotifPerm.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        setContent {
            val state by vm.ui.collectAsState()
            val updateState by vm.update.collectAsState()
            val systemDark = isSystemInDarkTheme()
            val darkTheme = when (ThemeMode.fromCode(state.session.themeMode)) {
                ThemeMode.SYSTEM -> systemDark
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            SideEffect {
                enableEdgeToEdge(
                    statusBarStyle = if (darkTheme) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    },
                    navigationBarStyle = if (darkTheme) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    },
                )
            }
            LynkCoGalleryTheme(darkTheme = darkTheme) {
                var showSettings by rememberSaveable { mutableStateOf(false) }
                var settingsInitialSub by rememberSaveable { mutableStateOf<SettingsSubpage?>(null) }

                LaunchedEffect(state.isLoggedIn) {
                    if (!state.isLoggedIn) {
                        showSettings = false
                        settingsInitialSub = null
                    }
                }

                if (!state.isLoggedIn) {
                    LoginScreen(
                        state = state,
                        onModeChange = vm::updateLoginMode,
                        onMobileChange = vm::updateMobile,
                        onPasswordChange = vm::updatePassword,
                        onSmsCodeChange = vm::updateSmsCode,
                        onRequestGeetestSms = vm::startGeetestForSms,
                        onRequestGeetestPwdLogin = vm::startGeetestForPasswordLogin,
                        onLoginSms = vm::loginWithSms,
                        onImportTokens = vm::importManualTokens,
                        onImportSessionJson = vm::importSessionJson,
                        onGeetestSuccess = vm::onGeetestSuccess,
                        onGeetestError = vm::onGeetestError,
                        onDismissGeetest = vm::dismissGeetest,
                        onDismissError = vm::clearError,
                        onClearStatusBanner = vm::clearStatusBanner,
                    )
                } else if (showSettings) {
                    SettingsScreen(
                        state = state,
                        updateState = updateState,
                        initialSubpage = settingsInitialSub,
                        onClearStatusBanner = vm::clearStatusBanner,
                        onBack = {
                            showSettings = false
                            settingsInitialSub = null
                        },
                        onSaveCloudConfig = vm::saveCloudConfig,
                        onSaveTimerStrategy = vm::saveTimerStrategy,
                        onSavePushConfig = vm::savePushConfig,
                        onSaveUpdateSettings = vm::saveUpdateSettings,
                        onThemeModeChange = vm::saveThemeMode,
                        onCheckAppUpdate = { vm.checkAppUpdate(manual = true) },
                        onOpenUpdateSheet = vm::openUpdateSheet,
                        onOpenReleaseBrowser = vm::openReleasePageInBrowser,
                        onRunWorkerNow = vm::testBackgroundWorkerNow,
                        onDeployGitHubTemplate = vm::deployGitHubTemplate,
                        onSyncToGitHub = vm::syncSessionToGitHub,
                        onTriggerGitHubAction = vm::triggerGitHubWorkflow,
                        onCheckLatestGitHubRun = vm::checkLatestGitHubRun,
                        onOpenCloudRun = vm::openCloudRunInBrowser,
                        onSendTestNotification = vm::sendTestNotification,
                        onLogout = {
                            showSettings = false
                            settingsInitialSub = null
                            vm.logout()
                        },
                    )
                } else {
                    DashboardScreen(
                        state = state,
                        onRefresh = vm::refreshDashboardData,
                        onSignNow = vm::triggerSignNow,
                        onSupplementSign = vm::supplementSign,
                        onShareTask = { vm.triggerAutoShare(null) },
                        onCommentTask = { text, artId -> vm.triggerAutoComment(text, artId) },
                        onPartnerClockIn = { hbId, text -> vm.triggerPartnerClockIn(hbId, text) },
                        onScanCoupons = vm::scanCenterCoupons,
                        onPullCoupons = vm::pullAllFreeCoupons,
                        onGeetestSuccess = vm::onGeetestSuccess,
                        onGeetestError = vm::onGeetestError,
                        onDismissGeetest = vm::dismissGeetest,
                        onDismissError = vm::clearError,
                        onClearStatusBanner = vm::clearStatusBanner,
                        onOpenSettings = { sub ->
                            settingsInitialSub = sub
                            showSettings = true
                        },
                    )
                }

                val availableUpdate = updateState.availableUpdate
                if (updateState.showUpdateSheet && availableUpdate != null) {
                    AppUpdateSheet(
                        release = availableUpdate,
                        isDownloading = updateState.isDownloadingUpdate,
                        downloadedBytes = updateState.updateDownloadedBytes,
                        totalBytes = updateState.updateTotalBytes,
                        downloadedApkPath = updateState.downloadedApkPath,
                        awaitingInstallPermission = updateState.awaitingInstallPermission,
                        statusBanner = updateState.updateStatusBanner,
                        errorMessage = updateState.updateErrorMessage,
                        onDownloadAndInstall = vm::startDownloadAndInstallUpdate,
                        onCancelDownload = vm::cancelUpdateDownload,
                        onOpenInBrowser = vm::openReleasePageInBrowser,
                        onIgnoreVersion = vm::ignoreCurrentUpdate,
                        onDismiss = vm::dismissUpdateSheet,
                    )
                }
            }
        }
    }
}
