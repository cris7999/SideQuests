package com.sidequests.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.core.content.ContextCompat
import com.sidequests.app.ui.SideQuestsRoot
import com.sidequests.app.ui.components.LiquidGlassBackground
import com.sidequests.app.ui.theme.SideQuestsTheme
import com.sidequests.app.ui.viewmodel.SideQuestsViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: SideQuestsViewModel by viewModels { SideQuestsViewModel.Factory }

    private val notificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { /* the timer works either way */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        askForNotificationsIfNeeded()
        setContent {
            val selectedTheme by viewModel.selectedTheme.collectAsState()
            SideQuestsTheme(appTheme = selectedTheme) {
                LiquidGlassBackground(isDark = selectedTheme.isDark) {
                    SideQuestsRoot(viewModel = viewModel)
                }
            }
        }
    }

    /** The timer shows an ongoing notification; Android 13+ needs permission for it. */
    private fun askForNotificationsIfNeeded() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        val granted = ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        if (!granted) notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
}
