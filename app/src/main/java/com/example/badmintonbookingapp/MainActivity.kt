package com.example.badmintonbookingapp

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.CompositionLocalProvider
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModelProvider
import com.example.badmintonbookingapp.data.BadmiData
import com.example.badmintonbookingapp.ui.navigation.BadmiAppScaffold
import com.example.badmintonbookingapp.ui.theme.BadmintonBookingAppTheme
import com.example.badmintonbookingapp.ui.viewmodel.BadmiViewModel
import com.example.badmintonbookingapp.ui.viewmodel.LocalBadmiViewModel

class MainActivity : ComponentActivity() {
    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ -> }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        BadmiData.init(applicationContext)
        requestNotificationPermissionIfNeeded()
        val viewModel = ViewModelProvider(this)[BadmiViewModel::class.java]
        enableEdgeToEdge()
        setContent {
            CompositionLocalProvider(LocalBadmiViewModel provides viewModel) {
                BadmintonBookingAppTheme(
                    darkTheme = viewModel.appSettings.darkModeEnabled
                ) {
                    BadmiAppScaffold(viewModel = viewModel)
                }
            }
        }
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }
}
