package com.sherubhai3d.app

import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.sherubhai3d.app.ui.TalkingScreen
import com.sherubhai3d.app.ui.VideoVolumeBus
import com.sherubhai3d.app.ui.theme.SheruBhai3DTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SheruBhai3DTheme {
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
