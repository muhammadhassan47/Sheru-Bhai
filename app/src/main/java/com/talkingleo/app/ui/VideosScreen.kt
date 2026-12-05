package com.talkingleo.app.ui

import android.content.Context
import android.content.Intent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.talkingleo.app.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random

/** One video in Sheru's feed. Thumbnails are the app's own images for now —
 *  real videos will stream from Firebase Storage later. */
private data class SheruVideo(
    val id: Int,
    val title: String,
    val caption: String,
    val duration: String,
    val imageRes: Int,
    val baseLikes: Long,
    val commentCount: Long,
)

private data class FakeComment(
    val username: String,
    val text: String,
    val likes: Long,
)

/** Pool of believable Sheru comments — each video gets a seeded pick of 5. */
private val FakeCommentsPool = listOf(
    FakeComment("@lionking_fan", "Sheru is the real billionaire 😂", 128400),
    FakeComment("@sheru_army", "Billion trillion dollars and still humble 👑", 96400),
    FakeComment("@boli_king", "Tiger never stood a chance 🐅", 87200),
    FakeComment("@dancequeen99", "This lion dances better than me 💃", 45100),
    FakeComment("@mom_of_three", "My kids watch this 10 times a day 🦁", 38900),
    FakeComment("@roarfan", "The roar at the end 😭😭", 31200),
    FakeComment("@gamer_ali", "Sheru bhai OP 🔥🔥🔥", 28700),
    FakeComment("@waiting4sheru", "When is the next Boli battle??", 24100),
    FakeComment("@luxury_life", "That mansion though 😍", 19800),
    FakeComment("@hassan_47", "I showed this to my dadi and she laughed 😂", 17400),
    FakeComment("@sheru_squad", "Best lion on the internet, no debate", 15200),
    FakeComment("@carlover_pk", "The car collection is insane 🏎️", 12900),
)

/** 10 placeholder videos. Likes are seeded per video (stable across scrolls),
 *  random from a few thousand up to 3.6 million. */
private fun buildVideoList(): List<SheruVideo> {
    val defs = listOf(
        Triple("Sheru's Dance Battle", "Sheru shows off his salsa moves 👑", R.drawable.mansion_double_staircase),
        Triple("Billion Trillion Boli", "900 Billion Trillion dollars! Who can beat Sheru?", R.drawable.arena_royal),
        Triple("Sheru's Garage Tour", "Every car in the garage is Sheru's 🏎️", R.drawable.car_hypercar_fleet),
        Triple("Mansion Walkthrough", "Welcome to Sheru's private sky cinema 🏰", R.drawable.house_sky_cinema),
        Triple("Sheru Roars!", "The loudest roar in the jungle 🦁", R.drawable.mansion_fountain_hall),
        Triple("Sheru vs Tiger", "The rematch nobody asked for… Tiger wants revenge 🐅", R.drawable.arena_mars),
        Triple("Sheru's Pool Party", "Pool, gold and a billion trillion vibes ☀️", R.drawable.mansion_royal_pool),
        Triple("Future Mansion Tour", "Sheru's mansion from the year 3000 🚀", R.drawable.mansion_futuristic_atrium),
        Triple("Flying Car Ride", "Sheru takes the neon flying car for a spin ✨", R.drawable.car_flying_neon),
        Triple("Diamond Vault Heist", "Sheru opens the diamond vault 💎", R.drawable.arena_diamond_vault),
    )
    return defs.mapIndexed { idx, (title, caption, imageRes) ->
        val rnd = Random(20261205L + idx * 7919L)
        SheruVideo(
            id = idx,
            title = title,
            caption = caption,
            duration = "0:${20 + rnd.nextInt(11)}",
            imageRes = imageRes,
            baseLikes = 5_000L + rnd.nextInt(3_595_001),
            commentCount = 1_200L + rnd.nextInt(118_000),
        )
    }
}

/** Seeded pick of 5 comments for a video, so the same video always shows
 *  the same comments. */
