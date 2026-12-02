package com.example.badmintonbookingapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.lifecycle.ViewModelProvider
import com.example.badmintonbookingapp.data.BadmiData
import com.example.badmintonbookingapp.ui.navigation.BadmiAppScaffold
import com.example.badmintonbookingapp.ui.theme.BadmintonBookingAppTheme
import com.example.badmintonbookingapp.ui.viewmodel.BadmiViewModel
import com.example.badmintonbookingapp.ui.viewmodel.LocalBadmiViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        BadmiData.init(applicationContext)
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
}
