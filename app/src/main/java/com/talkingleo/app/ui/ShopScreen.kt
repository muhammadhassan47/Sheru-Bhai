package com.talkingleo.app.ui

import android.content.Context
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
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

/** One thing Sheru can buy in his shop. Prices are in coins. */
data class ShopItem(
    val id: String,
    val name: String,
    val price: Int,
    val description: String,
    @DrawableRes val imageRes: Int,
)

/** Sheru's luxury shop: 20 items, from a 100-coin vault key to a 3,000-coin crown. */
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
)

/**
 * Shop persistence: how many of each item Sheru owns, which items are liked,
 * and Sheru's net worth. Net worth starts at 1 Trillion and drops by the
 * price of every purchase — against a trillion, each buy moves it only a
 * tiny, tiny amount, exactly as a billionaire's fortune should.
 */
object ShopRepository {
    private const val PREFS = "sheru_shop"
    private const val KEY_NET_WORTH = "net_worth"
    private const val KEY_LIKED = "liked_ids"
    const val START_NET_WORTH: Long = 1_000_000_000_000L

    fun netWorth(context: Context): Long {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (!prefs.contains(KEY_NET_WORTH)) {
            prefs.edit().putLong(KEY_NET_WORTH, START_NET_WORTH).apply()
            return START_NET_WORTH
        }
        return prefs.getLong(KEY_NET_WORTH, START_NET_WORTH)
    }

    fun totalSpent(context: Context): Long = START_NET_WORTH - netWorth(context)

    fun recordPurchase(context: Context, price: Int) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val current = netWorth(context)
        prefs.edit().putLong(KEY_NET_WORTH, (current - price).coerceAtLeast(0L)).apply()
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

/**
 * Sheru's Shop: 20 luxury items with name, image, price and a short
 * description. Tap an item to view it big, heart it to like it, buy it as
 * many times as you like (each buy plays a coin sound). Sheru's net worth
 * shows at the top with a green bar — every purchase moves it only a very,
 * very tiny amount.
 */
@Composable
fun ShopScreen(
    coins: Int,
    onCoinsChange: (Int) -> Unit,
    sfxVolume: Float = 1.0f,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val soundEffects = remember { SoundEffects() }
    var netWorth by remember { mutableLongStateOf(ShopRepository.netWorth(context)) }
    var totalSpent by remember { mutableLongStateOf(ShopRepository.totalSpent(context)) }
    var liked by remember { mutableStateOf(ShopRepository.likedIds(context)) }
    var ownedMap by remember {
        mutableStateOf(ShopItems.associate { it.id to ShopRepository.ownedCount(context, it.id) })
    }
    var detailItem by remember { mutableStateOf<ShopItem?>(null) }
    var notice by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(sfxVolume) {
        soundEffects.sfxVolume = sfxVolume
    }
    DisposableEffect(Unit) {
        onDispose { soundEffects.release() }
    }

    fun buy(item: ShopItem) {
        if (coins < item.price) {
            notice = "Not enough coins — win Boli to earn more! 🪙"
            return
        }
        onCoinsChange(coins - item.price)
        ShopRepository.recordPurchase(context, item.price)
        ShopRepository.addOwned(context, item.id)
        netWorth = ShopRepository.netWorth(context)
        totalSpent = ShopRepository.totalSpent(context)
        ownedMap = ownedMap + (item.id to (ownedMap[item.id] ?: 0) + 1)
        try { soundEffects.playCoin() } catch (_: Exception) { }
        notice = "Bought ${item.name}! 🛍️"
    }

    fun toggleLike(item: ShopItem) {
        val nowLiked = ShopRepository.toggleLiked(context, item.id)
        liked = if (nowLiked) liked + item.id else liked - item.id
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF1A1210))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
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
                Text(
                    text = "🪙 $coins",
                    color = Color(0xFFFFD54F),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            // Sheru's net worth card: the number and a green bar that drops
            // only a very, very tiny amount with every purchase.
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
                    text = "${formatNumber(netWorth)} coins",
                    color = Color(0xFF81C784),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Spacer(modifier = Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = (netWorth.toDouble() / ShopRepository.START_NET_WORTH).toFloat(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = Color(0xFF43A047),
                    trackColor = Color.White.copy(alpha = 0.18f),
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Total spent: ${formatNumber(totalSpent)} coins — barely a scratch on a trillion!",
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
                items(ShopItems, key = { it.id }) { item ->
                    val owned = ownedMap[item.id] ?: 0
                    val isLiked = item.id in liked
                    Column(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.Black.copy(alpha = 0.45f))
                            .clickable { detailItem = item }
                            .padding(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Image(
                            painter = painterResource(item.imageRes),
                            contentDescription = item.name,
                            modifier = Modifier.size(72.dp),
                            contentScale = ContentScale.Fit
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = item.name,
                            color = Color.White,
                            fontSize = 13.sp,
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
                            text = "🪙 ${item.price}",
                            color = Color(0xFFFFD54F),
                            fontSize = 13.sp,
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
                    text = "🪙 ${viewing.price} coins",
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
