package com.talkingleo.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.talkingleo.app.ui.TalkingScreen
import com.talkingleo.app.ui.theme.TalkingLeoTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TalkingLeoTheme {
                TalkingScreen()
            }
        }
    }
}
