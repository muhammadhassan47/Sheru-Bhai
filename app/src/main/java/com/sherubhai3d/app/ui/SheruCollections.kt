package com.sherubhai3d.app.ui

import android.content.Context
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.sherubhai3d.app.R

/** Reward unlocked from the post-match Mystery Box. */
sealed interface MysteryUnlockReward {
    data class Car(val item: LuxuryGalleryItem) : MysteryUnlockReward
    data class House(val item: LuxuryGalleryItem) : MysteryUnlockReward
    data class BiddingItem(val item: BoliAuctionItem) : MysteryUnlockReward
}

/**
 * Which cars, houses, and bidding items are unlocked.
 * - Cars: ONLY the first car is visible initially; remaining cars unlock via Boli wins,
 *   the Daily Spinner, the Boli win mystery box, or the Daily Mystery Box.
 * - Houses: ONLY the first house (Sheru Mansion) is visible initially; remaining houses
 *   unlock via the same sources.
 * - Bidding items: the 3 starter items are open; the 4 high-rich items unlock via Boli / Daily Spinner.
 * Preserves legacy [KEY_UNLOCK_COUNT] alongside per-category sets so existing progress stays intact.
 */
object CollectionUnlockRepository {
    private const val PREFS = "sheru_collection_unlocks"
    private const val KEY_UNLOCK_COUNT = "unlock_count"
    private const val KEY_UNLOCKED_CARS = "unlocked_car_indices"
    private const val KEY_UNLOCKED_HOUSES = "unlocked_house_indices"
    private const val KEY_UNLOCKED_BIDDING = "unlocked_bidding_items"

    /** How many legacy sequential items (beyond the first car) were unlocked. */
    fun unlockCount(context: Context): Int {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getInt(KEY_UNLOCK_COUNT, 0)
    }

    /** Total cars + houses that can be unlocked beyond the starter ones. */
    val totalUnlockable: Int
        get() = (SheruCarCollection.size - 1) + (SheruHouseCollection.size - 1)

    fun isCarUnlocked(context: Context, index: Int): Boolean {
        if (index <= 0) return true
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (prefs.getInt(KEY_UNLOCK_COUNT, 0) >= index) return true
        val set = prefs.getStringSet(KEY_UNLOCKED_CARS, emptySet()) ?: emptySet()
        return index.toString() in set
    }

    fun isHouseUnlocked(context: Context, index: Int): Boolean {
        if (index <= 0) return true
        val carsToUnlockFirst = SheruCarCollection.size - 1
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (prefs.getInt(KEY_UNLOCK_COUNT, 0) >= carsToUnlockFirst + index + 1) return true
        val set = prefs.getStringSet(KEY_UNLOCKED_HOUSES, emptySet()) ?: emptySet()
        return index.toString() in set
    }

    fun isBiddingItemUnlocked(context: Context, item: BoliAuctionItem): Boolean {
        if (item.startsUnlocked) return true
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val set = prefs.getStringSet(KEY_UNLOCKED_BIDDING, emptySet()) ?: emptySet()
        return item.name in set
    }

    /** Unlocks a specific car by [index]. Returns true if newly unlocked. */
    fun unlockCar(context: Context, index: Int): Boolean {
        if (index !in SheruCarCollection.indices || isCarUnlocked(context, index)) return false
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val updated = (prefs.getStringSet(KEY_UNLOCKED_CARS, emptySet()) ?: emptySet()).toMutableSet()
        updated.add(index.toString())
        prefs.edit().putStringSet(KEY_UNLOCKED_CARS, updated).apply()
        return true
    }

    /** Unlocks a specific house/mansion by [index]. Returns true if newly unlocked. */
    fun unlockHouse(context: Context, index: Int): Boolean {
        if (index !in SheruHouseCollection.indices || isHouseUnlocked(context, index)) return false
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val updated = (prefs.getStringSet(KEY_UNLOCKED_HOUSES, emptySet()) ?: emptySet()).toMutableSet()
        updated.add(index.toString())
        prefs.edit().putStringSet(KEY_UNLOCKED_HOUSES, updated).apply()
        return true
    }

