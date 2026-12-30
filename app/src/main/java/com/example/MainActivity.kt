package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.ui.graphics.toArgb
import com.example.ui.JarvisApp
import com.example.ui.theme.JarvisTheme
import com.example.ui.theme.ObsidianCanvas

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(ObsidianCanvas.copy(alpha = 0f).toArgb()),
            navigationBarStyle = SystemBarStyle.dark(ObsidianCanvas.copy(alpha = 0f).toArgb())
        )
        setContent {
            JarvisTheme {
                JarvisApp()
            }
        }
    }
}
