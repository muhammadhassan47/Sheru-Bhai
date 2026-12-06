package com.talkingleo.app.ui

import android.content.Context
import android.content.res.AssetFileDescriptor
import android.media.MediaPlayer
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.talkingleo.app.R
import com.talkingleo.app.audio.SoundEffects
import kotlinx.coroutines.delay

/** Shop categories. "All" is the unfiltered view, not a real category. */
val ShopCategories = listOf(
    "All",
    "Sea and Ocean",
    "Cars, Jets and Land Vehicles",
    "Out of This World",
    "Treasures and Luxury",
    "Homes and Places",
)

private fun categoryEmoji(category: String): String = when (category) {
    "Sea and Ocean" -> "🌊"
    "Cars, Jets and Land Vehicles" -> "🏎️"
    "Out of This World" -> "🚀"
    "Treasures and Luxury" -> "👑"
    "Homes and Places" -> "🏰"
    else -> "🛍️"
}

/**
 * One thing Sheru can buy in his shop. Prices are in coins (Long — the big
 * ones cost trillions). An item shows either a Cloudinary photo
 * ([imageUrl], loaded and cached by Coil) or a built-in drawable
 * ([imageRes]). [category] is one of [ShopCategories] minus "All".
 */
data class ShopItem(
    val id: String,
    val name: String,
    val price: Long,
    val description: String,
    @DrawableRes val imageRes: Int? = null,
    val imageUrl: String? = null,
    val category: String,
)

/** Cloudinary images for the Sea and Ocean collection (folder sheru_shop/sea). */
private const val SEA_IMG = "https://res.cloudinary.com/kuahntgq/image/upload/w_800/sheru_shop/sea/"

/** Cloudinary images for the Cars, Jets and Land Vehicles collection (folder sheru_shop/cars). */
private const val CARS_IMG = "https://res.cloudinary.com/kuahntgq/image/upload/w_800/sheru_shop/cars/"

/** Cloudinary images for the Homes and Places collection (folder sheru_shop/homes). */
private const val HOMES_IMG = "https://res.cloudinary.com/kuahntgq/image/upload/w_800/sheru_shop/homes/"

/** Cloudinary images for the Treasures and Luxury collection (folder sheru_shop/treasures). */
private const val TREASURES_IMG = "https://res.cloudinary.com/kuahntgq/image/upload/w_800/sheru_shop/treasures/"

/** Cloudinary images for the Out of This World collection (folder sheru_shop/space). */
private const val SPACE_IMG = "https://res.cloudinary.com/kuahntgq/image/upload/w_800/sheru_shop/space/"

