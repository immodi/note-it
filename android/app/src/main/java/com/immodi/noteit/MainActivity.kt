package com.immodi.noteit

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.immodi.noteit.ui.NoteitApp
import com.immodi.noteit.ui.theme.NoteitTheme

private var emulatorsConfigured = false

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        if (BuildConfig.DEBUG && !emulatorsConfigured) {
            FirebaseAuth.getInstance().useEmulator(BuildConfig.EMULATOR_HOST, 9099)
            FirebaseFirestore.getInstance().useEmulator(BuildConfig.EMULATOR_HOST, 8088)
            emulatorsConfigured = true
        }
        super.onCreate(savedInstanceState)
        setContent {
            NoteitTheme {
                NoteitApp()
            }
        }
    }
}
