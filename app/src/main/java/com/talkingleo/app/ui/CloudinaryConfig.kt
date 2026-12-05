package com.talkingleo.app.ui

import com.talkingleo.app.R

// Set CLOUD_NAME to your Cloudinary cloud name (from cloudinary.com
// dashboard) — videos are uploaded in the Cloudinary Media Library with
// these public IDs. Until CLOUD_NAME is set, the Videos tab shows the
// thumbnail image for each video instead of playing it.
object CloudinaryConfig {
    const val CLOUD_NAME = "kuahntgq"

    /** True once the user has put their real cloud name in. */
    val isConfigured: Boolean
        get() = CLOUD_NAME != "YOUR_CLOUD_NAME" && CLOUD_NAME.isNotBlank()

    /** Streaming URL for a video uploaded with this public ID.
     *  Adaptive HLS: Cloudinary serves a master playlist and ExoPlayer
     *  picks the rendition that fits the connection (720p / 540p / 270p)
     *  and adapts if it slows down, so playback stops buffering on wifi. */
    fun videoUrl(publicId: String): String =
        "https://res.cloudinary.com/$CLOUD_NAME/video/upload/sp_auto/$publicId.m3u8"

    /** Plain progressive MP4 URL — fallback if the HLS stream fails. */
    fun videoUrlMp4(publicId: String): String =
        "https://res.cloudinary.com/$CLOUD_NAME/video/upload/$publicId.mp4"
}

/** One video in Sheru's feed. Upload the matching video in the Cloudinary
 *  Media Library with the given public ID (no file extension in the ID).
 *  [youtubeId] is the fallback: the YouTube video ID (the part after
 *  "v=" in the watch URL) of the same video on the user's own channel.
 *  It is null until he sends the YouTube links — only then, if Cloudinary
 *  HLS *and* MP4 both fail, the app plays the YouTube version through
 *  YouTube's own IFrame player instead of showing the thumbnail. */
data class VideoItem(
    val publicId: String,
    val title: String,
    val caption: String,
    val music: String,
    val thumbnailRes: Int,
    val youtubeId: String? = null,
)

/** Sheru's videos — only the 2 real uploaded ones. The thumbnail is only
 *  a poster/fallback — once the real video is uploaded with the matching
 *  public ID, the video plays. */
val VIDEOS: List<VideoItem> = listOf(
    VideoItem(
        publicId = "sheru_golden_card",
        title = "Sheru Bhai's Golden Premium Card",
        caption = "Sheru drops his golden card… Black Panther goes shopping! 😈",
        music = "Sheru's Billion Trillion Anthem",
        thumbnailRes = R.drawable.mansion_double_staircase
    ),
    VideoItem(
        publicId = "sheru_bought_america",
        title = "Sheru Bought the ENTIRE America!",
        caption = "Sheru buys the whole country… Ambani has entered the chat 😱",
        music = "Sheru's Billion Trillion Anthem",
        thumbnailRes = R.drawable.arena_royal
    ),
)