    /** Unlocks a specific bidding item. Returns true if newly unlocked. */
    fun unlockBiddingItem(context: Context, item: BoliAuctionItem): Boolean {
        if (isBiddingItemUnlocked(context, item)) return false
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val updated = (prefs.getStringSet(KEY_UNLOCKED_BIDDING, emptySet()) ?: emptySet()).toMutableSet()
        updated.add(item.name)
        prefs.edit().putStringSet(KEY_UNLOCKED_BIDDING, updated).apply()
        return true
    }

    /** Unlocks a random locked Car, House, or Bidding Item for the Mystery Box.
     *  Returns null when every Car, House, and Bidding Item is already unlocked. */
    fun unlockRandomReward(context: Context): MysteryUnlockReward? {
        val lockedCars = (1 until SheruCarCollection.size).filter { !isCarUnlocked(context, it) }
        val lockedHouses = (1 until SheruHouseCollection.size).filter { !isHouseUnlocked(context, it) }
        val lockedBidding = BoliAuctionItem.entries.filter { !isBiddingItemUnlocked(context, it) }

        val availableCategories = mutableListOf<String>()
        if (lockedCars.isNotEmpty()) availableCategories += "car"
        if (lockedHouses.isNotEmpty()) availableCategories += "house"
        if (lockedBidding.isNotEmpty()) availableCategories += "bidding"
        if (availableCategories.isEmpty()) return null

        return when (availableCategories.random()) {
            "car" -> {
                val idx = lockedCars.first()
                unlockCar(context, idx)
                MysteryUnlockReward.Car(SheruCarCollection[idx])
            }
            "house" -> {
                val idx = lockedHouses.first()
                unlockHouse(context, idx)
                MysteryUnlockReward.House(SheruHouseCollection[idx])
            }
            else -> {
                val item = lockedBidding.random()
                unlockBiddingItem(context, item)
                MysteryUnlockReward.BiddingItem(item)
            }
        }
    }

    /** Unlocks the NEXT locked car/house sequentially. Returns it, or null
     *  when all cars and houses are already unlocked. */
    fun unlockNext(context: Context): LuxuryGalleryItem? {
        val nextCarIdx = (1 until SheruCarCollection.size).firstOrNull { !isCarUnlocked(context, it) }
        if (nextCarIdx != null) {
            unlockCar(context, nextCarIdx)
            return SheruCarCollection[nextCarIdx]
        }
        val nextHouseIdx = (1 until SheruHouseCollection.size).firstOrNull { !isHouseUnlocked(context, it) }
        if (nextHouseIdx != null) {
            unlockHouse(context, nextHouseIdx)
            return SheruHouseCollection[nextHouseIdx]
        }
        return null
    }
}

data class LuxuryGalleryItem(
    val title: String,
    val subtitle: String,
    val priceTag: String,
    @DrawableRes val imageRes: Int? = null,
    /** Cloudinary photo URL (same images as the Shop); shown instead of [imageRes] when set. */
    val imageUrl: String? = null,
)

data class HomeMansionOption(
    val id: String,
    val title: String,
    @DrawableRes val imageRes: Int,
)

val HomeMansionBackgrounds = listOf(
    HomeMansionOption("classic", "Classic Mansion", R.drawable.mansion_bg),
    HomeMansionOption("royal_pool", "Royal Pool Palace", R.drawable.mansion_royal_pool),
    HomeMansionOption("fountain_hall", "Crystal Fountain Hall", R.drawable.mansion_fountain_hall),
    HomeMansionOption("double_staircase", "Grand Double Staircase", R.drawable.mansion_double_staircase),
    HomeMansionOption("futuristic_atrium", "Futuristic Atrium", R.drawable.mansion_futuristic_atrium),
)

