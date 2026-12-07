package com.sherubhai3d.app.ui

import kotlinx.coroutines.flow.MutableStateFlow

/** Tiny bridge between MainActivity's hardware volume keys and the Videos
 *  tab: pressing volume up/down while a video is playing also unmutes it.
 *
 *  MainActivity bumps [unmuteRequests] on a volume-key press, but only
 *  while the Videos tab is active (TalkingScreen keeps [videosTabActive]
 *  in sync with the current tab). The current video page collects the
 *  flow and unmutes its player. The system volume still changes normally
 *  because MainActivity returns super.onKeyDown(). */
object VideoVolumeBus {
    @Volatile
    var videosTabActive: Boolean = false

    val unmuteRequests = MutableStateFlow(0)

    fun requestUnmute() {
        unmuteRequests.value += 1
    }
}
