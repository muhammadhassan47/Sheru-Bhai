package com.sherubhai3d.app.ui

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sherubhai3d.app.R
import kotlin.random.Random

/** Rarity of a trophy. [weight] controls the random drop chance — a lower
 *  weight means it drops less often (legendary is the rarest). */
enum class TrophyRarity(
    val label: String,
    val color: Color,
    val weight: Int,
) {
    COMMON("Common", Color(0xFF9E9E9E), 10),
    RARE("Rare", Color(0xFF42A5F5), 4),
    LEGENDARY("Legendary", Color(0xFFFFD54F), 1),
}

data class TrophyItem(
    val id: String,
    val title: String,
    val emoji: String,
    val rarity: TrophyRarity,
)

/** The full 80-trophy collection. The three auction items (Gold Stone,
 *  Diamond Crown, Mars Ruby) and the five arenas are in here, plus cars,
 *  houses, dances and super-luxury prizes so there is always something
 *  new to win. Existing ids are never renamed — wins already earned
 *  stay owned. */
val AllTrophies = listOf(
    // Common (45)
    TrophyItem("gold_stone", "24K Gold Stone", "🪨", TrophyRarity.COMMON),
    TrophyItem("golden_coin", "Golden Coin", "🪙", TrophyRarity.COMMON),
    TrophyItem("million_bill", "Million Dollar Bill", "💵", TrophyRarity.COMMON),
    TrophyItem("golden_mic", "Golden Spotlight", "🌟", TrophyRarity.COMMON),
    TrophyItem("golden_shoe", "Golden Shoe", "👞", TrophyRarity.COMMON),
    TrophyItem("champion_medal", "Champion Medal", "🥇", TrophyRarity.COMMON),
    TrophyItem("golden_sunglasses", "Golden Sunglasses", "🕶️", TrophyRarity.COMMON),
    TrophyItem("royal_arena", "Royal Arena", "🏟️", TrophyRarity.COMMON),
    TrophyItem("mars_arena", "Mars Arena", "🪐", TrophyRarity.COMMON),
    TrophyItem("jupiter_arena", "Jupiter Arena", "🌕", TrophyRarity.COMMON),
    TrophyItem("ruby_car", "Ruby Car", "🚗", TrophyRarity.COMMON),
    TrophyItem("emerald_mansion", "Emerald Mansion", "🏰", TrophyRarity.COMMON),
    TrophyItem("diamond_shoes", "Diamond Shoes", "👠", TrophyRarity.COMMON),
    TrophyItem("golden_watch", "Golden Watch", "⌚", TrophyRarity.COMMON),
    TrophyItem("platinum_ring", "Platinum Ring", "💍", TrophyRarity.COMMON),
    TrophyItem("sapphire_necklace", "Sapphire Necklace", "📿", TrophyRarity.COMMON),
    TrophyItem("golden_key", "Golden Key", "🔑", TrophyRarity.COMMON),
    TrophyItem("velvet_throne", "Velvet Throne", "🪑", TrophyRarity.COMMON),
    TrophyItem("silver_medal", "Silver Medal", "🥈", TrophyRarity.COMMON),
    TrophyItem("golden_bell", "Golden Bell", "🔔", TrophyRarity.COMMON),
    TrophyItem("crystal_ball", "Crystal Ball", "🔮", TrophyRarity.COMMON),
    TrophyItem("golden_rose", "Golden Rose", "🌹", TrophyRarity.COMMON),
    TrophyItem("golden_cup", "Golden Cup", "🏆", TrophyRarity.COMMON),
    TrophyItem("emerald_ring", "Emerald Ring", "💚", TrophyRarity.COMMON),
    TrophyItem("golden_hat", "Golden Hat", "🎩", TrophyRarity.COMMON),
    TrophyItem("silver_spoon", "Silver Spoon", "🥄", TrophyRarity.COMMON),
    TrophyItem("golden_torch", "Golden Torch", "🔦", TrophyRarity.COMMON),
    TrophyItem("golden_feather", "Golden Feather", "🪶", TrophyRarity.COMMON),
    TrophyItem("lucky_coin", "Lucky Coin", "🍀", TrophyRarity.COMMON),
    TrophyItem("golden_compass", "Golden Compass", "🧭", TrophyRarity.COMMON),
    TrophyItem("golden_shield", "Golden Shield", "🛡️", TrophyRarity.COMMON),
    TrophyItem("ruby_necklace", "Ruby Necklace", "📿", TrophyRarity.COMMON),
    TrophyItem("golden_dice", "Golden Dice", "🎲", TrophyRarity.COMMON),
    TrophyItem("platinum_coin", "Platinum Coin", "🪙", TrophyRarity.COMMON),
    TrophyItem("sapphire_ring", "Sapphire Ring", "💍", TrophyRarity.COMMON),
    TrophyItem("golden_trophy_mini", "Mini Gold Trophy", "🏆", TrophyRarity.COMMON),
    TrophyItem("golden_bow", "Golden Bow", "🏹", TrophyRarity.COMMON),
    TrophyItem("emerald_stone", "Emerald Gemstone", "🟩", TrophyRarity.COMMON),
    TrophyItem("diamond_pendant", "Diamond Pendant", "💎", TrophyRarity.COMMON),
    TrophyItem("golden_anchor", "Golden Anchor", "⚓", TrophyRarity.COMMON),
    TrophyItem("golden_horn", "Golden Horn", "📯", TrophyRarity.COMMON),
    TrophyItem("golden_hourglass", "Golden Hourglass", "⏳", TrophyRarity.COMMON),
    TrophyItem("golden_feather_pen", "Golden Quill", "✒️", TrophyRarity.COMMON),
    TrophyItem("crystal_crown", "Crystal Tiara", "👑", TrophyRarity.COMMON),
    TrophyItem("golden_ticket", "Golden VIP Ticket", "🎟️", TrophyRarity.COMMON),
    // Rare (22)
    TrophyItem("diamond_crown", "Diamond Crown", "👑", TrophyRarity.RARE),
    TrophyItem("mars_ruby", "Mars Ruby Meteor", "💎", TrophyRarity.RARE),
    TrophyItem("emerald_scepter", "Emerald Scepter", "🔱", TrophyRarity.RARE),
    TrophyItem("futuristic_arena", "Futuristic Arena", "🛸", TrophyRarity.RARE),
    TrophyItem("diamond_vault", "Diamond Vault", "💠", TrophyRarity.RARE),
    TrophyItem("golden_guitar", "Golden Guitar", "🎸", TrophyRarity.RARE),
    TrophyItem("golden_crown", "Golden Crown", "👑", TrophyRarity.RARE),
    TrophyItem("diamond_car", "Diamond Car", "🏎️", TrophyRarity.RARE),
    TrophyItem("ruby_mansion", "Ruby Mansion", "🏯", TrophyRarity.RARE),
    TrophyItem("golden_piano", "Golden Piano", "🎹", TrophyRarity.RARE),
    TrophyItem("emerald_yacht", "Emerald Yacht", "⛵", TrophyRarity.RARE),
    TrophyItem("diamond_helicopter", "Diamond Helicopter", "🚁", TrophyRarity.RARE),
    TrophyItem("golden_island", "Golden Island", "🏝️", TrophyRarity.RARE),
    TrophyItem("ruby_jet", "Ruby Jet", "🛫", TrophyRarity.RARE),
    TrophyItem("cyber_hypercar", "Cyber Hypercar", "🏎️", TrophyRarity.RARE),
    TrophyItem("laser_pistol", "Gold Laser Blaster", "🔫", TrophyRarity.RARE),
    TrophyItem("space_station", "Orbital Station", "🛰️", TrophyRarity.RARE),
    TrophyItem("gold_vault_chest", "Gold Vault Chest", "📦", TrophyRarity.RARE),
    TrophyItem("diamond_sword", "Diamond Sword", "⚔️", TrophyRarity.RARE),
    TrophyItem("moon_rover", "Lunar Rover", "🚜", TrophyRarity.RARE),
    TrophyItem("golden_dragon", "Golden Dragon", "🐉", TrophyRarity.RARE),
    TrophyItem("platinum_mansion", "Platinum Mansion", "🏛️", TrophyRarity.RARE),
    // Legendary (13)
    TrophyItem("golden_lion_statue", "Golden Lion Statue", "🦁", TrophyRarity.LEGENDARY),
    TrophyItem("billionaire_yacht", "Billionaire Yacht", "🛥️", TrophyRarity.LEGENDARY),
    TrophyItem("golden_jet", "Golden Jet", "✈️", TrophyRarity.LEGENDARY),
    TrophyItem("trillion_trophy", "Trillion Trophy", "🏆", TrophyRarity.LEGENDARY),
    TrophyItem("trillion_crown", "Trillion Crown", "👑", TrophyRarity.LEGENDARY),
    TrophyItem("golden_palace", "Golden Palace", "🏛️", TrophyRarity.LEGENDARY),
    TrophyItem("phoenix_statue", "Phoenix Statue", "🐦", TrophyRarity.LEGENDARY),
    TrophyItem("trillion_jet", "Trillion Jet", "🚀", TrophyRarity.LEGENDARY),
    TrophyItem("golden_universe", "Golden Universe", "🌌", TrophyRarity.LEGENDARY),
    TrophyItem("diamond_throne", "Diamond Throne", "💎", TrophyRarity.LEGENDARY),
    TrophyItem("moon_base", "Moon Base Alpha", "🌕", TrophyRarity.LEGENDARY),
    TrophyItem("galaxy_crown", "Galaxy Crown", "👑", TrophyRarity.LEGENDARY),
    TrophyItem("quantum_supercomputer", "Quantum Computer", "💻", TrophyRarity.LEGENDARY),
)