/** Cloudinary photos shared with the Shop (same folders/ids as ShopScreen.kt). */
private const val GALLERY_CARS_IMG = "https://res.cloudinary.com/kuahntgq/image/upload/w_800/sheru_shop/cars/"
private const val GALLERY_HOMES_IMG = "https://res.cloudinary.com/kuahntgq/image/upload/w_800/sheru_shop/homes/"

val SheruCarCollection = listOf(
    LuxuryGalleryItem(
        title = "Hypercar Fleet Mansion",
        subtitle = "Seven custom hypercars and a private roof jet, beta!",
        priceTag = "$500 Billion",
        imageRes = R.drawable.car_hypercar_fleet,
    ),
    LuxuryGalleryItem(
        title = "Flying & Neon Hypercars",
        subtitle = "Why sit in traffic when your supercars can fly?",
        priceTag = "$2 Trillion",
        imageRes = R.drawable.car_flying_neon,
    ),
    LuxuryGalleryItem(
        title = "Skyline Poolside Supercars",
        subtitle = "Parked right beside my indoor waterfall foyer!",
        priceTag = "$850 Billion",
        imageRes = R.drawable.car_skyline_deck,
    ),
    // Shop cars (photos hosted on Cloudinary) — locked, unlockable from
    // Boli wins, the Daily Spinner, the Boli win mystery box, and the Daily Mystery Box.
    LuxuryGalleryItem(
        title = "Golden Boeing 747 Private Jet",
        subtitle = "Sheru's golden palace in the sky.",
        priceTag = "$200 Billion",
        imageUrl = "${GALLERY_CARS_IMG}cars_golden_747.webp",
    ),
    LuxuryGalleryItem(
        title = "Royal Luxury Train",
        subtitle = "A royal train with a throne carriage.",
        priceTag = "$300 Billion",
        imageUrl = "${GALLERY_CARS_IMG}cars_royal_train.webp",
    ),
    LuxuryGalleryItem(
        title = "Flying Car",
        subtitle = "Why drive when you can fly?",
        priceTag = "$25 Billion",
        imageUrl = "${GALLERY_CARS_IMG}cars_flying_car.webp",
    ),
    LuxuryGalleryItem(
        title = "Golden Armored 6x6 G-Wagon",
        subtitle = "Golden armor for the desert dunes.",
        priceTag = "$15 Billion",
        imageUrl = "${GALLERY_CARS_IMG}cars_golden_gwagon.webp",
    ),
    LuxuryGalleryItem(
        title = "Diamond Superbike",
        subtitle = "Covered in diamonds, faster than light.",
        priceTag = "$30 Billion",
        imageUrl = "${GALLERY_CARS_IMG}cars_diamond_bike.webp",
    ),
)

