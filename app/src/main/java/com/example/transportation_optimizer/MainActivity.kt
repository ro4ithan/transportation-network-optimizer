package com.example.transportation_optimizer

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.transportation_optimizer.ui.navigation.TransportApp
import com.example.transportation_optimizer.ui.theme.TransportOptimizationTheme
import com.example.transportation_optimizer.viewmodel.MainViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TransportOptimizationTheme {
                val viewModel: MainViewModel = viewModel()
                TransportApp(viewModel)
            }
        }
    }
}