private fun commentsFor(videoId: Int): List<FakeComment> {
    return FakeCommentsPool.shuffled(Random(777L + videoId * 131L)).take(5)
}

/** Formats a count the way social apps do: 3.6M, 845K, 12.4K, 987. */
private fun formatCount(count: Long): String {
    return when {
        count >= 1_000_000 -> {
            val v = count / 1_000_000.0
            val s = if (v >= 10) v.toInt().toString()
            else "%.1f".format(v).trimEnd('0').trimEnd('.')
            "${s}M"
        }
        count >= 1_000 -> {
            val v = count / 1_000.0
            val s = if (v >= 100) v.toInt().toString()
            else "%.1f".format(v).trimEnd('0').trimEnd('.')
            "${s}K"
        }
        else -> count.toString()
    }
}

/**
 * Sheru's Videos tab — a real Shorts / TikTok / Reels style feed: one
 * full-screen video per page, swipe up/down to the next one, looping
 * forever (the list repeats, so it never ends). Double-tap to like with
 * the big heart pop, like button toggles, comments open a bottom sheet.
 * Videos themselves stream from Firebase later — thumbnails are the app's
 * own images for now.
 */
@Composable
fun VideosScreen() {
    val videos = remember { buildVideoList() }
    // Fake-infinite scroll: 100 pages of the list, starting in the middle,
    // so the user can swipe up/down forever without hitting an end.
    val totalPages = videos.size * 100
    val startPage = videos.size * 50
    val pagerState = rememberPagerState(
        initialPage = startPage,
        pageCount = { totalPages }
    )
    // Like state per video id, kept in memory while the screen is open.
    val liked = remember { mutableStateMapOf<Int, Boolean>() }
    val context = LocalContext.current
    var commentsVideo by remember { mutableStateOf<SheruVideo?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        VerticalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize()
        ) { page ->
            val video = videos[page % videos.size]
            val isLiked = liked[video.id] == true
            VideoPage(
                video = video,
                isLiked = isLiked,
                likeCount = video.baseLikes + if (isLiked) 1 else 0,
                onLikeToggle = { liked[video.id] = !isLiked },
                onDoubleTapLike = { if (!isLiked) liked[video.id] = true },
                onCommentClick = { commentsVideo = video },
                onShareClick = {
                    val text = "Watch \"${video.title}\" by Sheru Bhai 🦁👑 " +
                            "Can you beat him in Boli?"
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, text)
                    }
                    try {
                        context.startActivity(
                            Intent.createChooser(intent, "Share Sheru's video")
                        )
                    } catch (_: Exception) {
                    }
                }
            )
        }

        // Small top chip, like the Shorts top bar.
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 14.dp, top = 14.dp)
                .background(Color.Black.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Text(
                text = "🎬 Sheru's Videos",
                color = Color(0xFFFFD54F),
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1
            )
        }

        val sheetVideo = commentsVideo
        if (sheetVideo != null) {
            CommentsSheet(
                video = sheetVideo,
                onDismiss = { commentsVideo = null }
            )
        }
    }
}