/** Real coloured icon for a trophy, picked by category keywords in its id/title.
 *  The icons are REAL images, not thin outlines:
 *  - vinish.dev 2D game assets (CC BY 4.0, free for commercial use):
 *    rendered 3D-style trophy/medal/treasure PNGs in res/drawable-nodpi
 *    (trophy_*.png, treasure_*.png). Credit line belongs in the About /
 *    Settings screen: "2D game assets by vinish.dev, CC BY 4.0".
 *  - game-icons.net (CC BY 3.0, free): filled solid-colour vector icons
 *    in res/drawable/gi_*.xml, each baked with a strong game colour.
 *  One icon per category — the image itself carries the colour, so the
 *  card must NOT tint it (locked trophies only get a greyscale filter). */
@DrawableRes
fun trophyIconRes(trophy: TrophyItem): Int {
    val key = (trophy.id + " " + trophy.title).lowercase()
    return when {
        "scepter" in key -> R.drawable.treasure_sceptre
        "crown" in key || "tiara" in key -> R.drawable.gi_crown
        "orb" in key -> R.drawable.treasure_royal_orb
        "moon" in key -> R.drawable.gi_moon
        "car" in key || "hypercar" in key || "rover" in key -> R.drawable.gi_race_car
        "jet" in key -> R.drawable.gi_jet
        "helicopter" in key -> R.drawable.gi_helicopter
        "rocket" in key -> R.drawable.gi_rocket
        "yacht" in key || "anchor" in key -> R.drawable.gi_anchor
        "island" in key -> R.drawable.gi_island
        "throne" in key -> R.drawable.treasure_royal_orb
        "house" in key || "mansion" in key || "palace" in key -> R.drawable.gi_house
        "gem" in key || "diamond" in key || "emerald" in key ||
                "sapphire" in key || "stone" in key -> R.drawable.treasure_gem_pouch
        "ruby" in key || "ring" in key -> R.drawable.treasure_ruby_ring
        "necklace" in key || "pendant" in key -> R.drawable.treasure_jewellery_box
        "crystal" in key -> R.drawable.trophy_crystal
        "medal" in key -> R.drawable.trophy_medal
        "belt" in key -> R.drawable.trophy_belt
        "rosette" in key -> R.drawable.trophy_rosette
        "plaque" in key -> R.drawable.trophy_plaque
        "ball" in key -> R.drawable.trophy_ball
        "column" in key -> R.drawable.trophy_column
        "star" in key -> R.drawable.trophy_star
        "universe" in key || "galaxy" in key || "space" in key -> R.drawable.gi_star_swirl
        "phoenix" in key -> R.drawable.gi_dragon
        "coin" in key -> R.drawable.treasure_gold_coin
        "bill" in key || "cash" in key -> R.drawable.treasure_cash
        "money" in key -> R.drawable.treasure_money_bag
        "bar" in key -> R.drawable.treasure_gold_bar
        "key" in key -> R.drawable.gi_key
        "watch" in key -> R.drawable.gi_watch
        "hourglass" in key -> R.drawable.gi_hourglass
        "shield" in key -> R.drawable.gi_shield
        "golden_mic" in key -> R.drawable.trophy_star
        "mic" in key -> R.drawable.gi_mic
        "guitar" in key -> R.drawable.gi_guitar
        "piano" in key -> R.drawable.gi_piano
        "lion" in key -> R.drawable.gi_lion
        "dragon" in key -> R.drawable.gi_dragon
        "sword" in key -> R.drawable.gi_sword
        "chest" in key || "vault" in key -> R.drawable.gi_chest
        "cup" in key || "trophy" in key -> R.drawable.trophy_gold_cup
        else -> R.drawable.trophy_gold_cup
    }
}