val SheruHouseCollection = listOf(
    LuxuryGalleryItem(
        title = "Private Sky Cinema",
        subtitle = "My personal space-theater inside the mansion, beta.",
        priceTag = "$300 Billion",
        imageRes = R.drawable.house_sky_cinema,
    ),
    LuxuryGalleryItem(
        title = "Cliffside Glass Dome",
        subtitle = "Dual helipads, glowing waterfalls, and city views!",
        priceTag = "$5 Trillion",
        imageRes = R.drawable.house_cliff_dome,
    ),
    LuxuryGalleryItem(
        title = "Neon Waterfall Atrium",
        subtitle = "Black-suit balcony over my private glowing lagoons.",
        priceTag = "$1.8 Trillion",
        imageRes = R.drawable.house_neon_atrium,
    ),
    LuxuryGalleryItem(
        title = "Cyber Skyline Penthouse",
        subtitle = "Golden spiral stairs overlooking the entire future city!",
        priceTag = "$9 Trillion",
        imageRes = R.drawable.house_cyber_penthouse,
    ),
    // Shop homes (photos hosted on Cloudinary) — locked, unlockable from
    // Boli wins, the Daily Spinner, the Boli win mystery box, and the Daily Mystery Box.
    LuxuryGalleryItem(
        title = "Skyscraper Tower Named After Sheru",
        subtitle = "A whole skyscraper with Sheru's name on it.",
        priceTag = "$200 Billion",
        imageUrl = "${GALLERY_HOMES_IMG}homes_sheru_tower.webp",
    ),
    LuxuryGalleryItem(
        title = "Giant Theme Park Called Sheru World",
        subtitle = "Sheru's own giant theme park.",
        priceTag = "$300 Billion",
        imageUrl = "${GALLERY_HOMES_IMG}homes_sheru_world.webp",
    ),
    LuxuryGalleryItem(
        title = "Sky Mansion Above the Clouds",
        subtitle = "A mansion floating above the clouds.",
        priceTag = "$90 Billion",
        imageUrl = "${GALLERY_HOMES_IMG}homes_sky_mansion.webp",
    ),
    LuxuryGalleryItem(
        title = "Private Tropical Island with a Villa",
        subtitle = "A private island with a villa and a yacht.",
        priceTag = "$70 Billion",
        imageUrl = "${GALLERY_HOMES_IMG}homes_tropical_island.webp",
    ),
    LuxuryGalleryItem(
        title = "Snow Castle with a Heated Gold Pool",
        subtitle = "A snow castle with a heated gold pool.",
        priceTag = "$22 Billion",
        imageUrl = "${GALLERY_HOMES_IMG}homes_snow_castle.webp",
    ),
)

/**
 * Full-screen luxury interior ballroom inside Sheru's palace for the Dances screen.
 * Visually distinct from Home backgrounds with marble pillars, arched night windows,
 * a crystal chandelier spotlight, and a royal velvet dance carpet.
 */