/** One full-screen video page in the feed. */
@Composable
private fun VideoPage(
    video: SheruVideo,
    isLiked: Boolean,
    likeCount: Long,
    onLikeToggle: () -> Unit,
    onDoubleTapLike: () -> Unit,
    onCommentClick: () -> Unit,
    onShareClick: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    // Big double-tap heart animation (scale pop + fade).
    val heartScale = remember { Animatable(0f) }
    val heartAlpha = remember { Animatable(0f) }
    var heartTick by remember { mutableIntStateOf(0) }

    fun playBigHeart() {
        heartTick++
        scope.launch {
            heartAlpha.snapTo(1f)
            heartScale.snapTo(0.4f)
            heartScale.animateTo(1.15f, tween(220, easing = FastOutSlowInEasing))
            heartScale.animateTo(1f, tween(120))
            delay(400)
            heartAlpha.animateTo(0f, tween(300))
            heartScale.snapTo(0f)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Image(
            painter = painterResource(video.imageRes),
            contentDescription = video.title,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )
        // Dark gradients top + bottom so text and buttons stay readable.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.Black.copy(alpha = 0.45f),
                            Color.Transparent,
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.65f)
                        )
                    )
                )
        )

        // Double-tap anywhere on the video to like (scrolling still works:
        // detectTapGestures only fires on a real double-tap, not a swipe).
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(video.id) {
                    detectTapGestures(
                        onDoubleTap = {
                            onDoubleTapLike()
                            playBigHeart()
                        }
                    )
                }
        )

        // Big heart that pops in the centre on double-tap.
        if (heartTick > 0) {
            Icon(
                imageVector = Icons.Filled.Favorite,
                contentDescription = null,
                tint = Color(0xFFFF3040),
                modifier = Modifier
                    .size(110.dp)
                    .align(Alignment.Center)
                    .graphicsLayer {
                        scaleX = heartScale.value
                        scaleY = heartScale.value
                        alpha = heartAlpha.value
                    }
            )
        }

        // Duration chip, top-right.
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(end = 14.dp, top = 14.dp)
                .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                .padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            Text(
                text = video.duration,
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }

        // Bottom-left: who posted it, title, caption, music line.
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 14.dp, end = 76.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .background(Color(0xFFFFD54F), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = "🦁", fontSize = 18.sp, maxLines = 1)
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "@sheru.bhai",
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1
                )
            }
            Text(
                text = video.title,
                color = Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = video.caption,
                color = Color.White.copy(alpha = 0.85f),
                fontSize = 13.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.MusicNote,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.85f),
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Sheru's Billion Trillion Anthem",
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Right action rail: like / comment / share, like the real apps.
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 10.dp, bottom = 104.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                IconButton(
                    onClick = onLikeToggle,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = if (isLiked) Icons.Filled.Favorite
                        else Icons.Filled.FavoriteBorder,
                        contentDescription = if (isLiked) "Unlike" else "Like",
                        tint = if (isLiked) Color(0xFFFE2C55) else Color.White,
                        modifier = Modifier.size(34.dp)
                    )
                }
                Text(
                    text = formatCount(likeCount),
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                IconButton(
                    onClick = onCommentClick,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.ChatBubble,
                        contentDescription = "Comments",
                        tint = Color.White,
                        modifier = Modifier.size(32.dp)
                    )
                }
                Text(
                    text = formatCount(video.commentCount),
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                IconButton(
                    onClick = onShareClick,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Share,
                        contentDescription = "Share",
                        tint = Color.White,
                        modifier = Modifier.size(30.dp)
                    )
                }
                Text(
                    text = "Share",
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
        }
    }
}

/** Fake comments bottom sheet for a video. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CommentsSheet(
    video: SheruVideo,
    onDismiss: () -> Unit,
) {
    val comments = remember(video.id) { commentsFor(video.id) }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF1A1210),
        dragHandle = { BottomSheetDefaults.DragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp)
        ) {
            Text(
                text = "Comments • ${formatCount(video.commentCount)}",
                color = Color(0xFFFFD54F),
                fontSize = 16.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = video.title,
                color = Color.White.copy(alpha = 0.7f),
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(14.dp))
            LazyColumn(
                modifier = Modifier.heightIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items(comments) { comment ->
                    Row(verticalAlignment = Alignment.Top) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .background(Color(0xFFFFD54F), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = comment.username.drop(1).take(1).uppercase(),
                                color = Color(0xFF4E342E),
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = comment.username,
                                color = Color.White.copy(alpha = 0.65f),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                            Text(
                                text = comment.text,
                                color = Color.White,
                                fontSize = 14.sp
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = "❤️ ${formatCount(comment.likes)}",
                                color = Color.White.copy(alpha = 0.55f),
                                fontSize = 11.sp,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Showing top comments",
                color = Color.White.copy(alpha = 0.45f),
                fontSize = 11.sp,
                maxLines = 1
            )
        }
    }
}
