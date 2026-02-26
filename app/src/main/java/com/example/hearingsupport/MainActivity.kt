package com.example.hearingsupport

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.example.hearingsupport.navigation.AppRoot
import com.example.hearingsupport.ui.theme.HearingSupportTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            HearingSupportTheme {
                AppRoot()
            }
        }
    }
}