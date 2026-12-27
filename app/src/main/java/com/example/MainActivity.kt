package com.example

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ViewModelProvider
import com.example.ui.BoseTechApp
import com.example.ui.RouterConsoleViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val prefs = getSharedPreferences("bosetech_gateways", Context.MODE_PRIVATE)
        val viewModel = ViewModelProvider(
            this,
            RouterConsoleViewModel.Factory(prefs)
        )[RouterConsoleViewModel::class.java]

        setContent {
            BoseTechApp(viewModel = viewModel)
        }
    }
}
