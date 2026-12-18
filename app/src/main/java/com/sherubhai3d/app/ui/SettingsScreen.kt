package com.sherubhai3d.app.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

const val DEFAULT_FORTUNE_TEXT = "10 Millions 10 Billions Infinity Trillions Dollars"

val RandomFortunePresets = listOf(
    "10 Millions 10 Billions Infinity Trillions Dollars",
    "999 Billion Trillion Gold Dollars",
    "500 Quadrillion Infinity Dollars",
    "100 Million Billion Mega Cash",
    "777 Trillion Infinity Royal Dollars",
    "Infinity Billion Trillion Dollars",
)

@Composable
private fun SettingsCard(
    icon: ImageVector,
    title: String,
    content: @Composable () -> Unit,
) {
    // Compact in landscape: the screen is short, so tighter cards leave
    // more room for the settings themselves.
    val isLandscape =
        LocalConfiguration.current.let { it.screenWidthDp > it.screenHeightDp }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0xFF1D1D22))
            .border(1.dp, Color(0xFFFFD54F).copy(alpha = 0.25f), RoundedCornerShape(18.dp))
            .padding(if (isLandscape) 10.dp else 14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color(0xFFFFD54F),
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = title,
                color = Color.White,
                fontSize = if (isLandscape) 14.sp else 15.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(modifier = Modifier.height(if (isLandscape) 8.dp else 10.dp))
        content()
    }
}

/**
 * Simple Settings page:
 * - Home Mansion background switcher
 * - Voice & sound-effects volume sliders (+ Test Voice button)
 * - Top-right fortune text input & auto-randomize toggle
 * - What this app does summary
 * - Clear Privacy Policy text
 * - Credits for the CC-licensed art and icons
 */
