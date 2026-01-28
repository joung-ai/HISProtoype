package com.neurohis

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.neurohis.ui.NeuroHISApp
import com.neurohis.ui.theme.NeuroHISTheme
import dagger.hilt.android.AndroidEntryPoint

import androidx.fragment.app.FragmentActivity

/**
 * Main Activity - Single Activity Architecture
 * 
 * The entire app runs within this activity using Jetpack Compose Navigation.
 * Optimized for tablet landscape mode with edge-to-edge display.
 */
@AndroidEntryPoint
class MainActivity : FragmentActivity() {
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        
        setContent {
            NeuroHISTheme {
                Surface(
                    modifier = Modifier.fillMaxSize()
                ) {
                    NeuroHISApp()
                }
            }
        }
    }
}
