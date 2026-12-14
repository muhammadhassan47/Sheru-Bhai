package com.sherubhai3d.app

import android.Manifest
import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.sherubhai3d.app.ui.TalkingScreen
import com.sherubhai3d.app.ui.VideoVolumeBus
import com.sherubhai3d.app.ui.theme.SheruBhai3DTheme
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {

    private var showReminderAsk by mutableStateOf(false)

    private val requestNotifications =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) {
            // Granted or not, the next reminder slot stays queued;
            // it simply shows nothing while notifications are off.
            SheruReminders.scheduleNext(this)
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        SheruReminders.scheduleNext(this)
        setContent {
            SheruBhai3DTheme {
                TalkingScreen()
                if (showReminderAsk) {
                    AlertDialog(
                        onDismissRequest = ::dismissReminderAsk,
                        title = { Text("Sheru reminders 🦁") },
                        text = {
                            Text(
                                "Get two fun reminders a day so you don't " +
                                    "miss playing with Sheru."
                            )
                        },
                        confirmButton = {
                            TextButton(onClick = {
                                dismissReminderAsk()
                                requestNotifications.launch(
                                    Manifest.permission.POST_NOTIFICATIONS
                                )
                            }) {
                                Text("Allow reminders")
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = ::dismissReminderAsk) {
                                Text("Not now")
                            }
                        },
                    )
                }
                // Ask after the user has had a little time with Sheru,
                // not the second the app opens.
                LaunchedEffect(Unit) {
                    delay(20_000)
                    if (SheruReminders.shouldAskPermission(this@MainActivity)) {
                        showReminderAsk = true
                    }
                }
            }
        }
    }

    private fun dismissReminderAsk() {
        showReminderAsk = false
        SheruReminders.markPermissionAsked(this)
    }

    override fun onStart() {
        super.onStart()
        SheruReminders.appOpen = true
    }

    override fun onStop() {
        SheruReminders.appOpen = false
        super.onStop()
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
