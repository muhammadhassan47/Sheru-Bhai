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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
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
import com.talkingleo.app.R
import com.talkingleo.app.audio.SoundEffects
import kotlinx.coroutines.delay

/** One thing Sheru can buy in his shop. Prices are in coins (Long — the big ones cost trillions). */
data class ShopItem(
    val id: String,
    val name: String,
    val price: Long,
    val description: String,
    @DrawableRes val imageRes: Int,
)

/** Sheru's luxury shop: 20 everyday luxuries plus the Billionaire Collection — 21 ultra-expensive items. */
val ShopItems = listOf(
    ShopItem("vault_key", "Magic Vault Key", 100, "The key to Sheru's secret vault.", R.drawable.gi_key),
    ShopItem("champ_medal", "Champion Medal", 300, "For the greatest bidder alive.", R.drawable.trophy_medal),
    ShopItem("coin_stacks", "Coin Stacks", 400, "Stacks on stacks of gold coins.", R.drawable.treasure_coin_stacks),
    ShopItem("gold_chain", "Royal Gold Chain", 500, "Sheru's signature 24K gold chain.", R.drawable.treasure_gold_bar),
    ShopItem("money_bag", "Money Bag", 600, "A bag of Billion Trillion dollars.", R.drawable.treasure_money_bag),
    ShopItem("gem_pouch", "Gem Pouch", 700, "A pouch full of shiny gems.", R.drawable.treasure_gem_pouch),
    ShopItem("cash_stack", "Cash Stack", 800, "Cold hard cash, Sheru style.", R.drawable.treasure_cash),
    ShopItem("jewellery_box", "Jewellery Box", 900, "Sheru's secret jewellery stash.", R.drawable.treasure_jewellery_box),
    ShopItem("gold_cup", "Gold Cup Trophy", 1000, "A champion's golden cup.", R.drawable.trophy_gold_cup),
    ShopItem("crystal", "Crystal Trophy", 1100, "A crystal that shines like Sheru's wins.", R.drawable.trophy_crystal),
    ShopItem("ruby_ring", "Ruby Ring", 1200, "A ruby ring fit for a billionaire lion.", R.drawable.treasure_ruby_ring),
    ShopItem("guitar", "Royal Guitar", 1300, "Sheru's golden guitar for victory songs.", R.drawable.gi_guitar),
    ShopItem("sceptre", "Royal Sceptre", 1500, "Rule the arena in style.", R.drawable.treasure_sceptre),
    ShopItem("shield", "Golden Shield", 1600, "A shield no bid can break.", R.drawable.gi_shield),
    ShopItem("royal_orb", "Royal Orb", 1800, "A glowing orb of pure billionaire energy.", R.drawable.treasure_royal_orb),
    ShopItem("gold_watch", "Golden Watch", 2000, "A golden watch that never misses a bid.", R.drawable.gi_watch),
    ShopItem("race_car", "Racing Car Model", 2200, "A tiny race car for the garage shelf.", R.drawable.gi_race_car),
    ShopItem("gold_lion", "Golden Lion Statue", 2500, "A golden lion, just like Sheru.", R.drawable.gi_lion),
    ShopItem("jet_model", "Private Jet Model", 2800, "Sheru's 24K jet, in miniature.", R.drawable.gi_jet),
    ShopItem("diamond_crown", "Diamond Crown", 3000, "The crown of the Billion Trillion king.", R.drawable.boli_item_diamond_crown),
    // Billionaire Collection — the most expensive things in the world.
    ShopItem("mars", "Planet Mars", 5_000_000_000_000L, "Sheru owns the whole red planet.", R.drawable.arena_mars),
    ShopItem("pyramids", "Great Pyramids", 2_000_000_000_000L, "The Pyramids of Giza, now Sheru's backyard.", R.drawable.trophy_column),
    ShopItem("aliens", "Alien Friends", 1_000_000_000_000L, "Real aliens, here to play Boli with Sheru.", R.drawable.gi_dragon),
    ShopItem("treasure_collection", "Royal Treasure Collection", 900_000_000_000L, "Every treasure in the world, in one chest.", R.drawable.gi_chest),
    ShopItem("private_island", "Private Island", 800_000_000_000L, "Sheru's own private island paradise.", R.drawable.gi_island),
    ShopItem("diamond_throne", "Diamond Throne", 500_000_000_000L, "Sit like the Billion Trillion king.", R.drawable.boli_item_diamond_throne),
    ShopItem("emerald_scepter", "Emerald Scepter", 300_000_000_000L, "A scepter of pure emerald power.", R.drawable.boli_item_emerald_scepter),
    ShopItem("golden_lion_24k", "24K Golden Lion", 100_000_000_000L, "A life-size lion of solid gold.", R.drawable.boli_item_golden_lion),
    ShopItem("f35", "F-35 Fighter Jet", 80_000_000_000L, "The fastest jet in the sky, Sheru's ride.", R.drawable.boli_item_golden_jet),
    ShopItem("private_jet", "Private Jet", 50_000_000_000L, "Sheru's private jet for world tours.", R.drawable.gi_jet),
    ShopItem("satellite", "Satellite", 25_000_000_000L, "Sheru's own satellite watching over Earth.", R.drawable.gi_rocket),
    ShopItem("f1_car", "F1 Race Car", 15_000_000_000L, "A championship F1 car for Sheru's garage.", R.drawable.gi_race_car),
    ShopItem("golden_tank", "Golden Tank", 10_000_000_000L, "A golden tank, because Sheru can.", R.drawable.gi_shield),
    ShopItem("mansion", "Sheru's Mansion", 5_000_000_000L, "A mansion bigger than a palace.", R.drawable.house_cyber_penthouse),
    ShopItem("submarine", "Submarine", 3_500_000_000L, "Dive deep in Sheru's futuristic submarine.", R.drawable.arena_futuristic),
    ShopItem("penthouse", "Richest Penthouse", 2_500_000_000L, "The top floor of the tallest tower.", R.drawable.house_neon_atrium),
    ShopItem("cruise_ship", "Cruise Ship", 2_000_000_000L, "A floating palace on the sea.", R.drawable.gi_anchor),
    ShopItem("cliff_house", "Cliff Dome House", 1_500_000_000L, "A glass dome house on the cliff edge.", R.drawable.house_cliff_dome),
    ShopItem("yacht", "Luxury Yacht", 1_200_000_000L, "A yacht fit for a billionaire lion.", R.drawable.gi_star_swirl),
    ShopItem("luxury_house", "Luxury House", 500_000_000L, "A luxury house with everything.", R.drawable.house_sky_cinema),
    ShopItem("bmw_635", "BMW 635", 150_000_000L, "A classic BMW 635, Sheru's favourite coupe.", R.drawable.car_skyline_deck),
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

/**
 * Sheru's Shop: luxury items with name, image, price and a short
 * description, most expensive first. Tap an item to view it big, heart it
 * to like it, buy it as many times as you like — every buy plays the
 * ka-ching sound and the net worth number counts down with an animation.
 * Sheru never runs out of money: spend it all and the fortune doubles
 * after 30 seconds.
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

    /** Ka-ching on every purchase: the free CC0 cash-register clip when it is
     *  in res/raw as purchase_kaching.mp3, otherwise the coin sound. */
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

    val sortedItems = remember { ShopItems.sortedByDescending { it.price } }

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
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(sortedItems, key = { it.id }) { item ->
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
                        Image(
                            painter = painterResource(item.imageRes),
                            contentDescription = item.name,
                            modifier = Modifier.size(84.dp),
                            contentScale = ContentScale.Fit
                        )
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
                Image(
                    painter = painterResource(viewing.imageRes),
                    contentDescription = viewing.name,
                    modifier = Modifier.size(140.dp),
                    contentScale = ContentScale.Fit
                )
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
