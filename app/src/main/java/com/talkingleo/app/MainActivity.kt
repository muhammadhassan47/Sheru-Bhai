package com.talkingleo.app

import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.talkingleo.app.ui.TalkingScreen
import com.talkingleo.app.ui.VideoVolumeBus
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

    /** Hardware volume keys: while a video is playing, volume up/down also
     *  unmutes it (the Videos screen collects the signal and unmutes the
     *  current page's player). Returning super keeps the normal
     *  system-volume behaviour, so the volume still goes up/down. */
    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if ((keyCode == KeyEvent.KEYCODE_VOLUME_UP ||
                    keyCode == KeyEvent.KEYCODE_VOLUME_DOWN) &&
            VideoVolumeBus.videosTabActive
        ) {
            VideoVolumeBus.requestUnmute()
        }
        return super.onKeyDown(keyCode, event)
    }
}