@Composable
fun SettingsScreen(
    selectedMansionId: String,
    voiceVolume: Float,
    sfxVolume: Float,
    fortuneText: String,
    randomFortuneEnabled: Boolean,
    onSelectMansion: (String) -> Unit,
    onVoiceVolumeChange: (Float) -> Unit,
    onSfxVolumeChange: (Float) -> Unit,
    onTestVoice: () -> Unit,
    onFortuneTextChange: (String) -> Unit,
    onRandomFortuneToggle: (Boolean) -> Unit,
    onRandomizeFortuneNow: () -> Unit,
    onRateUs: () -> Unit = {},
) {
    var fortuneDraft by remember(fortuneText) { mutableStateOf(fortuneText) }
    // Compact in landscape: the screen is short, so smaller thumbnails
    // and tighter spacing leave more room to scroll.
    val isLandscape =
        LocalConfiguration.current.let { it.screenWidthDp > it.screenHeightDp }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(if (isLandscape) 8.dp else 12.dp)
        ) {
            // 1. Sheru Home Mansion Background Picker
            SettingsCard(
                icon = Icons.Filled.Home,
                title = "Change Sheru Mansion (Home Background)"
            ) {
                Text(
                    text = "Tap any mansion below to change Sheru Bhai's main Home screen background.",
                    color = Color.White.copy(alpha = 0.72f),
                    fontSize = 12.sp
                )
                Spacer(modifier = Modifier.height(10.dp))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(HomeMansionBackgrounds) { option ->
                        val isSelected = option.id == selectedMansionId
                        Box(
                            modifier = Modifier
                                .width(if (isLandscape) 84.dp else 102.dp)
                                .height(if (isLandscape) 130.dp else 158.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .border(
                                    width = if (isSelected) 2.5.dp else 1.dp,
                                    color = if (isSelected) Color(0xFFFFD54F) else Color.White.copy(alpha = 0.25f),
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable { onSelectMansion(option.id) }
                        ) {
                            Image(
                                painter = painterResource(option.imageRes),
                                contentDescription = option.title,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f))
                                        )
                                    )
                                    .padding(horizontal = 6.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = option.title,
                                    color = if (isSelected) Color(0xFFFFD54F) else Color.White,
                                    fontSize = 10.sp,
                                    lineHeight = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            if (isSelected) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(6.dp)
                                        .size(22.dp)
                                        .background(Color(0xFFFFD54F), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = "Selected",
                                        tint = Color(0xFF4E342E),
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 2. Voice & Sound Volume Controls
            SettingsCard(
                icon = Icons.AutoMirrored.Filled.VolumeUp,
                title = "Voice & Sound Volumes"
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Sheru Voice Volume", color = Color.White.copy(alpha = 0.9f), fontSize = 13.sp)
                    Text("${(voiceVolume * 100).roundToInt()}%", color = Color(0xFFFFD54F), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
                Slider(
                    value = voiceVolume,
                    onValueChange = onVoiceVolumeChange,
                    valueRange = 0f..1f,
                    colors = SliderDefaults.colors(
                        thumbColor = Color(0xFFFFD54F),
                        activeTrackColor = Color(0xFFFFD54F),
                        inactiveTrackColor = Color.White.copy(alpha = 0.2f),
                    )
                )

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Music, Dance & Effects Volume", color = Color.White.copy(alpha = 0.9f), fontSize = 13.sp)
                    Text("${(sfxVolume * 100).roundToInt()}%", color = Color(0xFFFFD54F), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
                Slider(
                    value = sfxVolume,
                    onValueChange = onSfxVolumeChange,
                    valueRange = 0f..1f,
                    colors = SliderDefaults.colors(
                        thumbColor = Color(0xFFFFD54F),
                        activeTrackColor = Color(0xFFFFD54F),
                        inactiveTrackColor = Color.White.copy(alpha = 0.2f),
                    )
                )

                Spacer(modifier = Modifier.height(4.dp))
                Button(
                    onClick = onTestVoice,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFFFD54F),
                        contentColor = Color(0xFF4E342E)
                    )
                ) {
                    Text("Test Sheru Voice", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }

            // 2. Top-Right Fortune Display
            SettingsCard(
                icon = Icons.Filled.AttachMoney,
                title = "Top-Right Fortune Display"
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Randomly Change Fortune", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        Text("Cycles big Sheru dollar amounts automatically", color = Color.White.copy(alpha = 0.6f), fontSize = 11.sp)
                    }
                    Switch(
                        checked = randomFortuneEnabled,
                        onCheckedChange = onRandomFortuneToggle,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color(0xFF4E342E),
                            checkedTrackColor = Color(0xFFFFD54F),
                        )
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = fortuneDraft,
                    onValueChange = { fortuneDraft = it },
                    label = { Text("Custom Fortune Text") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = Color(0xFFFFD54F),
                        unfocusedBorderColor = Color.White.copy(alpha = 0.3f),
                        focusedLabelColor = Color(0xFFFFD54F),
                        unfocusedLabelColor = Color.White.copy(alpha = 0.6f),
                    )
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            val clean = fortuneDraft.trim().ifEmpty { DEFAULT_FORTUNE_TEXT }
                            fortuneDraft = clean
                            onFortuneTextChange(clean)
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFFFD54F),
                            contentColor = Color(0xFF4E342E)
                        )
                    ) {
                        Text("Save Text", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = onRandomizeFortuneNow,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFFFD54F))
                    ) {
                        Text("Random Now", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }

            // 3. What This App Does
            SettingsCard(
                icon = Icons.Filled.Info,
                title = "What This App Does"
            ) {
                Text(
                    text = "SheruBhai3D is an interactive 3D lion companion app.\n" +
                        "• Tap Sheru: Tap him to wave, giggle, laugh, and high-five — and hear his billion-trillion voice lines.\n" +
                        "• 3D Reactions & Dances: Tap Sheru to wave, play random Sheru voice lines, or perform Salsa, Hip Hop, and emotes on his full-screen palace dance stage.\n" +
                        "• Luxury Collections: Browse Sheru's billionaire Cars and Houses galleries.\n" +
                        "• Boli Bidding Arena: Watch Sheru compete against opponents across 5 themed arenas.\n" +
                        "• Videos: Watch Sheru's Shorts-style videos — like, comment, and share them.",
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 12.sp,
                    lineHeight = 18.sp
                )
            }

            // 4. Privacy Policy
            SettingsCard(
                icon = Icons.Filled.PrivacyTip,
                title = "Privacy Policy"
            ) {
                Text(
                    text = "SheruBhai3D respects your privacy:\n" +
                        "• No Account, No Tracking: This app does not require an account, does not track your location, and does not track how you use the app.\n" +
                        "• Saved On Your Device: App settings such as volume levels, fortune text, and in-app coin scores are saved only on your device. Nothing you do in the app is uploaded or shared by us with anyone.\n" +
                        "• Streaming: Videos and shop photos are streamed from our media host (Cloudinary). Like any video or photo on the internet, loading them connects your device to their servers — we do not send them your name, your account, or anything you type in the app.\n" +
                        "• Comments: Anything you type as a comment stays on your device — it is never uploaded, transmitted, or shared with anyone.\n" +
                        "• Reminders: If you allow notifications, a few fun Sheru reminders a day are scheduled on your device itself — nothing is sent anywhere, and you can turn them off in your phone's app notification settings.\n" +
                        "• AI-Created Content: All voices, characters, videos, and images in this app are created by the developer using AI and are for entertainment purposes only.",
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 12.sp,
                    lineHeight = 18.sp
                )
            }

            // Rate Us — always available here, even after the Home
            // prompt has been answered.
            SettingsCard(
                icon = Icons.Filled.Star,
                title = "Rate Sheru Bhai"
            ) {
                Text(
                    text = "Enjoying Sheru Bhai? Rate the app and share your " +
                        "testing experience on Google Play — it really helps " +
                        "Sheru grow! 🦁",
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 12.sp,
                    lineHeight = 18.sp
                )
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = onRateUs,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFFFD54F),
                        contentColor = Color(0xFF4E342E)
                    )
                ) {
                    Text("⭐ Rate Us", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }

            // 5. Credits — the CC licences for the art and icons
            // legally require the authors to be credited where users
            // can see it (Google Play's IP policy too). This card is
            // that credit: do not remove it. (The 3D lion is the
            // developer's own model, so it needs no third-party credit.)
            SettingsCard(
                icon = Icons.Filled.Star,
                title = "Credits"
            ) {
                Text(
                    text = "Trophy & Treasure Art: 2D game assets by vinish.dev, used under CC BY 4.0.\n" +
                        "Icons: game-icons.net, used under CC BY 3.0.",
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 12.sp,
                    lineHeight = 18.sp
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}