/** Sheru's luxury shop: everyday luxuries, the Billionaire Collection, and the Sea and Ocean collection. */
val ShopItems = listOf(
    ShopItem("vault_key", "Magic Vault Key", 100, "The key to Sheru's secret vault.", R.drawable.gi_key, category = "Treasures and Luxury"),
    ShopItem("champ_medal", "Champion Medal", 300, "For the greatest bidder alive.", R.drawable.trophy_medal, category = "Treasures and Luxury"),
    ShopItem("coin_stacks", "Coin Stacks", 400, "Stacks on stacks of gold coins.", R.drawable.treasure_coin_stacks, category = "Treasures and Luxury"),
    ShopItem("gold_chain", "Royal Gold Chain", 500, "Sheru's signature 24K gold chain.", R.drawable.treasure_gold_bar, category = "Treasures and Luxury"),
    ShopItem("money_bag", "Money Bag", 600, "A bag of Billion Trillion dollars.", R.drawable.treasure_money_bag, category = "Treasures and Luxury"),
    ShopItem("gem_pouch", "Gem Pouch", 700, "A pouch full of shiny gems.", R.drawable.treasure_gem_pouch, category = "Treasures and Luxury"),
    ShopItem("cash_stack", "Cash Stack", 800, "Cold hard cash, Sheru style.", R.drawable.treasure_cash, category = "Treasures and Luxury"),
    ShopItem("jewellery_box", "Jewellery Box", 900, "Sheru's secret jewellery stash.", R.drawable.treasure_jewellery_box, category = "Treasures and Luxury"),
    ShopItem("gold_cup", "Gold Cup Trophy", 1000, "A champion's golden cup.", R.drawable.trophy_gold_cup, category = "Treasures and Luxury"),
    ShopItem("crystal", "Crystal Trophy", 1100, "A crystal that shines like Sheru's wins.", R.drawable.trophy_crystal, category = "Treasures and Luxury"),
    ShopItem("ruby_ring", "Ruby Ring", 1200, "A ruby ring fit for a billionaire lion.", R.drawable.treasure_ruby_ring, category = "Treasures and Luxury"),
    ShopItem("guitar", "Royal Guitar", 1300, "Sheru's golden guitar for victory songs.", R.drawable.gi_guitar, category = "Treasures and Luxury"),
    ShopItem("sceptre", "Royal Sceptre", 1500, "Rule the arena in style.", R.drawable.treasure_sceptre, category = "Treasures and Luxury"),
    ShopItem("shield", "Golden Shield", 1600, "A shield no bid can break.", R.drawable.gi_shield, category = "Treasures and Luxury"),
    ShopItem("royal_orb", "Royal Orb", 1800, "A glowing orb of pure billionaire energy.", R.drawable.treasure_royal_orb, category = "Treasures and Luxury"),
    ShopItem("gold_watch", "Golden Watch", 2000, "A golden watch that never misses a bid.", R.drawable.gi_watch, category = "Treasures and Luxury"),
    ShopItem("race_car", "Racing Car Model", 2200, "A tiny race car for the garage shelf.", R.drawable.gi_race_car, category = "Treasures and Luxury"),
    ShopItem("gold_lion", "Golden Lion Statue", 2500, "A golden lion, just like Sheru.", R.drawable.gi_lion, category = "Treasures and Luxury"),
    ShopItem("jet_model", "Private Jet Model", 2800, "Sheru's 24K jet, in miniature.", R.drawable.gi_jet, category = "Treasures and Luxury"),
    ShopItem("diamond_crown", "Diamond Crown", 3000, "The crown of the Billion Trillion king.", R.drawable.boli_item_diamond_crown, category = "Treasures and Luxury"),
    // Billionaire Collection — the most expensive things in the world.
    ShopItem("mars", "Planet Mars", 5_000_000_000_000L, "Sheru owns the whole red planet.", R.drawable.arena_mars, category = "Out of This World"),
    ShopItem("pyramids", "Great Pyramids", 2_000_000_000_000L, "The Pyramids of Giza, now Sheru's backyard.", R.drawable.trophy_column, category = "Treasures and Luxury"),
    ShopItem("aliens", "Alien Friends", 1_000_000_000_000L, "Real aliens, here to play Boli with Sheru.", R.drawable.gi_dragon, category = "Out of This World"),
    ShopItem("treasure_collection", "Royal Treasure Collection", 900_000_000_000L, "Every treasure in the world, in one chest.", R.drawable.gi_chest, category = "Treasures and Luxury"),
    ShopItem("private_island", "Private Island", 800_000_000_000L, "Sheru's own private island paradise.", R.drawable.gi_island, category = "Treasures and Luxury"),
    ShopItem("diamond_throne", "Diamond Throne", 500_000_000_000L, "Sit like the Billion Trillion king.", R.drawable.boli_item_diamond_throne, category = "Treasures and Luxury"),
    ShopItem("emerald_scepter", "Emerald Scepter", 300_000_000_000L, "A scepter of pure emerald power.", R.drawable.boli_item_emerald_scepter, category = "Treasures and Luxury"),
    ShopItem("golden_lion_24k", "24K Golden Lion", 100_000_000_000L, "A life-size lion of solid gold.", R.drawable.boli_item_golden_lion, category = "Treasures and Luxury"),
    ShopItem("f35", "F-35 Fighter Jet", 80_000_000_000L, "The fastest jet in the sky, Sheru's ride.", R.drawable.boli_item_golden_jet, category = "Cars, Jets and Land Vehicles"),
    ShopItem("private_jet", "Private Jet", 50_000_000_000L, "Sheru's private jet for world tours.", R.drawable.gi_jet, category = "Cars, Jets and Land Vehicles"),
    ShopItem("satellite", "Satellite", 25_000_000_000L, "Sheru's own satellite watching over Earth.", R.drawable.gi_rocket, category = "Out of This World"),
    ShopItem("f1_car", "F1 Race Car", 15_000_000_000L, "A championship F1 car for Sheru's garage.", R.drawable.gi_race_car, category = "Cars, Jets and Land Vehicles"),
    ShopItem("golden_tank", "Golden Tank", 10_000_000_000L, "A golden tank, because Sheru can.", R.drawable.gi_shield, category = "Cars, Jets and Land Vehicles"),
    ShopItem("mansion", "Sheru's Mansion", 5_000_000_000L, "A mansion bigger than a palace.", R.drawable.house_cyber_penthouse, category = "Homes and Places"),
    ShopItem("submarine", "Submarine", 3_500_000_000L, "Dive deep in Sheru's futuristic submarine.", R.drawable.arena_futuristic, category = "Sea and Ocean"),
    ShopItem("penthouse", "Richest Penthouse", 2_500_000_000L, "The top floor of the tallest tower.", R.drawable.house_neon_atrium, category = "Homes and Places"),
    ShopItem("cruise_ship", "Cruise Ship", 2_000_000_000L, "A floating palace on the sea.", R.drawable.gi_anchor, category = "Sea and Ocean"),
    ShopItem("cliff_house", "Cliff Dome House", 1_500_000_000L, "A glass dome house on the cliff edge.", R.drawable.house_cliff_dome, category = "Homes and Places"),
    ShopItem("yacht", "Luxury Yacht", 1_200_000_000L, "A yacht fit for a billionaire lion.", R.drawable.gi_star_swirl, category = "Sea and Ocean"),
    ShopItem("luxury_house", "Luxury House", 500_000_000L, "A luxury house with everything.", R.drawable.house_sky_cinema, category = "Homes and Places"),
    ShopItem("bmw_635", "BMW 635", 150_000_000L, "A classic BMW 635, Sheru's favourite coupe.", R.drawable.car_skyline_deck, category = "Cars, Jets and Land Vehicles"),
    // Sea and Ocean — photos hosted on Cloudinary (folder sheru_shop/sea).
    ShopItem("sea_mega_yacht", "Mega Yacht with a Helipad", 4_000_000_000L, "A mega yacht with its own helipad.", imageUrl = "${SEA_IMG}sea_mega_yacht.webp", category = "Sea and Ocean"),
    ShopItem("sea_cruise_ship_golden", "Private Cruise Ship with a Golden Deck", 12_000_000_000L, "A cruise ship with a golden deck.", imageUrl = "${SEA_IMG}sea_cruise_ship_golden.webp", category = "Sea and Ocean"),
    ShopItem("sea_submarine", "Glass-Dome Luxury Submarine", 900_000_000L, "A luxury submarine with a glass dome.", imageUrl = "${SEA_IMG}sea_submarine.webp", category = "Sea and Ocean"),
    ShopItem("sea_floating_palace", "Floating Palace on the Ocean", 30_000_000_000L, "A floating palace on the open ocean.", imageUrl = "${SEA_IMG}sea_floating_palace.webp", category = "Sea and Ocean"),
    ShopItem("sea_speedboat", "Speedboat with Gold Engines", 120_000_000L, "A speedboat with gold engines.", imageUrl = "${SEA_IMG}sea_speedboat_gold.webp", category = "Sea and Ocean"),
    ShopItem("sea_pirate_galleon", "Pirate-Style Golden Galleon Ship", 2_000_000_000L, "A golden pirate galleon, Sheru's flagship.", imageUrl = "${SEA_IMG}sea_pirate_galleon.webp", category = "Sea and Ocean"),
    ShopItem("sea_floating_island", "Private Floating Island Resort", 60_000_000_000L, "Sheru's own floating island resort.", imageUrl = "${SEA_IMG}sea_floating_island.webp", category = "Sea and Ocean"),
    ShopItem("sea_ice_breaker", "Luxury Ice-Breaker Yacht for the Arctic", 6_000_000_000L, "An ice-breaker yacht for the Arctic.", imageUrl = "${SEA_IMG}sea_ice_breaker.webp", category = "Sea and Ocean"),
    ShopItem("sea_underwater_hotel", "Underwater Glass Hotel", 8_000_000_000L, "A glass hotel under the sea.", imageUrl = "${SEA_IMG}sea_underwater_hotel.webp", category = "Sea and Ocean"),
    ShopItem("sea_dragon_boat", "Giant Sea-Dragon Boat with a Throne on Deck", 25_000_000_000L, "A giant sea-dragon boat with a throne on deck.", imageUrl = "${SEA_IMG}sea_dragon_boat.webp", category = "Sea and Ocean"),
    // Cars, Jets and Land Vehicles — photos hosted on Cloudinary (folder sheru_shop/cars).
    ShopItem("cars_golden_747", "Golden Boeing 747 Private Jet", 2_000_000_000L, "A golden Boeing 747, Sheru's private palace in the sky.", imageUrl = "${CARS_IMG}cars_golden_747.webp", category = "Cars, Jets and Land Vehicles"),
    ShopItem("cars_helicopter", "Luxury Helicopter", 80_000_000L, "A black and gold luxury helicopter for mountain getaways.", imageUrl = "${CARS_IMG}cars_helicopter.webp", category = "Cars, Jets and Land Vehicles"),
    ShopItem("cars_flying_car", "Flying Car", 25_000_000L, "A flying car that soars over the city.", imageUrl = "${CARS_IMG}cars_flying_car.webp", category = "Cars, Jets and Land Vehicles"),
    ShopItem("cars_golden_gwagon", "Golden Armored 6x6 G-Wagon", 15_000_000L, "A golden armored 6x6 G-Wagon, built for the desert.", imageUrl = "${CARS_IMG}cars_golden_gwagon.webp", category = "Cars, Jets and Land Vehicles"),
    ShopItem("cars_pool_limo", "Armored Limo with a Swimming Pool", 40_000_000L, "An armored limo with a swimming pool inside.", imageUrl = "${CARS_IMG}cars_pool_limo.webp", category = "Cars, Jets and Land Vehicles"),
    ShopItem("cars_diamond_bike", "Diamond Superbike", 30_000_000L, "A superbike covered in diamonds.", imageUrl = "${CARS_IMG}cars_diamond_bike.webp", category = "Cars, Jets and Land Vehicles"),
    ShopItem("cars_monster_truck", "Golden Monster Truck", 12_000_000L, "A golden monster truck, the Aurum Gladiator.", imageUrl = "${CARS_IMG}cars_monster_truck.webp", category = "Cars, Jets and Land Vehicles"),
    ShopItem("cars_royal_train", "Royal Luxury Train", 3_000_000_000L, "A royal luxury train with a throne carriage.", imageUrl = "${CARS_IMG}cars_royal_train.webp", category = "Cars, Jets and Land Vehicles"),
    ShopItem("cars_supersonic_jet", "Supersonic Private Jet", 500_000_000L, "A supersonic private jet, faster than sound.", imageUrl = "${CARS_IMG}cars_supersonic_jet.webp", category = "Cars, Jets and Land Vehicles"),
    ShopItem("cars_hover_bike", "Futuristic Hover Bike", 8_000_000L, "A futuristic hover bike for the coastal road.", imageUrl = "${CARS_IMG}cars_hover_bike.webp", category = "Cars, Jets and Land Vehicles"),
    // Homes and Places — photos hosted on Cloudinary (folder sheru_shop/homes).
    ShopItem("homes_tropical_island", "Private Tropical Island with a Villa", 70_000_000_000L, "A private tropical island with a villa.", imageUrl = "${HOMES_IMG}homes_tropical_island.webp", category = "Homes and Places"),
    ShopItem("homes_mountain_castle", "Castle on a Mountain", 40_000_000_000L, "A castle on top of a mountain.", imageUrl = "${HOMES_IMG}homes_mountain_castle.webp", category = "Homes and Places"),
    ShopItem("homes_sheru_tower", "Skyscraper Tower Named After Sheru", 200_000_000_000L, "A skyscraper tower named after Sheru.", imageUrl = "${HOMES_IMG}homes_sheru_tower.webp", category = "Homes and Places"),
    ShopItem("homes_casino_palace", "Private Casino Palace", 45_000_000_000L, "A private casino palace.", imageUrl = "${HOMES_IMG}homes_casino_palace.webp", category = "Homes and Places"),
    ShopItem("homes_sky_mansion", "Sky Mansion Above the Clouds", 90_000_000_000L, "A sky mansion floating above the clouds.", imageUrl = "${HOMES_IMG}homes_sky_mansion.webp", category = "Homes and Places"),
    ShopItem("homes_desert_palace", "Golden Desert Palace", 55_000_000_000L, "A golden palace in the desert.", imageUrl = "${HOMES_IMG}homes_desert_palace.webp", category = "Homes and Places"),
    ShopItem("homes_jungle_fortress", "Secret Jungle Fortress", 18_000_000_000L, "A secret fortress hidden in the jungle.", imageUrl = "${HOMES_IMG}homes_jungle_fortress.webp", category = "Homes and Places"),
    ShopItem("homes_snow_castle", "Snow Castle with a Heated Gold Pool", 22_000_000_000L, "A snow castle with a heated gold pool.", imageUrl = "${HOMES_IMG}homes_snow_castle.webp", category = "Homes and Places"),
    ShopItem("homes_sheru_world", "Giant Theme Park Called Sheru World", 300_000_000_000L, "A giant theme park called Sheru World.", imageUrl = "${HOMES_IMG}homes_sheru_world.webp", category = "Homes and Places"),
    // Treasures and Luxury — photos hosted on Cloudinary (folder sheru_shop/treasures).
    ShopItem("treasures_diamond_crown", "Giant Diamond Crown", 60_000_000_000L, "A giant diamond crown.", imageUrl = "${TREASURES_IMG}treasures_diamond_crown.webp", category = "Treasures and Luxury"),
    ShopItem("treasures_gold_lion", "Gold Lion Statue, 20 Feet Tall", 25_000_000_000L, "A gold lion statue, 20 feet tall.", imageUrl = "${TREASURES_IMG}treasures_gold_lion.webp", category = "Treasures and Luxury"),
    ShopItem("treasures_gold_room", "Room Full of Gold Bars", 100_000_000_000L, "A whole room full of gold bars.", imageUrl = "${TREASURES_IMG}treasures_gold_room.webp", category = "Treasures and Luxury"),
    ShopItem("treasures_blue_necklace", "Rare Blue Diamond Necklace", 9_000_000_000L, "A rare blue diamond necklace.", imageUrl = "${TREASURES_IMG}treasures_blue_necklace.webp", category = "Treasures and Luxury"),
    ShopItem("treasures_gold_throne", "Giant Gold Throne", 11_000_000_000L, "A giant gold throne.", imageUrl = "${TREASURES_IMG}treasures_gold_throne.webp", category = "Treasures and Luxury"),
    ShopItem("treasures_diamond_watch", "Golden Watch with 500 Diamonds", 700_000_000L, "A golden watch with 500 diamonds.", imageUrl = "${TREASURES_IMG}treasures_diamond_watch.webp", category = "Treasures and Luxury"),
    ShopItem("treasures_pirate_chest", "Chest of Ancient Pirate Treasure", 5_000_000_000L, "A chest of ancient pirate treasure.", imageUrl = "${TREASURES_IMG}treasures_pirate_chest.webp", category = "Treasures and Luxury"),
    ShopItem("treasures_giant_ruby", "Rare Ruby the Size of a Football", 14_000_000_000L, "A rare ruby the size of a football.", imageUrl = "${TREASURES_IMG}treasures_giant_ruby.webp", category = "Treasures and Luxury"),
    ShopItem("treasures_royal_sword", "Royal Sword with a Jewelled Handle", 2_000_000_000L, "A royal sword with a jewelled handle.", imageUrl = "${TREASURES_IMG}treasures_royal_sword.webp", category = "Treasures and Luxury"),
    // Out of This World — photos hosted on Cloudinary (folder sheru_shop/space).
    ShopItem("space_rocket", "Private Rocket Ship", 8_000_000_000L, "Sheru's own private rocket ship.", imageUrl = "${SPACE_IMG}space_rocket.webp", category = "Out of This World"),
    ShopItem("space_moon_dome", "Glass Dome House on the Moon", 15_000_000_000L, "A glass dome house on the Moon.", imageUrl = "${SPACE_IMG}space_moon_dome.webp", category = "Out of This World"),
    ShopItem("space_lion_ufo", "Golden Lion UFO", 20_000_000_000L, "A golden UFO with a lion's face.", imageUrl = "${SPACE_IMG}space_lion_ufo.webp", category = "Out of This World"),
    ShopItem("space_planet", "A Whole Planet with Rings", 8_000_000_000_000L, "A whole planet with golden rings.", imageUrl = "${SPACE_IMG}space_planet.webp", category = "Out of This World"),
    ShopItem("space_time_machine", "Time Machine", 1_000_000_000_000L, "A machine that travels through time.", imageUrl = "${SPACE_IMG}space_time_machine.webp", category = "Out of This World"),
    ShopItem("space_cloud_castle", "Castle in the Clouds", 50_000_000_000L, "A castle floating in the clouds.", imageUrl = "${SPACE_IMG}space_cloud_castle.webp", category = "Out of This World"),
    ShopItem("space_robot_lion", "Giant Robot Lion", 5_000_000_000L, "A giant robot lion that guards Sheru.", imageUrl = "${SPACE_IMG}space_robot_lion.webp", category = "Out of This World"),
    ShopItem("space_portal", "Magic Teleport Portal", 500_000_000_000L, "A magic portal to anywhere on Earth.", imageUrl = "${SPACE_IMG}space_portal.webp", category = "Out of This World"),
    ShopItem("space_baby_dragon", "Baby Dragon Pet", 2_000_000_000L, "A cute baby dragon that breathes fire.", imageUrl = "${SPACE_IMG}space_baby_dragon.webp", category = "Out of This World"),
    ShopItem("space_star", "Your Own Star", 3_000_000_000_000L, "A real star in space, named after Sheru.", imageUrl = "${SPACE_IMG}space_star.webp", category = "Out of This World"),
)

