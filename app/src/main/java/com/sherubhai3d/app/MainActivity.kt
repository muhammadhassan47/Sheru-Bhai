package com.sherubhai3d.app

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.KeyEvent
import android.widget.Toast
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
import com.google.android.play.core.appupdate.AppUpdateInfo
import com.google.android.play.core.appupdate.AppUpdateManager
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.appupdate.AppUpdateOptions
import com.google.android.play.core.install.InstallStateUpdatedListener
import com.google.android.play.core.install.model.AppUpdateType
import com.google.android.play.core.install.model.InstallStatus
import com.google.android.play.core.install.model.UpdateAvailability
import com.sherubhai3d.app.ui.TalkingScreen
import com.sherubhai3d.app.ui.VideoVolumeBus
import com.sherubhai3d.app.ui.theme.SheruBhai3DTheme
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {

    private var showReminderAsk by mutableStateOf(false)

    // --- In-app update prompt (Google Play) ---
    private lateinit var appUpdateManager: AppUpdateManager
    private var updateAvailable by mutableStateOf<AppUpdateInfo?>(null)
    private var updateDownloaded by mutableStateOf(false)
    private var promptedVersionCode: Int? = null
    private var updateCheckRunning = false

    private val installStateListener = InstallStateUpdatedListener { state ->
        if (state.installStatus() == InstallStatus.DOWNLOADED) {
            updateDownloaded = true
        }
    }

    private val playUpdateFlow =
        registerForActivityResult(
            ActivityResultContracts.StartIntentSenderForResult()
        ) {
            // Whatever the user chose in Play's update screen, nothing
            // else to do here: a flexible download finishing is handled
            // by installStateListener, and "Later" simply prompts again
            // next time the app is opened.
        }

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
        appUpdateManager = AppUpdateManagerFactory.create(this)
        appUpdateManager.registerListener(installStateListener)
        setContent {
            SheruBhai3DTheme {
                TalkingScreen()

                // A flexible update finished downloading: ask to restart
                // so it installs.
                if (updateDownloaded) {
                    AlertDialog(
                        onDismissRequest = { updateDownloaded = false },
                        title = { Text("Update ready 🦁") },
                        text = {
                            Text(
                                "The new Sheru Bhai update is downloaded. " +
                                    "Restart the app to finish updating."
                            )
                        },
                        confirmButton = {
                            TextButton(onClick = {
                                updateDownloaded = false
                                appUpdateManager.completeUpdate()
                            }) {
                                Text("Restart now")
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { updateDownloaded = false }) {
                                Text("Later")
                            }
                        },
                    )
                } else {
                    // A newer version is on Google Play: offer it once
                    // per app open (tapping Later asks again next open).
                    updateAvailable?.let { update ->
                        AlertDialog(
                            onDismissRequest = { updateAvailable = null },
                            title = { Text("Sheru update available 🦁") },
                            text = {
                                Text(
                                    "A new version of Sheru Bhai is ready. " +
                                        "Update now to get the latest fun!"
                                )
                            },
                            confirmButton = {
                                TextButton(onClick = {
                                    updateAvailable = null
                                    startPlayUpdate(update)
                                }) {
                                    Text("Update now")
                                }
                            },
                            dismissButton = {
                                TextButton(onClick = { updateAvailable = null }) {
                                    Text("Later")
                                }
                            },
                        )
                    }
                }

                if (showReminderAsk && updateAvailable == null && !updateDownloaded) {
                    AlertDialog(
                        onDismissRequest = ::dismissReminderAsk,
                        title = { Text("Sheru reminders 🦁") },
                        text = {
                            Text(
                                "Get a few fun reminders a day so you don't " +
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

    override fun onResume() {
        super.onResume()
        checkForPlayUpdate()
    }

    override fun onDestroy() {
        if (::appUpdateManager.isInitialized) {
            appUpdateManager.unregisterListener(installStateListener)
        }
        super.onDestroy()
    }

    private fun checkForPlayUpdate() {
        // The Android Studio debug build (.debug) has no Play listing,
        // and a sideloaded build simply fails the check below — both
        // are ignored quietly.
        if (packageName.endsWith(".debug") || updateCheckRunning) return
        updateCheckRunning = true
        appUpdateManager.appUpdateInfo
            .addOnSuccessListener { info ->
                updateCheckRunning = false
                when {
                    info.installStatus() == InstallStatus.DOWNLOADED ->
                        updateDownloaded = true
                    info.updateAvailability() ==
                        UpdateAvailability.UPDATE_AVAILABLE &&
                        promptedVersionCode != info.availableVersionCode() -> {
                        promptedVersionCode = info.availableVersionCode()
                        updateAvailable = info
                    }
                    // An immediate update that was interrupted (for
                    // example the app was closed mid-update) resumes.
                    info.updateAvailability() ==
                        UpdateAvailability.DEVELOPER_TRIGGERED_UPDATE_IN_PROGRESS ->
                        startPlayUpdate(info)
                }
            }
            .addOnFailureListener {
                updateCheckRunning = false
            }
    }

    private fun startPlayUpdate(info: AppUpdateInfo) {
        // Flexible is friendlier: it downloads in the background while
        // the user keeps playing, then we ask them to restart. Fall
        // back to immediate, then to the Play Store page.
        val type = when {
            info.isUpdateTypeAllowed(AppUpdateType.FLEXIBLE) ->
                AppUpdateType.FLEXIBLE
            info.isUpdateTypeAllowed(AppUpdateType.IMMEDIATE) ->
                AppUpdateType.IMMEDIATE
            else -> null
        }
        val started = type != null && try {
            appUpdateManager.startUpdateFlowForResult(
                info,
                playUpdateFlow,
                AppUpdateOptions.newBuilder(type).build(),
            )
        } catch (_: Exception) {
            false
        }
        if (!started) openPlayStore()
    }

    private fun openPlayStore() {
        try {
            startActivity(
                Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse("market://details?id=$packageName"),
                ).setPackage("com.android.vending")
            )
        } catch (_: ActivityNotFoundException) {
            try {
                startActivity(
                    Intent(
                        Intent.ACTION_VIEW,
                        Uri.parse(
                            "https://play.google.com/store/apps/details?id=$packageName"
                        ),
                    )
                )
            } catch (_: ActivityNotFoundException) {
                Toast.makeText(
                    this,
                    "Couldn't open Google Play. Please try again later.",
                    Toast.LENGTH_SHORT,
                ).show()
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
