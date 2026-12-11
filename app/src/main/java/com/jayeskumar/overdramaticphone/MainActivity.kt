package com.jayeskumar.overdramaticphone

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.jayeskumar.overdramaticphone.ui.OverdramaticApp
import com.jayeskumar.overdramaticphone.ui.theme.OverdramaticPhoneTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            OverdramaticPhoneTheme {
                OverdramaticApp()
            }
        }
    }
}
