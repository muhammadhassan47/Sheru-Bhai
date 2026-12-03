package com.talkingleo.app.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.talkingleo.app.R
import com.talkingleo.app.lion.Sheru3DView

/** One dance / emote Sheru can do. [anim] is the animation clip name in
 *  sheru.glb. New dance clips (from Mixamo, merged into the same file)
 *  are added here as new items — no other code changes needed. */
private data class SheruDance(
    val name: String,
    val emoji: String,
    val tagline: String,
    val anim: String
)

private val SheruDances = listOf(
    SheruDance("Salsa Dance", "\uD83D\uDD7A", "Sheru Bhai's signature move!", "Salsa"),
    SheruDance("Hip Hop", "\uD83C\uDFB5", "Sheru Bhai busts a move!", "HipHop"),
    SheruDance("Arguing", "\uD83D\uDDE3\uFE0F", "Sheru Bhai is making his point!", "Argue"),
    SheruDance("Wave Hello", "\uD83D\uDC4B", "A royal wave for the fans.", "Wave"),
    SheruDance("Talk", "\uD83D\uDDE3\uFE0F", "Sheru Bhai has something to say!", "Talk"),
    SheruDance("Talking", "\uD83D\uDDE3\uFE0F", "Sheru Bhai chats with style!", "Talking")
)

/**
 * The Dances (emotes) page: Sheru stands on stage and the user picks a
 * dance from a grid. Tapping a dance makes him perform that animation
 * right away. Reached from the Dances tab in the bottom navigation.
 */
@Composable
fun DancesScreen() {
    var actionName by remember { mutableStateOf("") }
    var actionKey by remember { mutableIntStateOf(0) }
    var currentDance by remember { mutableStateOf("Tap a dance below!") }
    var modelLoaded by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        // Mansion stage behind Sheru.
        Image(
            painter = painterResource(id = R.drawable.mansion_bg),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.25f))
        )

        Column(modifier = Modifier.fillMaxSize()) {
            // Sheru on stage, big.
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                Sheru3DView(
                    modifier = Modifier.fillMaxSize(),
                    isTalking = actionName == "Talk",
                    actionName = actionName,
                    actionKey = actionKey,
                    azimuthDeg = 0f,
                    onModelAvailable = { modelLoaded = it }
                )
                if (!modelLoaded) {
                    Text(
                        text = "Loading Sheru Bhai…",
                        color = Color.White,
                        fontSize = 15.sp,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
                // What he is doing right now.
                Text(
                    text = currentDance,
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .background(Color.Black.copy(alpha = 0.55f), RoundedCornerShape(20.dp))
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                )
            }

            // The dance / emote grid: two compact cards per row, so
            // Sheru keeps most of the screen for the stage.
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(SheruDances) { dance ->
                    Button(
                        onClick = {
                            actionName = dance.anim
                            actionKey++
                            currentDance = "${dance.emoji} ${dance.name}!"
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFFFD54F),
                            contentColor = Color(0xFF4E342E)
                        ),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(
                            horizontal = 8.dp,
                            vertical = 8.dp
                        )
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(text = dance.emoji, fontSize = 22.sp)
                            Text(
                                text = dance.name,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = dance.tagline,
                                fontSize = 10.sp,
                                maxLines = 1,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
            Box(modifier = Modifier.height(4.dp))
        }
    }
}
