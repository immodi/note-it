package com.immodi.noteit

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.immodi.noteit.ui.NoteitApp
import com.immodi.noteit.ui.theme.NoteitTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            NoteitTheme {
                NoteitApp()
            }
        }
    }
}