/**
 * Shop persistence: how many of each item Sheru owns, which items are liked,
 * and Sheru's net worth. Net worth starts at 10 Trillion. There is no coins
 * balance and no "not enough money" — Sheru can always buy; if a purchase
 * spends the last of it, the fortune refills and DOUBLES 30 seconds later.
 */
object ShopRepository {
    private const val PREFS = "sheru_shop"
    private const val KEY_NET_WORTH = "net_worth"
    private const val KEY_NET_WORTH_CAP = "net_worth_cap"
    private const val KEY_REFILL_AT = "refill_at_millis"
    private const val KEY_TOTAL_SPENT = "total_spent"
    private const val KEY_LIKED = "liked_ids"
    const val START_NET_WORTH: Long = 10_000_000_000_000L
    const val REFILL_DELAY_MILLIS: Long = 30_000L

    /** First run of this version: everybody starts fresh at 10 Trillion. */
    private fun ensureStarted(context: Context) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (!prefs.contains(KEY_NET_WORTH_CAP)) {
            prefs.edit()
                .putLong(KEY_NET_WORTH_CAP, START_NET_WORTH)
                .putLong(KEY_NET_WORTH, START_NET_WORTH)
                .putLong(KEY_REFILL_AT, 0L)
                .apply()
        }
    }

    fun netWorthCap(context: Context): Long {
        ensureStarted(context)
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getLong(KEY_NET_WORTH_CAP, START_NET_WORTH)
    }

    fun netWorth(context: Context): Long {
        ensureStarted(context)
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getLong(KEY_NET_WORTH, START_NET_WORTH)
    }

    fun totalSpent(context: Context): Long {
        ensureStarted(context)
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getLong(KEY_TOTAL_SPENT, 0L)
    }

    fun refillAtMillis(context: Context): Long {
        ensureStarted(context)
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getLong(KEY_REFILL_AT, 0L)
    }

    /** Buys something: net worth drops by the price (never below 0). Spending
     *  the last of it starts the 30-second refill that doubles the fortune. */
    fun recordPurchase(context: Context, price: Long) {
        ensureStarted(context)
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val current = netWorth(context)
        val after = (current - price).coerceAtLeast(0L)
        val refillAt = if (after == 0L && refillAtMillis(context) == 0L) {
            System.currentTimeMillis() + REFILL_DELAY_MILLIS
        } else {
            refillAtMillis(context)
        }
        prefs.edit()
            .putLong(KEY_NET_WORTH, after)
            .putLong(KEY_TOTAL_SPENT, totalSpent(context) + price)
            .putLong(KEY_REFILL_AT, refillAt)
            .apply()
    }

    /** If the 30-second refill is due, doubles the fortune. Returns the new
     *  (cap, net worth), or null when no refill is due. */
    fun refillIfDue(context: Context): Pair<Long, Long>? {
        ensureStarted(context)
        val refillAt = refillAtMillis(context)
        if (refillAt == 0L || System.currentTimeMillis() < refillAt) return null
        val newCap = netWorthCap(context) * 2
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putLong(KEY_NET_WORTH_CAP, newCap)
            .putLong(KEY_NET_WORTH, newCap)
            .putLong(KEY_REFILL_AT, 0L)
            .apply()
        return newCap to newCap
    }

    fun ownedCount(context: Context, id: String): Int =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt("owned_$id", 0)

    fun addOwned(context: Context, id: String) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        prefs.edit().putInt("owned_$id", ownedCount(context, id) + 1).apply()
    }

    fun likedIds(context: Context): Set<String> =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getStringSet(KEY_LIKED, emptySet()) ?: emptySet()

    /** Toggles a like. Returns true if the item is liked now. */
    fun toggleLiked(context: Context, id: String): Boolean {
        val liked = likedIds(context).toMutableSet()
        val nowLiked = if (id in liked) {
            liked.remove(id)
            false
        } else {
            liked.add(id)
            true
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putStringSet(KEY_LIKED, liked).apply()
        return nowLiked
    }
}