@Composable
fun DanceInteriorBackground(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height

        drawRect(
            brush = Brush.verticalGradient(
                listOf(
                    Color(0xFF1A0E24),
                    Color(0xFF2D1635),
                    Color(0xFF3E1F2B),
                    Color(0xFF1E1418),
                )
            )
        )

        val winW = w * 0.28f
        val winH = h * 0.44f
        val winY = h * 0.14f
        listOf(w * 0.19f, w * 0.81f).forEach { cx ->
            val left = cx - winW / 2f
            drawRoundRect(
                color = Color(0xFFD4AF37).copy(alpha = 0.72f),
                topLeft = Offset(left - 5f, winY - 5f),
                size = Size(winW + 10f, winH + 10f),
                cornerRadius = CornerRadius(winW * 0.5f, winW * 0.5f)
            )
            drawRoundRect(
                brush = Brush.verticalGradient(
                    listOf(Color(0xFF071128), Color(0xFF10244A), Color(0xFF1E325C))
                ),
                topLeft = Offset(left, winY),
                size = Size(winW, winH),
                cornerRadius = CornerRadius(winW * 0.48f, winW * 0.48f)
            )
            for (b in 0..4) {
                val bx = left + winW * (0.08f + b * 0.18f)
                val bh = winH * (0.18f + ((b * 3) % 4) * 0.06f)
                val by = winY + winH - bh
                drawRect(
                    color = Color(0xFF060B18),
                    topLeft = Offset(bx, by),
                    size = Size(winW * 0.14f, bh)
                )
            }
            for (s in 0..6) {
                val sx = left + winW * (0.15f + (s * 0.12f) % 0.75f)
                val sy = winY + winH * (0.12f + (s * 0.11f) % 0.45f)
                drawCircle(Color(0xFFFFF59D).copy(alpha = 0.8f), 2.5f, Offset(sx, sy))
            }
        }

        // Marble palace pillars flanking the stage
        val pillarW = w * 0.065f
        listOf(w * 0.04f, w * 0.36f, w * 0.64f - pillarW, w * 0.96f - pillarW).forEach { px ->
            drawRect(
                brush = Brush.horizontalGradient(
                    listOf(Color(0xFF4B3740), Color(0xFF8D6E63), Color(0xFF3E2B33))
                ),
                topLeft = Offset(px, h * 0.06f),
                size = Size(pillarW, h * 0.64f)
            )
            drawRect(
                color = Color(0xFFFFD54F).copy(alpha = 0.85f),
                topLeft = Offset(px - 4f, h * 0.055f),
                size = Size(pillarW + 8f, 10f)
            )
            drawRect(
                color = Color(0xFFFFD54F).copy(alpha = 0.85f),
                topLeft = Offset(px - 4f, h * 0.695f),
                size = Size(pillarW + 8f, 12f)
            )
        }

        // Warm chandelier glow overhead
        drawCircle(
            brush = Brush.radialGradient(
                listOf(
                    Color(0xFFFFE082).copy(alpha = 0.42f),
                    Color(0xFFFFB300).copy(alpha = 0.14f),
                    Color.Transparent
                ),
                center = Offset(w * 0.5f, h * 0.10f),
                radius = w * 0.55f
            ),
            radius = w * 0.55f,
            center = Offset(w * 0.5f, h * 0.10f)
        )
        // Chandelier silhouette
        drawLine(
            color = Color(0xFFFFD54F),
            start = Offset(w * 0.5f, 0f),
            end = Offset(w * 0.5f, h * 0.08f),
            strokeWidth = 4f
        )
        drawOval(
            color = Color(0xFFFFE082),
            topLeft = Offset(w * 0.41f, h * 0.065f),
            size = Size(w * 0.18f, h * 0.045f)
        )

        // Stage floor
        val floorY = h * 0.70f
        drawRect(
            brush = Brush.verticalGradient(
                listOf(Color(0xFF3E2723), Color(0xFF231512), Color(0xFF140B09))
            ),
            topLeft = Offset(0f, floorY),
            size = Size(w, h - floorY)
        )
        drawLine(
            color = Color(0xFFFFD54F).copy(alpha = 0.55f),
            start = Offset(0f, floorY),
            end = Offset(w, floorY),
            strokeWidth = 4f
        )
        drawOval(
            color = Color(0xFFFFD54F).copy(alpha = 0.7f),
            topLeft = Offset(w * 0.14f, h * 0.71f),
            size = Size(w * 0.72f, h * 0.18f)
        )
        drawOval(
            brush = Brush.radialGradient(
                listOf(Color(0xFF9C1628), Color(0xFF5D0B18)),
                center = Offset(w * 0.5f, h * 0.80f),
                radius = w * 0.36f
            ),
            topLeft = Offset(w * 0.16f, h * 0.716f),
            size = Size(w * 0.68f, h * 0.168f)
        )
    }
}

/**
 * Renders a luxury car or house photo overlaid with its billionaire price tag.
 * Cloudinary photos ([LuxuryGalleryItem.imageUrl]) load via Coil; older items
 * use their local drawable ([LuxuryGalleryItem.imageRes]).
 */
@Composable
fun LuxuryGalleryArtwork(
    item: LuxuryGalleryItem,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier) {
        when {
            item.imageUrl != null -> AsyncImage(
                model = item.imageUrl,
                contentDescription = item.title,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                placeholder = ColorPainter(Color(0xFF2A1F14)),
                error = ColorPainter(Color(0xFF2A1F14)),
            )
            item.imageRes != null -> Image(
                painter = painterResource(item.imageRes),
                contentDescription = item.title,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
            else -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF2A1F14))
            )
        }

        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(10.dp)
                .background(Color(0xFFFFD54F), RoundedCornerShape(12.dp))
                .padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            Text(
                text = item.priceTag,
                color = Color(0xFF4E342E),
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}
