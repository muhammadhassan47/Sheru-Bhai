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

    /** Streaming URL for a video uploaded with this public ID. */
    fun videoUrl(publicId: String): String =
        "https://res.cloudinary.com/$CLOUD_NAME/video/upload/$publicId.mp4"
}

/** One video in Sheru's feed. Upload the matching video in the Cloudinary
 *  Media Library with the given public ID (no file extension in the ID). */
data class VideoItem(
    val publicId: String,
    val title: String,
    val caption: String,
    val music: String,
    val thumbnailRes: Int,
)

/** Sheru's 10 videos. The thumbnail is only a poster/fallback — once the
 *  real video is uploaded with the matching public ID, the video plays. */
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
    VideoItem(
        publicId = "sheru_garage",
        title = "Sheru's Garage Tour",
        caption = "Every car in the garage is Sheru's 🏎️",
        music = "Sheru's Billion Trillion Anthem",
        thumbnailRes = R.drawable.car_hypercar_fleet
    ),
    VideoItem(
        publicId = "sheru_mansion_tour",
        title = "Mansion Walkthrough",
        caption = "Welcome to Sheru's private sky cinema 🏰",
        music = "Sheru's Billion Trillion Anthem",
        thumbnailRes = R.drawable.house_sky_cinema
    ),
    VideoItem(
        publicId = "sheru_roar",
        title = "Sheru Roars!",
        caption = "The loudest roar in the jungle 🦁",
        music = "Jungle Roar Beat",
        thumbnailRes = R.drawable.mansion_fountain_hall
    ),
    VideoItem(
        publicId = "sheru_argue",
        title = "Sheru vs Tiger",
        caption = "The rematch nobody asked for… Tiger wants revenge 🐅",
        music = "Sheru's Billion Trillion Anthem",
        thumbnailRes = R.drawable.arena_mars
    ),
    VideoItem(
        publicId = "sheru_salsa",
        title = "Sheru's Salsa Party",
        caption = "Sheru dances salsa like a billion trillion king 💃",
        music = "Sheru's Dance Anthem",
        thumbnailRes = R.drawable.mansion_royal_pool
    ),
    VideoItem(
        publicId = "sheru_hiphop",
        title = "Sheru's Hip Hop Night",
        caption = "Sheru drops beats in his futuristic mansion 🎤",
        music = "Sheru's Hip Hop Beat",
        thumbnailRes = R.drawable.mansion_futuristic_atrium
    ),
    VideoItem(
        publicId = "sheru_wave",
        title = "Sheru Says Hello!",
        caption = "Wave hello to Sheru — he waves back! 👋",
        music = "Sheru's Billion Trillion Anthem",
        thumbnailRes = R.drawable.car_flying_neon
    ),
    VideoItem(
        publicId = "sheru_talking",
        title = "Sheru Talks!",
        caption = "Sheru has a billion trillion things to tell you 🦁",
        music = "Sheru's Billion Trillion Anthem",
        thumbnailRes = R.drawable.arena_diamond_vault
    ),
)