/**
 * Persistent trophy collection, stored in SharedPreferences so wins survive
 * app restarts. One small object, no database needed.
 */
object TrophyRoomRepository {
    private const val PREFS = "sheru_trophy_room"
    private const val KEY_OWNED = "owned_ids"

    fun ownedIds(context: Context): Set<String> {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getStringSet(KEY_OWNED, emptySet()) ?: emptySet()
    }

    fun ownedCount(context: Context): Int = ownedIds(context).size

    /** Adds [id] to the collection. Returns the item if it was newly added,
     *  null if it was already owned or the id is unknown. */
    fun addWon(context: Context, id: String): TrophyItem? {
        val item = AllTrophies.find { it.id == id } ?: return null
        val owned = ownedIds(context).toMutableSet()
        if (!owned.add(id)) return null
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putStringSet(KEY_OWNED, owned)
            .apply()
        return item
    }

    /** Weighted random pick among UNOWNED trophies (legendary drops less
     *  often). Awards it and returns it, or null when the room is complete. */
    fun awardRandomUnowned(context: Context): TrophyItem? {
        val owned = ownedIds(context)
        val candidates = AllTrophies.filter { it.id !in owned }
        if (candidates.isEmpty()) return null
        val totalWeight = candidates.sumOf { it.rarity.weight }
        var roll = Random.nextInt(totalWeight)
        for (item in candidates) {
            roll -= item.rarity.weight
            if (roll < 0) {
                addWon(context, item.id)
                return item
            }
        }
        val fallback = candidates.last()
        addWon(context, fallback.id)
        return fallback
    }