private fun formatNumber(value: Long): String = "%,d".format(value)

/** Short price for cards: 5T, 80B, 3.5B, 150M, 500. */
private fun formatShortPrice(price: Long): String {
    fun trim(value: Double, suffix: String): String {
        val whole = value.toLong()
        return if (value == whole.toDouble()) "$whole$suffix"
        else "%.1f%s".format(value, suffix)
    }
    return when {
        price >= 1_000_000_000_000L -> trim(price / 1_000_000_000_000.0, "T")
        price >= 1_000_000_000L -> trim(price / 1_000_000_000.0, "B")
        price >= 1_000_000L -> trim(price / 1_000_000.0, "M")
        price >= 1_000L -> trim(price / 1_000.0, "K")
        else -> price.toString()
    }
}

/** An item's picture: a Cloudinary photo when it has a URL, else the built-in drawable. */
@Composable
private fun ShopItemImage(
    item: ShopItem,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
) {
    val url = item.imageUrl
    if (url != null) {
        AsyncImage(
            model = url,
            contentDescription = item.name,
            modifier = modifier,
            contentScale = contentScale,
            placeholder = painterResource(R.drawable.gi_chest),
            error = painterResource(R.drawable.gi_chest),
        )
    } else if (item.imageRes != null) {
        Image(
            painter = painterResource(item.imageRes),
            contentDescription = item.name,
            modifier = modifier,
            contentScale = contentScale,
        )
    }
}

