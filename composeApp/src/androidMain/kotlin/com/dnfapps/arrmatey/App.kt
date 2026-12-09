package com.dnfapps.arrmatey

import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.adaptive.WindowAdaptiveInfo
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dnfapps.arrmatey.datastore.PreferencesStore
import com.dnfapps.arrmatey.permissions.rememberLocalNetworkPermissionHandler
import com.dnfapps.arrmatey.shared.*
import com.dnfapps.arrmatey.shared.MR
import com.dnfapps.arrmatey.ui.helpers.toFoldablePosture
import com.dnfapps.arrmatey.ui.screens.HomeScreen
import com.dnfapps.arrmatey.ui.screens.onboarding.OnboardingScreen
import com.dnfapps.arrmatey.ui.theme.ArrMateyTheme
import com.dnfapps.arrmatey.utils.mokoString
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun App(
    adaptiveInfo: WindowAdaptiveInfo = currentWindowAdaptiveInfo(supportLargeAndXLargeWidth = true),
    preferences: PreferencesStore = koinInject(),
) {
    val isFirstLaunch by preferences.isFirstLaunch.collectAsStateWithLifecycle(null)
    val showReleaseNotesSheet by preferences.shouldShowReleaseNotes.collectAsStateWithLifecycle(false)
    val coroutineScope = rememberCoroutineScope()

    val localNetworkPermissionHandler = rememberLocalNetworkPermissionHandler()
    var showLocalNetworkNotice by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        val seen = preferences.localNetworkNoticeSeen.first()
        if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.CINNAMON_BUN &&
            !localNetworkPermissionHandler.isGranted() &&
            !seen
        ) {
            showLocalNetworkNotice = true
        }
    }

    ArrMateyTheme {
        AnimatedContent(
            targetState = isFirstLaunch,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "AppEntryTransition",
        ) { firstLaunch ->
            if (firstLaunch == true) {
                OnboardingScreen(
                    onComplete = {
                        coroutineScope.launch {
                            preferences.markFirstLaunchComplete()
                        }
                    },
                )
            } else if (firstLaunch == false) {
                HomeScreen(
                    windowSizeClass = adaptiveInfo.windowSizeClass,
                    posture = adaptiveInfo.windowPosture.toFoldablePosture(),
                )
            }
        }

        if (isFirstLaunch == false) {
            if (showReleaseNotesSheet) {
                ReleaseNotesSheet {
                    preferences.markReleaseNotesAsSeen()
                }
            }

            if (showLocalNetworkNotice) {
                AlertDialog(
                    onDismissRequest = {
                        showLocalNetworkNotice = false
                        preferences.markLocalNetworkNoticeAsSeen()
                    },
                    title = { Text(mokoString(MR.strings.local_network_rationale_title)) },
                    text = { Text(mokoString(MR.strings.local_network_rationale_description)) },
                    confirmButton = {
                        TextButton(onClick = {
                            showLocalNetworkNotice = false
                            preferences.markLocalNetworkNoticeAsSeen()
                            localNetworkPermissionHandler.requestPermission()
                        }) {
                            Text(mokoString(MR.strings.ok))
                        }
                    },
                )
            }
        }
    }
}