    /** Weighted random pick among unowned RARE or LEGENDARY trophies only
     *  (for the mystery box). Awards it and returns it, or null if none left. */
    fun awardRandomRareOrLegendary(context: Context): TrophyItem? {
        val owned = ownedIds(context)
        val candidates = AllTrophies.filter {
            it.id !in owned && it.rarity != TrophyRarity.COMMON
        }
        if (candidates.isEmpty()) return null
        val totalWeight = candidates.sumOf { it.rarity.weight }
        var roll = Random.nextInt(totalWeight)
        for (item in candidates) {
            roll -= item.rarity.weight
            if (roll < 0) {
                addWon(context, item.id)
                return item
            }
        }
        val fallback = candidates.last()
        addWon(context, fallback.id)
        return fallback
    }
}

/** Full-screen Trophy Room: progress ("7/54 trophies") plus a grid of trophy
 *  cards, owned ones in full colour and locked ones greyed out. */
@Composable
fun TrophyRoomScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    // In landscape the screen is short: 4 columns of trophies and a
    // compact header, so more of the collection fits on screen.
    val isLandscape =
        LocalConfiguration.current.let { it.screenWidthDp > it.screenHeightDp }
    val owned = TrophyRoomRepository.ownedIds(context)
    val total = AllTrophies.size

    BackHandler { onBack() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF1A1210))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(if (isLandscape) 36.dp else 44.dp)
                        .background(Color(0xFFFFD54F), CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = Color(0xFF4E342E),
                        modifier = Modifier.size(24.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "🏆 Trophy Room",
                    color = Color(0xFFFFD54F),
                    fontSize = if (isLandscape) 18.sp else 22.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1
                )
            }

            Spacer(modifier = Modifier.height(if (isLandscape) 8.dp else 12.dp))

            Text(
                text = "${owned.size}/$total trophies",
                color = Color.White,
                fontSize = if (isLandscape) 13.sp else 15.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(if (isLandscape) 4.dp else 6.dp))
            // Progress bar (plain Boxes: no version-sensitive API).
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (isLandscape) 8.dp else 10.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(Color.White.copy(alpha = 0.18f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(if (total > 0) owned.size.toFloat() / total.toFloat() else 0f)
                        .fillMaxHeight()
                        .background(Color(0xFFFFD54F), RoundedCornerShape(5.dp))
                )
            }
            Text(
                text = if (owned.size >= total) {
                    "🎉 Collection complete! You are a true Billion Trillionaire!"
                } else {
                    "Win Boli battles to collect them all!"
                },
                color = Color.White.copy(alpha = 0.75f),
                fontSize = if (isLandscape) 11.sp else 12.sp,
                modifier = Modifier.padding(top = if (isLandscape) 4.dp else 6.dp)
            )

            Spacer(modifier = Modifier.height(if (isLandscape) 8.dp else 12.dp))

            LazyVerticalGrid(
                columns = GridCells.Fixed(if (isLandscape) 4 else 2),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(AllTrophies) { trophy ->
                    val isOwned = trophy.id in owned
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                if (isOwned) Color(0xFF2D1F16) else Color.Black.copy(alpha = 0.45f)
                            )
                            .border(
                                width = 1.5.dp,
                                color = if (isOwned) trophy.rarity.color
                                else Color.Gray.copy(alpha = 0.4f),
                                shape = RoundedCornerShape(16.dp)
                            )
                            .padding(12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            // Real coloured image — NO tint, so the gold /
                            // ruby / emerald colours show as they are. Locked
                            // trophies are greyed out instead of recoloured.
                            Image(
                                painter = painterResource(trophyIconRes(trophy)),
                                contentDescription = trophy.title,
                                modifier = Modifier
                                    .size(56.dp)
                                    .alpha(if (isOwned) 1f else 0.4f),
                                colorFilter = if (isOwned) null else ColorFilter.colorMatrix(
                                    ColorMatrix().apply { setToSaturation(0f) }
                                )
                            )
                            Text(
                                text = trophy.title,
                                color = if (isOwned) Color.White else Color.Gray,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                maxLines = 2
                            )
                            Box(
                                modifier = Modifier
                                    .background(
                                        trophy.rarity.color.copy(
                                            alpha = if (isOwned) 1f else 0.45f
                                        ),
                                        RoundedCornerShape(8.dp)
                                    )
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = trophy.rarity.label,
                                    color = Color(0xFF3E2723),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1
                                )
                            }
                            Text(
                                text = if (isOwned) "✅ Owned" else "🔒 Locked",
                                color = if (isOwned) Color(0xFF81C784) else Color.Gray,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}