/**
 * Sheru's Shop, redesigned: category chips on top, a featured slider of the
 * chosen category's most expensive items, then the category's items in a
 * grid. Every card has a 1-click Buy — one tap, ka-ching, and the net worth
 * counts down. Sheru never runs out of money: spend it all and the fortune
 * doubles after 30 seconds.
 */
@Composable
fun ShopScreen(
    sfxVolume: Float = 1.0f,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val soundEffects = remember { SoundEffects() }
    var netWorth by remember { mutableLongStateOf(ShopRepository.netWorth(context)) }
    var cap by remember { mutableLongStateOf(ShopRepository.netWorthCap(context)) }
    var totalSpent by remember { mutableLongStateOf(ShopRepository.totalSpent(context)) }
    var liked by remember { mutableStateOf(ShopRepository.likedIds(context)) }
    var ownedMap by remember {
        mutableStateOf(ShopItems.associate { it.id to ShopRepository.ownedCount(context, it.id) })
    }
    var detailItem by remember { mutableStateOf<ShopItem?>(null) }
    var notice by remember { mutableStateOf<String?>(null) }
    var refillSecondsLeft by remember { mutableStateOf(0) }
    var kachingPlayer by remember { mutableStateOf<MediaPlayer?>(null) }
    var selectedCategory by remember { mutableStateOf("All") }

    // The net worth number counts down with an animation after every purchase.
    // A plain step animation in Longs: Compose has no Long value animation
    // that keeps 10-trillion values exact, so the number counts down itself.
    var displayedNetWorth by remember { mutableLongStateOf(netWorth) }
    LaunchedEffect(netWorth) {
        val start = displayedNetWorth
        val end = netWorth
        if (start != end) {
            val steps = 24
            for (i in 1..steps) {
                displayedNetWorth = start + (end - start) * i / steps
                delay(700L / steps)
            }
            displayedNetWorth = end
        }
    }
    val animatedBar by animateFloatAsState(
        targetValue = if (cap > 0) (netWorth.toDouble() / cap).toFloat() else 0f,
        animationSpec = tween(700),
        label = "netWorthBar"
    )

    LaunchedEffect(sfxVolume) {
        soundEffects.sfxVolume = sfxVolume
    }
    DisposableEffect(Unit) {
        onDispose {
            soundEffects.release()
            try { kachingPlayer?.release() } catch (_: Exception) { }
            kachingPlayer = null
        }
    }

    // Counts down the 30-second fortune refill and doubles it when due.
    LaunchedEffect(netWorth) {
        while (true) {
            val refillAt = ShopRepository.refillAtMillis(context)
            if (refillAt <= 0L) {
                refillSecondsLeft = 0
                break
            }
            val remaining = ((refillAt - System.currentTimeMillis()) + 999) / 1000
            if (remaining <= 0) {
                val result = ShopRepository.refillIfDue(context)
                if (result != null) {
                    cap = result.first
                    netWorth = result.second
                    totalSpent = ShopRepository.totalSpent(context)
                    notice = "💰 Sheru spent it all — fortune doubled to ${formatNumber(result.second)}!"
                }
                refillSecondsLeft = 0
                break
            }
            refillSecondsLeft = remaining.toInt()
            delay(1000)
        }
    }

    /** Ka-ching on every purchase: the free Pixabay cash-register clip when
     *  it is in res/raw as purchase_kaching.mp3, otherwise the coin sound. */
    fun playPurchaseSound() {
        val resId = context.resources.getIdentifier("purchase_kaching", "raw", context.packageName)
        if (resId != 0) {
            var afd: AssetFileDescriptor? = null
            try {
                try { kachingPlayer?.release() } catch (_: Exception) { }
                val player = MediaPlayer()
                afd = context.resources.openRawResourceFd(resId)
                player.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                afd.close()
                afd = null
                val v = sfxVolume.coerceIn(0f, 1f)
                player.setOnCompletionListener {
                    if (kachingPlayer === player) kachingPlayer = null
                    try { player.release() } catch (_: Exception) { }
                }
                player.setOnErrorListener { _, _, _ ->
                    if (kachingPlayer === player) kachingPlayer = null
                    try { player.release() } catch (_: Exception) { }
                    true
                }
                player.prepare()
                player.setVolume(v, v)
                player.start()
                kachingPlayer = player
                return
            } catch (_: Exception) {
                // Falls through to the coin sound below.
            } finally {
                try { afd?.close() } catch (_: Exception) { }
            }
        }
        try { soundEffects.playCoin() } catch (_: Exception) { }
    }

    fun buy(item: ShopItem) {
        ShopRepository.recordPurchase(context, item.price)
        ShopRepository.addOwned(context, item.id)
        netWorth = ShopRepository.netWorth(context)
        cap = ShopRepository.netWorthCap(context)
        totalSpent = ShopRepository.totalSpent(context)
        ownedMap = ownedMap + (item.id to (ownedMap[item.id] ?: 0) + 1)
        playPurchaseSound()
        notice = if (netWorth <= 0) {
            "💸 Sheru spent it all! Fortune doubles in 30s…"
        } else {
            "Bought ${item.name}! 🛍️"
        }
    }

    fun toggleLike(item: ShopItem) {
        val nowLiked = ShopRepository.toggleLiked(context, item.id)
        liked = if (nowLiked) liked + item.id else liked - item.id
    }

    // Items of the chosen category, most expensive first.
    val categoryItems = remember(selectedCategory) {
        val filtered = if (selectedCategory == "All") ShopItems
        else ShopItems.filter { it.category == selectedCategory }
        filtered.sortedByDescending { it.price }
    }
    // The slider shows the category's 5 most expensive items.
    val featured = remember(categoryItems) { categoryItems.take(5) }
    val pagerState = rememberPagerState(pageCount = { featured.size })
    LaunchedEffect(selectedCategory) {
        pagerState.scrollToPage(0)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF1A1210))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = Color(0xFFFFD54F),
                        modifier = Modifier.size(26.dp)
                    )
                }
                Text(
                    text = "🛍️ Sheru's Shop",
                    color = Color(0xFFFFD54F),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.weight(1f)
                )
            }

            // Sheru's net worth card: the number counts down with an animation
            // and the green bar follows it. Spend it all and the fortune
            // doubles after 30 seconds.
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.Black.copy(alpha = 0.5f))
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Text(
                    text = "Sheru's Net Worth",
                    color = Color.White.copy(alpha = 0.8f),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${formatNumber(displayedNetWorth)} coins",
                    color = Color(0xFF81C784),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1
                )
                Spacer(modifier = Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = animatedBar,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = Color(0xFF43A047),
                    trackColor = Color.White.copy(alpha = 0.18f),
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (refillSecondsLeft > 0) {
                        "💸 All spent! Fortune doubles in ${refillSecondsLeft}s…"
                    } else {
                        "Total spent: ${formatNumber(totalSpent)} coins — Sheru never runs out!"
                    },
                    color = Color.White.copy(alpha = 0.7f),
                    fontSize = 11.sp
                )
            }
            if (notice != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = notice!!,
                    color = Color(0xFFFFD54F),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.Black.copy(alpha = 0.5f))
                        .padding(vertical = 6.dp)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))

            // Category chips — swipe sideways, tap one to see its items.
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(horizontal = 2.dp)
            ) {
                items(ShopCategories) { category ->
                    val isSelected = category == selectedCategory
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(
                                if (isSelected) Color(0xFFFFD54F)
                                else Color.Black.copy(alpha = 0.55f)
                            )
                            .border(
                                1.dp,
                                if (isSelected) Color.White
                                else Color(0xFFFFD54F).copy(alpha = 0.4f),
                                RoundedCornerShape(20.dp)
                            )
                            .clickable { selectedCategory = category }
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${categoryEmoji(category)} $category",
                            color = if (isSelected) Color(0xFF4E342E) else Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))

            // Featured slider: the category's most expensive items as big
            // swipeable cards, each with a 1-click Buy.
            if (featured.isNotEmpty()) {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp)
                ) { page ->
                    val item = featured[page]
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(210.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .clickable { detailItem = item }
                    ) {
                        ShopItemImage(
                            item = item,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            Color.Transparent,
                                            Color.Black.copy(alpha = 0.55f),
                                            Color.Black.copy(alpha = 0.88f)
                                        )
                                    )
                                )
                        )
                        Text(
                            text = "⭐ Featured",
                            color = Color(0xFFFFD54F),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(12.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.Black.copy(alpha = 0.55f))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(12.dp)
                        ) {
                            Text(
                                text = item.name,
                                color = Color.White,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "🪙 ${formatShortPrice(item.price)}",
                                color = Color(0xFFFFD54F),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        Button(
                            onClick = { buy(item) },
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(12.dp),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFFFFD54F),
                                contentColor = Color(0xFF4E342E)
                            )
                        ) {
                            Text("Buy", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    featured.forEachIndexed { index, _ ->
                        val isCurrent = index == pagerState.currentPage
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 3.dp)
                                .size(if (isCurrent) 9.dp else 7.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isCurrent) Color(0xFFFFD54F)
                                    else Color.White.copy(alpha = 0.4f)
                                )
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
            }

            // Section title for the chosen category.
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${categoryEmoji(selectedCategory)} $selectedCategory",
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "${categoryItems.size} items",
                    color = Color.White.copy(alpha = 0.65f),
                    fontSize = 11.sp
                )
            }
            Spacer(modifier = Modifier.height(8.dp))

            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(categoryItems, key = { it.id }) { item ->
                    val owned = ownedMap[item.id] ?: 0
                    val isLiked = item.id in liked
                    Column(
                        modifier = Modifier
                            .clip(RoundedCornerShape(18.dp))
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color(0xFF3A2A18), Color(0xFF1A1210))
                                )
                            )
                            .border(
                                1.dp,
                                Color(0xFFFFD54F).copy(alpha = 0.45f),
                                RoundedCornerShape(18.dp)
                            )
                            .clickable { detailItem = item }
                            .padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        if (item.imageUrl != null) {
                            ShopItemImage(
                                item = item,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(110.dp)
                                    .clip(RoundedCornerShape(12.dp)),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            ShopItemImage(
                                item = item,
                                modifier = Modifier.size(84.dp),
                                contentScale = ContentScale.Fit
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = item.name,
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = item.description,
                            color = Color.White.copy(alpha = 0.75f),
                            fontSize = 11.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "🪙 ${formatShortPrice(item.price)}",
                            color = Color(0xFFFFD54F),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        if (owned > 0) {
                            Text(
                                text = "Owned x$owned",
                                color = Color(0xFF81C784),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = { toggleLike(item) },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = if (isLiked) Icons.Filled.Favorite
                                    else Icons.Filled.FavoriteBorder,
                                    contentDescription = if (isLiked) "Unlike" else "Like",
                                    tint = if (isLiked) Color(0xFFE53935) else Color.White,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Button(
                                onClick = { buy(item) },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(
                                    horizontal = 8.dp,
                                    vertical = 4.dp
                                ),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFFFFD54F),
                                    contentColor = Color(0xFF4E342E)
                                )
                            ) {
                                Text("Buy", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }

    // Item detail view: bigger image, full description, like + buy.
    val viewing = detailItem
    if (viewing != null) {
        val owned = ownedMap[viewing.id] ?: 0
        val isLiked = viewing.id in liked
        Dialog(onDismissRequest = { detailItem = null }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(Color(0xFF241A14))
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (viewing.imageUrl != null) {
                    ShopItemImage(
                        item = viewing,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                            .clip(RoundedCornerShape(14.dp)),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    ShopItemImage(
                        item = viewing,
                        modifier = Modifier.size(140.dp),
                        contentScale = ContentScale.Fit
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = viewing.name,
                    color = Color(0xFFFFD54F),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = viewing.description,
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(vertical = 6.dp)
                )
                Text(
                    text = "🪙 ${formatNumber(viewing.price)} coins",
                    color = Color(0xFFFFD54F),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                if (owned > 0) {
                    Text(
                        text = "You own x$owned",
                        color = Color(0xFF81C784),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { toggleLike(viewing) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.Black.copy(alpha = 0.55f),
                            contentColor = Color.White
                        )
                    ) {
                        Text(
                            text = if (isLiked) "❤️ Liked" else "🤍 Like",
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                    Button(
                        onClick = { buy(viewing) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFFFD54F),
                            contentColor = Color(0xFF4E342E)
                        )
                    ) {
                        Text("Buy", fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = { detailItem = null },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.Transparent,
                        contentColor = Color.White.copy(alpha = 0.8f)
                    )
                ) {
                    Text("Close")
                }
            }
        }
    }
}
