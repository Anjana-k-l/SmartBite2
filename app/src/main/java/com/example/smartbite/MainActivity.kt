package com.example.smartbite

import android.content.Context
import android.net.Uri
import android.os.Bundle
import android.util.Patterns
import androidx.core.content.edit
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

// ==================================================
// 1. MAIN ACTIVITY
// ==================================================

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            SmartBiteTheme {
                SmartBiteApp()
            }
        }
    }
}

// ==================================================
// 2. ZOMATO-INSPIRED DESIGN TOKENS
// ==================================================

private val ZomatoRed = Color(0xFFE23744)
private val ZomatoDarkRed = Color(0xFFC02431)
private val ZomatoDark = Color(0xFF1C1C1C)
private val ZomatoBg = Color(0xFFF4F5F7)
private val ZomatoWhite = Color(0xFFFFFFFF)
private val ZomatoGray = Color(0xFF696969)
private val ZomatoBorder = Color(0xFFE6E6E6)
private val ZomatoSoftRed = Color(0xFFFFF0F1)
private val ZomatoGreen = Color(0xFF24963F)
private val ZomatoSoftGreen = Color(0xFFE8F5E9)
private val ZomatoGold = Color(0xFFF5A623)

@Composable
fun SmartBiteTheme(content: @Composable () -> Unit) {
    val colors = lightColorScheme(
        primary = ZomatoRed,
        onPrimary = Color.White,
        secondary = ZomatoGreen,
        onSecondary = Color.White,
        background = ZomatoBg,
        onBackground = ZomatoDark,
        surface = ZomatoWhite,
        onSurface = ZomatoDark,
        primaryContainer = ZomatoSoftRed,
        onPrimaryContainer = ZomatoDark,
        secondaryContainer = ZomatoSoftGreen,
        error = Color(0xFFD32F2F)
    )
    MaterialTheme(colorScheme = colors, content = content)
}

// ==================================================
// 3. DATA MODELS & MENU (WITH VERIFIED LOCAL DRAWABLES)
// ==================================================

data class Recipe(
    val id: Int,
    val name: String,
    val category: String,
    val time: String,
    val deliveryMinutes: Int,
    val description: String,
    val ingredients: List<String>,
    val instructions: List<String>,
    @param:DrawableRes val imageRes: Int,
    val price: Int,
    val originalPrice: Int? = null,
    val rating: Double,
    val ratingCount: String,
    val restaurantName: String,
    val distance: String,
    val offerTag: String? = null,
    val isBestseller: Boolean = false,
    val isVeg: Boolean = true
)

data class PlacedOrder(
    val orderId: String,
    val items: Map<Int, Int>,
    val totalAmount: Int,
    val address: String,
    val paymentMethod: String,
    val placedAt: String,
    val statusIndex: Int = 0
)

private val orderStatusSteps = listOf(
    "Order Placed",
    "Preparing",
    "Out for Delivery",
    "Delivered"
)

private val presetAddresses = listOf(
    "Koramangala 4th Block, Bengaluru",
    "Indiranagar 100 Feet Rd, Bengaluru",
    "HSR Layout Sector 2, Bengaluru",
    "MG Road Metro Station, Bengaluru",
    "Jayanagar 3rd Block, Bengaluru"
)

private val paymentMethods = listOf(
    "UPI / Google Pay",
    "Cash on Delivery",
    "Credit / Debit Card"
)

private val recipes = listOf(
    Recipe(
        id = 1,
        name = "Vegetable Biryani",
        category = "Lunch",
        time = "25-30 min",
        deliveryMinutes = 30,
        description = "Aromatic saffron basmati rice slow-cooked with fresh vegetables, mint, fried onions, and royal spices. Served with cooling raita.",
        ingredients = listOf("Basmati Rice", "Carrot", "Green Beans", "Peas", "Onion", "Mint", "Biryani Spices"),
        instructions = listOf(
            "Wash and soak basmati rice for 20 minutes.",
            "Saute sliced onions until golden brown and set some aside.",
            "Cook carrot, beans, and peas with biryani spices and mint.",
            "Layer rice and vegetables, cover, and dum-cook until fluffy."
        ),
        imageRes = R.drawable.food_vegetable_biryani,
        price = 229,
        originalPrice = 279,
        rating = 4.6,
        ratingCount = "2.4k+",
        restaurantName = "Royal Biryani Handi",
        distance = "1.8 km",
        offerTag = "18% OFF",
        isBestseller = true
    ),
    Recipe(
        id = 2,
        name = "Masala Dosa",
        category = "Breakfast",
        time = "18-22 min",
        deliveryMinutes = 20,
        description = "Crispy golden South Indian dosa stuffed with spiced potato masala, served with fresh coconut chutney and hot sambar.",
        ingredients = listOf("Dosa Batter", "Potato", "Onion", "Green Chilli", "Curry Leaves", "Mustard Seeds"),
        instructions = listOf(
            "Prepare tempered potato masala with onion, turmeric, and green chilli.",
            "Heat a cast-iron dosa tawa and spread a thin circle of batter.",
            "Drizzle ghee or oil around the edges until golden and crisp.",
            "Place masala inside, fold neatly, and serve with chutney and sambar."
        ),
        imageRes = R.drawable.food_masala_dosa,
        price = 129,
        originalPrice = 159,
        rating = 4.8,
        ratingCount = "4.1k+",
        restaurantName = "Udupi Tiffin Express",
        distance = "1.2 km",
        offerTag = "BESTSELLER",
        isBestseller = true
    ),
    Recipe(
        id = 3,
        name = "Fresh Fruit Salad",
        category = "Snacks",
        time = "12-15 min",
        deliveryMinutes = 14,
        description = "Refreshing bowl of chilled seasonal red apple, banana, green & purple grapes, and juicy orange segments topped with mint.",
        ingredients = listOf("Apple", "Banana", "Green Grapes", "Purple Grapes", "Orange", "Fresh Mint"),
        instructions = listOf(
            "Wash all fruits thoroughly in cold water.",
            "Dice apple, slice banana, and segment orange neatly.",
            "Combine with grapes in a chilled serving bowl.",
            "Garnish with a fresh mint leaf and serve immediately."
        ),
        imageRes = R.drawable.food_fruit_salad,
        price = 149,
        originalPrice = null,
        rating = 4.4,
        ratingCount = "820+",
        restaurantName = "Fresh Bowl Co.",
        distance = "0.9 km",
        offerTag = "HEALTHY",
        isBestseller = false
    ),
    Recipe(
        id = 4,
        name = "Paneer Curry",
        category = "Dinner",
        time = "25-30 min",
        deliveryMinutes = 28,
        description = "Soft golden paneer cubes simmered in a rich velvety tomato-onion butter masala finished with cream and fresh coriander.",
        ingredients = listOf("Paneer", "Tomato", "Onion", "Cashews", "Fresh Cream", "Butter", "Garam Masala"),
        instructions = listOf(
            "Cook onion, tomato, and cashews until soft, then blend smoothly.",
            "Heat butter and simmer the puree with aromatic Indian spices.",
            "Add cubed paneer and cook gently for 5-7 minutes.",
            "Swirl in fresh cream and coriander; serve hot with naan."
        ),
        imageRes = R.drawable.food_paneer_curry,
        price = 259,
        originalPrice = 319,
        rating = 4.7,
        ratingCount = "3.2k+",
        restaurantName = "Punjabi Tadka House",
        distance = "2.1 km",
        offerTag = "₹60 OFF",
        isBestseller = true
    ),
    Recipe(
        id = 5,
        name = "Veg Sandwich",
        category = "Snacks",
        time = "15-18 min",
        deliveryMinutes = 16,
        description = "Crispy grilled vegetable sandwich layered with corn, tomato, cucumber, onion, and house green chutney with dips.",
        ingredients = listOf("Bread Slices", "Sweet Corn", "Tomato", "Onion", "Cucumber", "Green Chutney", "Butter"),
        instructions = listOf(
            "Spread butter and mint-coriander chutney on bread slices.",
            "Layer sliced tomato, cucumber, onion, and spiced corn.",
            "Season with chaat masala and close the sandwich.",
            "Grill until golden and crisp, slice diagonally, and serve with dips."
        ),
        imageRes = R.drawable.food_veg_sandwich,
        price = 119,
        originalPrice = 149,
        rating = 4.3,
        ratingCount = "1.1k+",
        restaurantName = "Toasty Corner Cafe",
        distance = "1.0 km",
        offerTag = "20% OFF",
        isBestseller = false
    ),
    Recipe(
        id = 6,
        name = "Idli Sambar",
        category = "Breakfast",
        time = "15-20 min",
        deliveryMinutes = 18,
        description = "Three soft, fluffy steamed rice-lentil idlis served on a banana leaf with creamy coconut chutney and hot vegetable sambar.",
        ingredients = listOf("Idli Batter", "Toor Dal", "Tomato", "Drumstick", "Coconut", "Curry Leaves", "Sambar Powder"),
        instructions = listOf(
            "Grease idli moulds and pour fermented idli batter.",
            "Steam for 10-12 minutes until soft and spongy.",
            "Simmer toor dal with vegetables, tamarind, and sambar powder.",
            "Serve hot idlis with sambar and tempered coconut chutney."
        ),
        imageRes = R.drawable.food_idli_sambar,
        price = 99,
        originalPrice = null,
        rating = 4.6,
        ratingCount = "3.8k+",
        restaurantName = "Madras Idli Cafe",
        distance = "0.8 km",
        offerTag = "UNDER ₹100",
        isBestseller = true
    ),
    Recipe(
        id = 7,
        name = "Tomato Rice",
        category = "Lunch",
        time = "20-25 min",
        deliveryMinutes = 22,
        description = "Flavourful South Indian thakkali sadam tossed with ripe tomatoes, roasted peanuts, mustard seeds, dry red chilli, and curry leaves.",
        ingredients = listOf("Cooked Rice", "Ripe Tomatoes", "Onion", "Roasted Peanuts", "Curry Leaves", "Mustard Seeds"),
        instructions = listOf(
            "Temper mustard seeds, dry red chilli, curry leaves, and peanuts.",
            "Saute onions and chopped tomatoes until rich and thick.",
            "Stir in turmeric, chilli powder, and salt.",
            "Fold in steamed rice gently and serve hot with cucumber raita."
        ),
        imageRes = R.drawable.food_tomato_rice,
        price = 149,
        originalPrice = 179,
        rating = 4.5,
        ratingCount = "1.5k+",
        restaurantName = "Spice Route Kitchen",
        distance = "1.6 km",
        offerTag = "FLAT ₹30 OFF",
        isBestseller = false
    ),
    Recipe(
        id = 8,
        name = "Chocolate Pancakes",
        category = "Breakfast",
        time = "20-25 min",
        deliveryMinutes = 24,
        description = "Stack of four thick, fluffy golden pancakes drenched in glossy dark chocolate sauce and finished with chocolate shavings.",
        ingredients = listOf("All-Purpose Flour", "Milk", "Dark Chocolate", "Cocoa Syrup", "Sugar", "Baking Powder"),
        instructions = listOf(
            "Whisk flour, baking powder, sugar, and milk into a smooth batter.",
            "Pour ladlefuls onto a lightly buttered pan on medium-low heat.",
            "Flip when bubbles form and cook until golden on both sides.",
            "Stack warm, drizzle glossy dark chocolate sauce, and top with shavings."
        ),
        imageRes = R.drawable.food_chocolate_pancakes,
        price = 189,
        originalPrice = 229,
        rating = 4.8,
        ratingCount = "1.9k+",
        restaurantName = "Pancake & Waffle Co.",
        distance = "1.4 km",
        offerTag = "TOP RATED",
        isBestseller = true
    )
)

private fun findRecipe(id: Int): Recipe? = recipes.find { it.id == id }

// ==================================================
// 4. PERSISTENCE (PROFILE, PHOTO, FAVORITES, ORDERS, SEARCHES)
// ==================================================

private object SmartBitePrefs {
    private const val PREFS = "smartbite_prefs"
    private const val KEY_LOGGED_IN = "logged_in"
    private const val KEY_NAME = "user_name"
    private const val KEY_EMAIL = "user_email"
    private const val KEY_PHOTO_PATH = "profile_photo_path"
    private const val KEY_ADDRESS = "delivery_address"
    private const val KEY_FAVORITES = "favorites"
    private const val KEY_ORDERS = "orders"
    private const val KEY_RECENT_SEARCHES = "recent_searches"

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun isLoggedIn(context: Context): Boolean = prefs(context).getBoolean(KEY_LOGGED_IN, false)
    fun getName(context: Context): String = prefs(context).getString(KEY_NAME, "") ?: ""
    fun getEmail(context: Context): String = prefs(context).getString(KEY_EMAIL, "") ?: ""
    fun getPhotoPath(context: Context): String? = prefs(context).getString(KEY_PHOTO_PATH, null)
        ?.takeIf { File(it).exists() }
    fun getAddress(context: Context): String =
        prefs(context).getString(KEY_ADDRESS, presetAddresses.first()) ?: presetAddresses.first()

    fun saveSession(context: Context, loggedIn: Boolean, name: String, email: String) {
        prefs(context).edit {
            putBoolean(KEY_LOGGED_IN, loggedIn)
            putString(KEY_NAME, name)
            putString(KEY_EMAIL, email)
        }
    }

    fun saveProfile(context: Context, name: String, email: String, address: String) {
        prefs(context).edit {
            putString(KEY_NAME, name)
            putString(KEY_EMAIL, email)
            putString(KEY_ADDRESS, address)
        }
    }

    fun saveAddress(context: Context, address: String) {
        prefs(context).edit { putString(KEY_ADDRESS, address) }
    }

    fun savePhotoPath(context: Context, path: String?) {
        prefs(context).edit {
            if (path == null) remove(KEY_PHOTO_PATH) else putString(KEY_PHOTO_PATH, path)
        }
    }

    fun getFavorites(context: Context): List<Int> {
        val raw = prefs(context).getString(KEY_FAVORITES, "[]") ?: "[]"
        return try {
            val arr = JSONArray(raw)
            List(arr.length()) { arr.getInt(it) }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveFavorites(context: Context, ids: List<Int>) {
        val arr = JSONArray()
        ids.forEach { arr.put(it) }
        prefs(context).edit { putString(KEY_FAVORITES, arr.toString()) }
    }

    fun getRecentSearches(context: Context): List<String> {
        val raw = prefs(context).getString(KEY_RECENT_SEARCHES, "[]") ?: "[]"
        return try {
            val arr = JSONArray(raw)
            List(arr.length()) { arr.getString(it) }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveRecentSearches(context: Context, list: List<String>) {
        val arr = JSONArray()
        list.take(5).forEach { arr.put(it) }
        prefs(context).edit { putString(KEY_RECENT_SEARCHES, arr.toString()) }
    }

    fun getOrders(context: Context): List<PlacedOrder> {
        val raw = prefs(context).getString(KEY_ORDERS, "[]") ?: "[]"
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val itemsObj = obj.getJSONObject("items")
                    val map = mutableMapOf<Int, Int>()
                    val keys = itemsObj.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        map[k.toInt()] = itemsObj.getInt(k)
                    }
                    add(
                        PlacedOrder(
                            orderId = obj.getString("orderId"),
                            items = map,
                            totalAmount = obj.getInt("totalAmount"),
                            address = obj.getString("address"),
                            paymentMethod = obj.getString("paymentMethod"),
                            placedAt = obj.getString("placedAt"),
                            statusIndex = obj.optInt("statusIndex", 0)
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveOrders(context: Context, orders: List<PlacedOrder>) {
        val arr = JSONArray()
        orders.forEach { order ->
            val itemsObj = JSONObject()
            order.items.forEach { (id, qty) -> itemsObj.put(id.toString(), qty) }
            arr.put(
                JSONObject()
                    .put("orderId", order.orderId)
                    .put("items", itemsObj)
                    .put("totalAmount", order.totalAmount)
                    .put("address", order.address)
                    .put("paymentMethod", order.paymentMethod)
                    .put("placedAt", order.placedAt)
                    .put("statusIndex", order.statusIndex)
            )
        }
        prefs(context).edit { putString(KEY_ORDERS, arr.toString()) }
    }
}

private fun saveProfileImageToInternalStorage(context: Context, uri: Uri, oldPath: String?): String? {
    return try {
        val inputStream = context.contentResolver.openInputStream(uri) ?: return null
        val destFile = File(context.filesDir, "smartbite_profile_${System.currentTimeMillis()}.jpg")
        inputStream.use { input ->
            destFile.outputStream().use { output ->
                input.copyTo(output)
            }
        }
        deleteLocalProfileImage(context, oldPath)
        destFile.absolutePath
    } catch (_: Exception) {
        null
    }
}

private fun deleteLocalProfileImage(context: Context, path: String?) {
    if (path.isNullOrBlank()) return
    try {
        val file = File(path)
        if (file.exists() && file.parentFile?.canonicalPath == context.filesDir.canonicalPath) {
            file.delete()
        }
    } catch (_: Exception) {
    }
}

private fun nameFromEmail(email: String): String {
    val prefix = email.substringBefore("@")
        .replace(Regex("[._-]+"), " ")
        .trim()
    return prefix.split(" ")
        .filter { it.isNotBlank() }
        .joinToString(" ") { part ->
            part.lowercase(Locale.getDefault())
                .replaceFirstChar { it.titlecase(Locale.getDefault()) }
        }
        .ifBlank { "Food Lover" }
}

// ==================================================
// 5. CUSTOM CRISP VECTOR ICONS (NO EXTRA DEPENDENCIES)
// ==================================================

@Composable
private fun NavIcon(tab: String, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = w * 0.085f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        when (tab) {
            "Home" -> {
                val path = Path().apply {
                    moveTo(w * 0.14f, h * 0.46f)
                    lineTo(w * 0.50f, h * 0.14f)
                    lineTo(w * 0.86f, h * 0.46f)
                    moveTo(w * 0.24f, h * 0.42f)
                    lineTo(w * 0.24f, h * 0.86f)
                    lineTo(w * 0.76f, h * 0.86f)
                    lineTo(w * 0.76f, h * 0.42f)
                }
                drawPath(path, color = color, style = stroke)
            }
            "Search" -> {
                drawCircle(
                    color = color,
                    radius = w * 0.29f,
                    center = Offset(w * 0.43f, h * 0.43f),
                    style = stroke
                )
                drawLine(
                    color = color,
                    start = Offset(w * 0.65f, h * 0.65f),
                    end = Offset(w * 0.86f, h * 0.86f),
                    strokeWidth = w * 0.095f,
                    cap = StrokeCap.Round
                )
            }
            "Cart" -> {
                val bag = Path().apply {
                    moveTo(w * 0.18f, h * 0.34f)
                    lineTo(w * 0.82f, h * 0.34f)
                    lineTo(w * 0.76f, h * 0.86f)
                    lineTo(w * 0.24f, h * 0.86f)
                    close()
                }
                drawPath(bag, color = color, style = stroke)
                val handle = Path().apply {
                    moveTo(w * 0.35f, h * 0.34f)
                    cubicTo(w * 0.35f, h * 0.12f, w * 0.65f, h * 0.12f, w * 0.65f, h * 0.34f)
                }
                drawPath(handle, color = color, style = stroke)
            }
            "Wishlist" -> {
                val heart = Path().apply {
                    moveTo(w * 0.50f, h * 0.82f)
                    cubicTo(w * 0.14f, h * 0.56f, w * 0.10f, h * 0.22f, w * 0.34f, h * 0.22f)
                    cubicTo(w * 0.43f, h * 0.22f, w * 0.48f, h * 0.28f, w * 0.50f, h * 0.34f)
                    cubicTo(w * 0.52f, h * 0.28f, w * 0.57f, h * 0.22f, w * 0.66f, h * 0.22f)
                    cubicTo(w * 0.90f, h * 0.22f, w * 0.86f, h * 0.56f, w * 0.50f, h * 0.82f)
                }
                drawPath(heart, color = color, style = stroke)
            }
            "Profile" -> {
                drawCircle(
                    color = color,
                    radius = w * 0.19f,
                    center = Offset(w * 0.50f, h * 0.32f),
                    style = stroke
                )
                val body = Path().apply {
                    moveTo(w * 0.20f, h * 0.86f)
                    cubicTo(w * 0.20f, h * 0.58f, w * 0.80f, h * 0.58f, w * 0.80f, h * 0.86f)
                }
                drawPath(body, color = color, style = stroke)
            }
        }
    }
}

@Composable
private fun HeartIcon(filled: Boolean, tint: Color, modifier: Modifier = Modifier.size(20.dp)) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val heart = Path().apply {
            moveTo(w * 0.50f, h * 0.84f)
            cubicTo(w * 0.12f, h * 0.58f, w * 0.08f, h * 0.20f, w * 0.33f, h * 0.20f)
            cubicTo(w * 0.42f, h * 0.20f, w * 0.47f, h * 0.27f, w * 0.50f, h * 0.34f)
            cubicTo(w * 0.53f, h * 0.27f, w * 0.58f, h * 0.20f, w * 0.67f, h * 0.20f)
            cubicTo(w * 0.92f, h * 0.20f, w * 0.88f, h * 0.58f, w * 0.50f, h * 0.84f)
            close()
        }
        if (filled) {
            drawPath(heart, color = tint)
        } else {
            drawPath(
                heart,
                color = tint,
                style = Stroke(width = w * 0.095f, join = StrokeJoin.Round, cap = StrokeCap.Round)
            )
        }
    }
}

@Composable
private fun LocationPinIcon(tint: Color, modifier: Modifier = Modifier.size(18.dp)) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val pin = Path().apply {
            moveTo(w * 0.50f, h * 0.90f)
            cubicTo(w * 0.18f, h * 0.58f, w * 0.16f, h * 0.14f, w * 0.50f, h * 0.12f)
            cubicTo(w * 0.84f, h * 0.14f, w * 0.82f, h * 0.58f, w * 0.50f, h * 0.90f)
            close()
        }
        drawPath(pin, color = tint)
        drawCircle(color = Color.White, radius = w * 0.13f, center = Offset(w * 0.50f, h * 0.40f))
    }
}

@Composable
private fun CameraEditIcon(tint: Color, modifier: Modifier = Modifier.size(18.dp)) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = w * 0.10f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.12f, h * 0.30f),
            size = Size(w * 0.76f, h * 0.52f),
            cornerRadius = CornerRadius(w * 0.12f, w * 0.12f),
            style = stroke
        )
        val hump = Path().apply {
            moveTo(w * 0.32f, h * 0.30f)
            lineTo(w * 0.39f, h * 0.18f)
            lineTo(w * 0.61f, h * 0.18f)
            lineTo(w * 0.68f, h * 0.30f)
        }
        drawPath(hump, color = tint, style = stroke)
        drawCircle(
            color = tint,
            radius = w * 0.14f,
            center = Offset(w * 0.50f, h * 0.56f),
            style = stroke
        )
    }
}

@Composable
private fun VegIndicator(isVeg: Boolean = true, size: Dp = 14.dp) {
    val color = if (isVeg) ZomatoGreen else ZomatoRed
    Box(
        modifier = Modifier
            .size(size)
            .border(1.3.dp, color, RoundedCornerShape(3.dp))
            .background(Color.White, RoundedCornerShape(3.dp)),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(size * 0.48f)
                .background(color, CircleShape)
        )
    }
}

@Composable
private fun BackArrowIcon(tint: Color, modifier: Modifier = Modifier.size(20.dp)) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val p = Path().apply {
            moveTo(w * 0.62f, h * 0.20f)
            lineTo(w * 0.30f, h * 0.50f)
            lineTo(w * 0.62f, h * 0.80f)
            moveTo(w * 0.32f, h * 0.50f)
            lineTo(w * 0.82f, h * 0.50f)
        }
        drawPath(p, color = tint, style = Stroke(width = w * 0.11f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

// ==================================================
// 6. MAIN APP AND NAVIGATION
// ==================================================

@Composable
fun SmartBiteApp() {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    fun notify(msg: String) {
        coroutineScope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(msg, duration = SnackbarDuration.Short)
        }
    }

    var loggedIn by remember { mutableStateOf(SmartBitePrefs.isLoggedIn(context)) }
    var userName by remember { mutableStateOf(SmartBitePrefs.getName(context)) }
    var userEmail by remember { mutableStateOf(SmartBitePrefs.getEmail(context)) }
    var profileImagePath by remember { mutableStateOf(SmartBitePrefs.getPhotoPath(context)) }
    var deliveryAddress by remember { mutableStateOf(SmartBitePrefs.getAddress(context)) }

    var selectedTab by rememberSaveable { mutableStateOf("Home") }
    var searchText by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf("All") }
    var selectedRecipeId by rememberSaveable { mutableStateOf<Int?>(null) }
    var appliedCoupon by rememberSaveable { mutableStateOf<String?>(null) }
    var showAddressDialog by rememberSaveable { mutableStateOf(false) }

    val favorites = remember {
        mutableStateListOf<Int>().apply { addAll(SmartBitePrefs.getFavorites(context)) }
    }
    val cart = remember { mutableStateMapOf<Int, Int>() }
    val orders = remember {
        mutableStateListOf<PlacedOrder>().apply { addAll(SmartBitePrefs.getOrders(context)) }
    }
    val recentSearches = remember {
        mutableStateListOf<String>().apply { addAll(SmartBitePrefs.getRecentSearches(context)) }
    }

    val selectedRecipe = selectedRecipeId?.let(::findRecipe)
    val totalCartItems = cart.values.sum()
    val cartSubtotal = cart.entries.sumOf { (id, qty) -> (findRecipe(id)?.price ?: 0) * qty }

    fun toggleFavorite(id: Int) {
        if (favorites.contains(id)) {
            favorites.remove(id)
            notify("Removed from saved")
        } else {
            favorites.add(id)
            notify("Saved to favourites")
        }
        SmartBitePrefs.saveFavorites(context, favorites.toList())
    }

    fun addToCart(recipe: Recipe) {
        val prev = cart[recipe.id] ?: 0
        cart[recipe.id] = prev + 1
        if (prev == 0) notify("${recipe.name} added to cart")
    }

    fun removeFromCart(recipeId: Int) {
        val prev = cart[recipeId] ?: return
        if (prev <= 1) cart.remove(recipeId) else cart[recipeId] = prev - 1
    }

    fun saveRecentSearch(query: String) {
        val clean = query.trim()
        if (clean.length < 2) return
        recentSearches.removeAll { it.equals(clean, ignoreCase = true) }
        recentSearches.add(0, clean)
        if (recentSearches.size > 5) recentSearches.removeAt(recentSearches.lastIndex)
        SmartBitePrefs.saveRecentSearches(context, recentSearches.toList())
    }

    fun applyCoupon(code: String): Pair<Boolean, String> {
        val normalized = code.trim().uppercase(Locale.getDefault())
        return when (normalized) {
            "SMART50" -> {
                if (cartSubtotal >= 199) {
                    appliedCoupon = "SMART50"
                    true to "Coupon SMART50 applied! You saved ₹50"
                } else {
                    false to "Add ₹${199 - cartSubtotal} more to use SMART50"
                }
            }
            "WELCOME30" -> {
                if (cartSubtotal > 0) {
                    appliedCoupon = "WELCOME30"
                    true to "Coupon WELCOME30 applied! You saved ₹30"
                } else {
                    false to "Add items to your cart to apply WELCOME30"
                }
            }
            else -> false to "Invalid code. Try SMART50 or WELCOME30"
        }
    }

    // Back gesture returns from dish details to the current tab before leaving app
    BackHandler(enabled = loggedIn && selectedRecipe != null) {
        selectedRecipeId = null
    }
    BackHandler(enabled = loggedIn && selectedRecipe == null && selectedTab != "Home") {
        selectedTab = "Home"
    }

    if (!loggedIn) {
        LoginScreen(
            savedName = userName,
            savedEmail = userEmail,
            onLogin = { name, email ->
                userName = name
                userEmail = email
                loggedIn = true
                SmartBitePrefs.saveSession(context, true, name, email)
            }
        )
        return
    }

    Scaffold(
        containerColor = ZomatoBg,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = ZomatoDark,
                    contentColor = Color.White,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        },
        bottomBar = {
            Column {
                val showFloatingCart = totalCartItems > 0 && selectedTab != "Cart"
                AnimatedVisibility(
                    visible = showFloatingCart,
                    enter = slideInVertically { it } + fadeIn(),
                    exit = slideOutVertically { it } + fadeOut()
                ) {
                    FloatingCartBar(
                        itemCount = totalCartItems,
                        subtotal = cartSubtotal,
                        onViewCart = {
                            selectedRecipeId = null
                            selectedTab = "Cart"
                        }
                    )
                }

                if (selectedRecipe == null) {
                    ZomatoBottomBar(
                        selectedTab = selectedTab,
                        cartCount = totalCartItems,
                        savedCount = favorites.size,
                        onSelect = { selectedTab = it }
                    )
                }
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            if (selectedRecipe != null) {
                RecipeDetailsScreen(
                    recipe = selectedRecipe,
                    isFavorite = favorites.contains(selectedRecipe.id),
                    quantity = cart[selectedRecipe.id] ?: 0,
                    onBack = { selectedRecipeId = null },
                    onFavorite = { toggleFavorite(selectedRecipe.id) },
                    onAdd = { addToCart(selectedRecipe) },
                    onRemove = { removeFromCart(selectedRecipe.id) }
                )
            } else {
                when (selectedTab) {
                    "Home" -> HomeScreen(
                        userName = userName,
                        profileImagePath = profileImagePath,
                        deliveryAddress = deliveryAddress,
                        searchText = searchText,
                        onSearchChange = {
                            searchText = it
                            if (it.isNotBlank()) category = "All"
                        },
                        category = category,
                        onCategoryChange = {
                            category = it
                            searchText = ""
                        },
                        favorites = favorites,
                        cart = cart,
                        onFavorite = ::toggleFavorite,
                        onAdd = ::addToCart,
                        onRemove = ::removeFromCart,
                        onRecipeClick = { selectedRecipeId = it.id },
                        onAddressClick = { showAddressDialog = true },
                        onProfileClick = { selectedTab = "Profile" },
                        onBannerClick = {
                            val (_, msg) = applyCoupon("SMART50")
                            notify(msg)
                        }
                    )

                    "Search" -> SearchScreen(
                        searchText = searchText,
                        onSearchChange = { searchText = it },
                        onSearchSubmit = ::saveRecentSearch,
                        recentSearches = recentSearches,
                        onClearRecent = {
                            recentSearches.clear()
                            SmartBitePrefs.saveRecentSearches(context, emptyList())
                        },
                        favorites = favorites,
                        cart = cart,
                        onFavorite = ::toggleFavorite,
                        onAdd = ::addToCart,
                        onRemove = ::removeFromCart,
                        onRecipeClick = {
                            saveRecentSearch(it.name)
                            selectedRecipeId = it.id
                        }
                    )

                    "Cart" -> CartScreen(
                        cart = cart,
                        deliveryAddress = deliveryAddress,
                        appliedCoupon = appliedCoupon,
                        onApplyCoupon = ::applyCoupon,
                        onRemoveCoupon = {
                            appliedCoupon = null
                            notify("Coupon removed")
                        },
                        onChangeAddress = { showAddressDialog = true },
                        onAdd = ::addToCart,
                        onRemove = ::removeFromCart,
                        onClearItem = { cart.remove(it) },
                        onBrowseMenu = { selectedTab = "Home" },
                        onPlaceOrder = { total, paymentMethod ->
                            val timestamp = SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()).format(Date())
                            val order = PlacedOrder(
                                orderId = "SB${1040 + orders.size + 1}",
                                items = cart.toMap(),
                                totalAmount = total,
                                address = deliveryAddress,
                                paymentMethod = paymentMethod,
                                placedAt = timestamp,
                                statusIndex = 0
                            )
                            orders.add(0, order)
                            SmartBitePrefs.saveOrders(context, orders.toList())
                            cart.clear()
                            appliedCoupon = null
                            order
                        },
                        onTrackOrders = { selectedTab = "Profile" }
                    )

                    "Wishlist" -> WishlistScreen(
                        favorites = favorites,
                        cart = cart,
                        onRecipeClick = { selectedRecipeId = it.id },
                        onFavorite = ::toggleFavorite,
                        onAdd = ::addToCart,
                        onRemove = ::removeFromCart,
                        onExploreClick = { selectedTab = "Home" }
                    )

                    "Profile" -> ProfileScreen(
                        name = userName,
                        email = userEmail,
                        address = deliveryAddress,
                        profileImagePath = profileImagePath,
                        savedCount = favorites.size,
                        cartCount = totalCartItems,
                        orders = orders,
                        onPickProfileImage = { uri ->
                            val savedPath = saveProfileImageToInternalStorage(context, uri, profileImagePath)
                            if (savedPath != null) {
                                profileImagePath = savedPath
                                SmartBitePrefs.savePhotoPath(context, savedPath)
                                notify("Profile photo updated")
                            } else {
                                notify("Could not load selected image")
                            }
                        },
                        onRemoveProfileImage = {
                            deleteLocalProfileImage(context, profileImagePath)
                            profileImagePath = null
                            SmartBitePrefs.savePhotoPath(context, null)
                            notify("Profile photo removed")
                        },
                        onSaveProfile = { newName, newEmail, newAddress ->
                            userName = newName
                            userEmail = newEmail
                            deliveryAddress = newAddress
                            SmartBitePrefs.saveProfile(context, newName, newEmail, newAddress)
                            notify("Profile updated successfully")
                        },
                        onAdvanceOrderStatus = { orderId ->
                            val idx = orders.indexOfFirst { it.orderId == orderId }
                            if (idx >= 0) {
                                val current = orders[idx]
                                val next = (current.statusIndex + 1).coerceAtMost(orderStatusSteps.lastIndex)
                                orders[idx] = current.copy(statusIndex = next)
                                SmartBitePrefs.saveOrders(context, orders.toList())
                                notify("Order #${orderId}: ${orderStatusSteps[next]}")
                            }
                        },
                        onReorder = { order ->
                            order.items.forEach { (id, qty) ->
                                if (findRecipe(id) != null) {
                                    cart[id] = (cart[id] ?: 0) + qty
                                }
                            }
                            selectedTab = "Cart"
                            notify("Items added back to cart")
                        },
                        onLogout = {
                            loggedIn = false
                            selectedTab = "Home"
                            selectedRecipeId = null
                            searchText = ""
                            cart.clear()
                            appliedCoupon = null
                            SmartBitePrefs.saveSession(context, false, userName, userEmail)
                        }
                    )
                }
            }
        }
    }

    if (showAddressDialog) {
        AddressPickerDialog(
            currentAddress = deliveryAddress,
            onSelect = { newAddress ->
                deliveryAddress = newAddress
                SmartBitePrefs.saveAddress(context, newAddress)
                showAddressDialog = false
                notify("Delivery location updated")
            },
            onDismiss = { showAddressDialog = false }
        )
    }
}

// ==================================================
// 7. REUSABLE COMPONENTS (AVATAR, FOOD IMAGE, CART BAR, BOTTOM BAR)
// ==================================================

@Composable
fun ProfileAvatar(
    profileImagePath: String?,
    name: String,
    size: Dp,
    onClick: (() -> Unit)? = null,
    borderColor: Color = Color.Transparent,
    borderWidth: Dp = 0.dp
) {
    val context = LocalContext.current
    val initials = name.trim()
        .split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .map { it.first().uppercaseChar() }
        .joinToString("")

    val mod = Modifier
        .size(size)
        .clip(CircleShape)
        .then(if (borderWidth > 0.dp) Modifier.border(borderWidth, borderColor, CircleShape) else Modifier)
        .background(ZomatoSoftRed)
        .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)

    Box(modifier = mod, contentAlignment = Alignment.Center) {
        val file = profileImagePath?.let(::File)?.takeIf { it.exists() }
        if (file != null) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(file)
                    .crossfade(true)
                    .memoryCacheKey("${file.absolutePath}_${file.lastModified()}")
                    .diskCacheKey("${file.absolutePath}_${file.lastModified()}")
                    .build(),
                contentDescription = "Profile photo",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        } else if (initials.isNotEmpty()) {
            Text(
                text = initials,
                color = ZomatoRed,
                fontWeight = FontWeight.ExtraBold,
                fontSize = (size.value * 0.36f).sp
            )
        } else {
            Text(text = "👤", fontSize = (size.value * 0.45f).sp)
        }
    }
}

@Composable
fun FoodImage(
    recipe: Recipe,
    modifier: Modifier = Modifier
) {
    Image(
        painter = painterResource(id = recipe.imageRes),
        contentDescription = recipe.name,
        modifier = modifier,
        contentScale = ContentScale.Crop
    )
}

@Composable
fun QuantityStepper(
    quantity: Int,
    onAdd: () -> Unit,
    onRemove: () -> Unit,
    compact: Boolean = true
) {
    if (quantity <= 0) {
        Surface(
            modifier = Modifier
                .height(if (compact) 34.dp else 44.dp)
                .widthIn(min = if (compact) 82.dp else 132.dp)
                .clickable { onAdd() },
            shape = RoundedCornerShape(10.dp),
            color = ZomatoSoftRed,
            border = BorderStroke(1.dp, ZomatoRed)
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp)) {
                Text(
                    text = if (compact) "ADD +" else "ADD TO CART",
                    color = ZomatoRed,
                    fontSize = if (compact) 12.sp else 14.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.4.sp
                )
            }
        }
    } else {
        Surface(
            modifier = Modifier.height(if (compact) 34.dp else 44.dp),
            shape = RoundedCornerShape(10.dp),
            color = ZomatoRed
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = if (compact) 4.dp else 8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(if (compact) 28.dp else 36.dp)
                        .clip(CircleShape)
                        .clickable { onRemove() },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "−",
                        color = Color.White,
                        fontSize = if (compact) 18.sp else 22.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = "$quantity",
                    color = Color.White,
                    fontSize = if (compact) 14.sp else 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.padding(horizontal = if (compact) 8.dp else 14.dp)
                )
                Box(
                    modifier = Modifier
                        .size(if (compact) 28.dp else 36.dp)
                        .clip(CircleShape)
                        .clickable { onAdd() },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "+",
                        color = Color.White,
                        fontSize = if (compact) 18.sp else 22.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun FloatingCartBar(
    itemCount: Int,
    subtotal: Int,
    onViewCart: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 8.dp)
            .clickable { onViewCart() },
        shape = RoundedCornerShape(16.dp),
        color = ZomatoRed,
        shadowElevation = 8.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "$itemCount ${if (itemCount == 1) "ITEM" else "ITEMS"} ADDED",
                    color = Color.White.copy(alpha = 0.88f),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp
                )
                Text(
                    text = "₹$subtotal  plus taxes",
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color.White.copy(alpha = 0.18f)
            ) {
                Text(
                    text = "View Cart  →",
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                )
            }
        }
    }
}

@Composable
fun ZomatoBottomBar(
    selectedTab: String,
    cartCount: Int,
    savedCount: Int,
    onSelect: (String) -> Unit
) {
    val tabs = listOf(
        "Home" to "Home",
        "Search" to "Search",
        "Cart" to "Cart",
        "Wishlist" to "Saved",
        "Profile" to "Profile"
    )

    Surface(
        color = ZomatoWhite,
        shadowElevation = 10.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(66.dp)
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            tabs.forEach { (key, label) ->
                val active = selectedTab == key
                val tint by animateColorAsState(
                    if (active) ZomatoRed else ZomatoGray,
                    label = "BottomNavTint"
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onSelect(key) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(contentAlignment = Alignment.TopEnd) {
                        NavIcon(tab = key, color = tint, modifier = Modifier.size(23.dp))
                        if (key == "Cart" && cartCount > 0) {
                            Box(
                                modifier = Modifier
                                    .offset(x = 7.dp, y = (-5).dp)
                                    .size(16.dp)
                                    .background(ZomatoRed, CircleShape)
                                    .border(1.dp, Color.White, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (cartCount > 9) "9+" else "$cartCount",
                                    color = Color.White,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        } else if (key == "Wishlist" && savedCount > 0) {
                            Box(
                                modifier = Modifier
                                    .offset(x = 4.dp, y = (-3).dp)
                                    .size(7.dp)
                                    .background(ZomatoRed, CircleShape)
                            )
                        }
                    }
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = label,
                        color = tint,
                        fontSize = 11.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1
                    )
                    if (active) {
                        Spacer(Modifier.height(2.dp))
                        Box(
                            modifier = Modifier
                                .width(18.dp)
                                .height(2.5.dp)
                                .background(ZomatoRed, RoundedCornerShape(2.dp))
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun RatingPill(rating: Double, compact: Boolean = true) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = ZomatoGreen
    ) {
        Text(
            text = "${String.format(Locale.US, "%.1f", rating)} ★",
            color = Color.White,
            fontSize = if (compact) 11.sp else 12.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

@Composable
fun PremiumTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    keyboardType: KeyboardType = KeyboardType.Text,
    isPassword: Boolean = false
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier.fillMaxWidth(),
        label = { Text(label) },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        visualTransformation = if (isPassword) PasswordVisualTransformation() else VisualTransformation.None,
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = ZomatoRed,
            unfocusedBorderColor = ZomatoBorder,
            focusedLabelColor = ZomatoRed
        )
    )
}

@Composable
fun AddressPickerDialog(
    currentAddress: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var custom by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ZomatoWhite,
        shape = RoundedCornerShape(20.dp),
        title = {
            Text("Select Delivery Location", fontWeight = FontWeight.Bold, fontSize = 18.sp)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                presetAddresses.forEach { addr ->
                    val selected = addr == currentAddress
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(addr) },
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) ZomatoSoftRed else ZomatoBg,
                        border = if (selected) BorderStroke(1.dp, ZomatoRed) else null
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            LocationPinIcon(tint = if (selected) ZomatoRed else ZomatoGray)
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = addr,
                                fontSize = 13.sp,
                                color = ZomatoDark,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
                OutlinedTextField(
                    value = custom,
                    onValueChange = { custom = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Or enter custom address", fontSize = 13.sp) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ZomatoRed,
                        unfocusedBorderColor = ZomatoBorder
                    )
                )
            }
        },
        confirmButton = {
            if (custom.isNotBlank()) {
                Button(
                    onClick = { onSelect(custom.trim()) },
                    colors = ButtonDefaults.buttonColors(containerColor = ZomatoRed)
                ) {
                    Text("Use Address")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = ZomatoGray)
            }
        }
    )
}

// ==================================================
// 8. LOGIN & SIGN UP SCREEN
// ==================================================

@Composable
fun LoginScreen(
    savedName: String,
    savedEmail: String,
    onLogin: (String, String) -> Unit
) {
    var signup by rememberSaveable { mutableStateOf(false) }
    var name by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf(savedEmail) }
    var password by rememberSaveable { mutableStateOf("") }
    var confirmPassword by rememberSaveable { mutableStateOf("") }
    var showPassword by rememberSaveable { mutableStateOf(false) }
    var error by rememberSaveable { mutableStateOf("") }
    var showForgotDialog by rememberSaveable { mutableStateOf(false) }
    var forgotEmail by rememberSaveable { mutableStateOf("") }
    var forgotSent by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ZomatoWhite)
            .safeDrawingPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Surface(
            modifier = Modifier.size(86.dp),
            shape = RoundedCornerShape(26.dp),
            color = ZomatoRed,
            shadowElevation = 6.dp
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text("🍽️", fontSize = 42.sp)
            }
        }

        Spacer(Modifier.height(14.dp))
        Text("SmartBite", fontSize = 34.sp, fontWeight = FontWeight.ExtraBold, color = ZomatoRed)
        Text("Hot meals & recipes delivered fast", fontSize = 13.sp, color = ZomatoGray)

        Spacer(Modifier.height(28.dp))
        Text(
            text = if (signup) "Create your account" else "Welcome back!",
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = ZomatoDark
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = if (signup) "Join SmartBite to order & save favourites." else "Sign in to order your next favourite meal.",
            fontSize = 12.sp,
            color = ZomatoGray
        )

        Spacer(Modifier.height(20.dp))

        if (signup) {
            PremiumTextField(
                value = name,
                onValueChange = { name = it; error = "" },
                label = "Full name"
            )
            Spacer(Modifier.height(12.dp))
        }

        PremiumTextField(
            value = email,
            onValueChange = { email = it; error = "" },
            label = "Email address",
            keyboardType = KeyboardType.Email
        )

        Spacer(Modifier.height(12.dp))

        OutlinedTextField(
            value = password,
            onValueChange = { password = it; error = "" },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Password") },
            shape = RoundedCornerShape(14.dp),
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
                TextButton(onClick = { showPassword = !showPassword }) {
                    Text(if (showPassword) "Hide" else "Show", color = ZomatoRed, fontWeight = FontWeight.SemiBold)
                }
            },
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = ZomatoRed,
                unfocusedBorderColor = ZomatoBorder,
                focusedLabelColor = ZomatoRed
            )
        )

        if (signup) {
            Spacer(Modifier.height(12.dp))
            PremiumTextField(
                value = confirmPassword,
                onValueChange = { confirmPassword = it; error = "" },
                label = "Confirm password",
                isPassword = true
            )
        } else {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(
                    onClick = {
                        forgotEmail = email
                        forgotSent = false
                        showForgotDialog = true
                    }
                ) {
                    Text("Forgot Password?", color = ZomatoRed, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        if (error.isNotEmpty()) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = error,
                color = MaterialTheme.colorScheme.error,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
        }

        Spacer(Modifier.height(12.dp))

        Button(
            onClick = {
                val trimmedEmail = email.trim()
                when {
                    trimmedEmail.isBlank() || password.isBlank() ->
                        error = "Please enter your email and password."
                    !Patterns.EMAIL_ADDRESS.matcher(trimmedEmail).matches() ->
                        error = "Please enter a valid email address."
                    password.length < 6 ->
                        error = "Password must contain at least 6 characters."
                    signup && name.isBlank() ->
                        error = "Please enter your name."
                    signup && password != confirmPassword ->
                        error = "Passwords do not match."
                    else -> {
                        error = ""
                        val resolvedName = when {
                            signup -> name.trim()
                            savedName.isNotBlank() && savedEmail.equals(trimmedEmail, ignoreCase = true) -> savedName
                            else -> nameFromEmail(trimmedEmail)
                        }
                        onLogin(resolvedName, trimmedEmail)
                    }
                }
            },
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = ZomatoRed)
        ) {
            Text(
                text = if (signup) "Create Account" else "Sign In",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(Modifier.height(12.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = if (signup) "Already have an account?" else "New to SmartBite?",
                fontSize = 13.sp,
                color = ZomatoGray
            )
            TextButton(onClick = { signup = !signup; error = "" }) {
                Text(
                    text = if (signup) "Sign In" else "Create Account",
                    color = ZomatoRed,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }

    if (showForgotDialog) {
        AlertDialog(
            onDismissRequest = { showForgotDialog = false },
            containerColor = ZomatoWhite,
            title = { Text("Reset Password", fontWeight = FontWeight.Bold) },
            text = {
                if (forgotSent) {
                    Text(
                        "A password reset link preview has been sent to $forgotEmail (local demo mode).",
                        color = ZomatoGreen,
                        fontSize = 13.sp
                    )
                } else {
                    Column {
                        Text("Enter your registered email to receive a reset link.", fontSize = 13.sp, color = ZomatoGray)
                        Spacer(Modifier.height(10.dp))
                        PremiumTextField(
                            value = forgotEmail,
                            onValueChange = { forgotEmail = it },
                            label = "Email address",
                            keyboardType = KeyboardType.Email
                        )
                    }
                }
            },
            confirmButton = {
                if (forgotSent) {
                    Button(
                        onClick = { showForgotDialog = false },
                        colors = ButtonDefaults.buttonColors(containerColor = ZomatoRed)
                    ) { Text("Done") }
                } else {
                    Button(
                        enabled = Patterns.EMAIL_ADDRESS.matcher(forgotEmail.trim()).matches(),
                        onClick = { forgotSent = true },
                        colors = ButtonDefaults.buttonColors(containerColor = ZomatoRed)
                    ) { Text("Send Link") }
                }
            },
            dismissButton = {
                if (!forgotSent) {
                    TextButton(onClick = { showForgotDialog = false }) {
                        Text("Cancel", color = ZomatoGray)
                    }
                }
            }
        )
    }
}

// ==================================================
// 9. HOME SCREEN (ZOMATO-STYLE DISCOVERY & ORDERING)
// ==================================================

@Composable
fun HomeScreen(
    userName: String,
    profileImagePath: String?,
    deliveryAddress: String,
    searchText: String,
    onSearchChange: (String) -> Unit,
    category: String,
    onCategoryChange: (String) -> Unit,
    favorites: List<Int>,
    cart: Map<Int, Int>,
    onFavorite: (Int) -> Unit,
    onAdd: (Recipe) -> Unit,
    onRemove: (Int) -> Unit,
    onRecipeClick: (Recipe) -> Unit,
    onAddressClick: () -> Unit,
    onProfileClick: () -> Unit,
    onBannerClick: () -> Unit
) {
    var activeQuickFilter by rememberSaveable { mutableStateOf("All") }
    var sortBy by rememberSaveable { mutableStateOf("Popular") }

    val filtered = remember(searchText, category, activeQuickFilter, sortBy) {
        val query = searchText.trim()
        recipes.filter { recipe ->
            val matchesSearch = query.isEmpty() ||
                recipe.name.contains(query, true) ||
                recipe.restaurantName.contains(query, true) ||
                recipe.category.contains(query, true) ||
                recipe.ingredients.any { it.contains(query, true) }

            val matchesCategory = query.isNotEmpty() || category == "All" || recipe.category == category

            val matchesQuick = when (activeQuickFilter) {
                "Bestseller" -> recipe.isBestseller
                "Under ₹150" -> recipe.price <= 150
                "Rating 4.5+" -> recipe.rating >= 4.5
                "Fast Delivery" -> recipe.deliveryMinutes <= 20
                else -> true
            }
            matchesSearch && matchesCategory && matchesQuick
        }.let { list ->
            when (sortBy) {
                "Rating" -> list.sortedByDescending { it.rating }
                "Price: Low" -> list.sortedBy { it.price }
                "Fastest" -> list.sortedBy { it.deliveryMinutes }
                else -> list.sortedByDescending { it.isBestseller }
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Location header + real profile avatar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onAddressClick() }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LocationPinIcon(tint = ZomatoRed, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = deliveryAddress.substringBefore(","),
                                fontSize = 17.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = ZomatoDark,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "  ▾",
                                fontSize = 14.sp,
                                color = ZomatoDark,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = deliveryAddress,
                            fontSize = 11.sp,
                            color = ZomatoGray,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(Modifier.width(12.dp))
                ProfileAvatar(
                    profileImagePath = profileImagePath,
                    name = userName,
                    size = 44.dp,
                    borderColor = ZomatoRed.copy(alpha = 0.25f),
                    borderWidth = 1.5.dp,
                    onClick = onProfileClick
                )
            }
        }

        // Search input
        item {
            OutlinedTextField(
                value = searchText,
                onValueChange = onSearchChange,
                modifier = Modifier.fillMaxWidth(),
                placeholder = {
                    Text("Search 'Biryani', 'Dosa', 'Paneer'...", fontSize = 13.sp, color = ZomatoGray)
                },
                leadingIcon = {
                    NavIcon(tab = "Search", color = ZomatoRed, modifier = Modifier.size(20.dp))
                },
                trailingIcon = {
                    if (searchText.isNotEmpty()) {
                        IconButton(onClick = { onSearchChange("") }) {
                            Text("✕", color = ZomatoGray, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ZomatoRed,
                    unfocusedBorderColor = ZomatoBorder,
                    focusedContainerColor = ZomatoWhite,
                    unfocusedContainerColor = ZomatoWhite
                )
            )
        }

        // Zomato-style promo banner
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onBannerClick() },
                shape = RoundedCornerShape(18.dp),
                shadowElevation = 3.dp
            ) {
                Box(
                    modifier = Modifier
                        .background(
                            Brush.horizontalGradient(listOf(ZomatoRed, ZomatoDarkRed))
                        )
                        .padding(horizontal = 18.dp, vertical = 16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Surface(
                                color = Color.White.copy(alpha = 0.2f),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = "LIMITED OFFER • SMART50",
                                    color = Color.White,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.8.sp,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                )
                            }
                            Spacer(Modifier.height(7.dp))
                            Text(
                                text = "Flat ₹50 OFF",
                                color = Color.White,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "On orders above ₹199 • Tap to apply",
                                color = Color.White.copy(alpha = 0.9f),
                                fontSize = 12.sp
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color.White
                        ) {
                            Text(
                                text = "APPLY",
                                color = ZomatoRed,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        }

        // Category pills
        item {
            Column {
                Text(
                    text = "What's on your mind?",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = ZomatoDark
                )
                Spacer(Modifier.height(10.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(listOf("All", "Breakfast", "Lunch", "Dinner", "Snacks")) { item ->
                        val active = category == item
                        Surface(
                            shape = RoundedCornerShape(50.dp),
                            color = if (active) ZomatoRed else ZomatoWhite,
                            border = BorderStroke(1.dp, if (active) ZomatoRed else ZomatoBorder),
                            modifier = Modifier.clickable { onCategoryChange(item) }
                        ) {
                            Text(
                                text = item,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                color = if (active) Color.White else ZomatoDark,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }

        // Quick filters + sort row
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf("All", "Bestseller", "Under ₹150", "Rating 4.5+", "Fast Delivery")) { chip ->
                    val selected = activeQuickFilter == chip
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) ZomatoSoftRed else ZomatoWhite,
                        border = BorderStroke(1.dp, if (selected) ZomatoRed else ZomatoBorder),
                        modifier = Modifier.clickable {
                            activeQuickFilter = if (selected && chip != "All") "All" else chip
                        }
                    ) {
                        Text(
                            text = if (chip == "All") "All Filters" else chip,
                            color = if (selected) ZomatoRed else ZomatoDark,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
                        )
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (searchText.isNotBlank()) "Search results (${filtered.size})" else "Popular near you (${filtered.size})",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = ZomatoDark
                )
                val sortOptions = listOf("Popular", "Rating", "Price: Low", "Fastest")
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = ZomatoWhite,
                    border = BorderStroke(1.dp, ZomatoBorder),
                    modifier = Modifier.clickable {
                        val nextIdx = (sortOptions.indexOf(sortBy) + 1) % sortOptions.size
                        sortBy = sortOptions[nextIdx]
                    }
                ) {
                    Text(
                        text = "Sort: $sortBy ▾",
                        color = ZomatoDark,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyState(
                    title = "No matching dishes found",
                    subtitle = "Try clearing filters or searching another dish.",
                    emoji = "🍽️",
                    actionLabel = "Reset Filters",
                    onAction = {
                        searchText.takeIf { it.isNotEmpty() }?.let { onSearchChange("") }
                        onCategoryChange("All")
                        activeQuickFilter = "All"
                    }
                )
            }
        } else {
            items(filtered, key = { it.id }) { recipe ->
                DishOrderCard(
                    recipe = recipe,
                    isFavorite = favorites.contains(recipe.id),
                    quantity = cart[recipe.id] ?: 0,
                    onFavorite = { onFavorite(recipe.id) },
                    onAdd = { onAdd(recipe) },
                    onRemove = { onRemove(recipe.id) },
                    onClick = { onRecipeClick(recipe) }
                )
            }
        }
    }
}

// ==================================================
// 10. ZOMATO-STYLE DISH CARD
// ==================================================

@Composable
fun DishOrderCard(
    recipe: Recipe,
    isFavorite: Boolean,
    quantity: Int,
    onFavorite: () -> Unit,
    onAdd: () -> Unit,
    onRemove: () -> Unit,
    onClick: () -> Unit
) {
    val heartScale by animateFloatAsState(
        targetValue = if (isFavorite) 1.2f else 1f,
        label = "HeartScale"
    )

    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = ZomatoWhite),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(116.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(ZomatoSoftRed)
            ) {
                FoodImage(recipe = recipe, modifier = Modifier.fillMaxSize())

                if (recipe.offerTag != null) {
                    Surface(
                        color = ZomatoRed,
                        shape = RoundedCornerShape(topEnd = 8.dp),
                        modifier = Modifier.align(Alignment.BottomStart)
                    ) {
                        Text(
                            text = recipe.offerTag,
                            color = Color.White,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.92f))
                        .clickable { onFavorite() },
                    contentAlignment = Alignment.Center
                ) {
                    HeartIcon(
                        filled = isFavorite,
                        tint = if (isFavorite) ZomatoRed else ZomatoGray,
                        modifier = Modifier
                            .size(16.dp)
                            .scale(heartScale)
                    )
                }
            }

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    VegIndicator(isVeg = recipe.isVeg, size = 13.dp)
                    if (recipe.isBestseller) {
                        Text(
                            text = "BESTSELLER",
                            color = ZomatoGold,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.6.sp
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    RatingPill(rating = recipe.rating)
                }

                Spacer(Modifier.height(4.dp))
                Text(
                    text = recipe.name,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = ZomatoDark,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${recipe.restaurantName} • ${recipe.time}",
                    fontSize = 11.sp,
                    color = ZomatoGray,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = recipe.description,
                    fontSize = 11.sp,
                    color = ZomatoGray,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 14.sp
                )

                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(
                            text = "₹${recipe.price}",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = ZomatoDark
                        )
                        if (recipe.originalPrice != null) {
                            Text(
                                text = "₹${recipe.originalPrice}",
                                fontSize = 11.sp,
                                color = ZomatoGray,
                                textDecoration = TextDecoration.LineThrough
                            )
                        }
                    }
                    QuantityStepper(quantity = quantity, onAdd = onAdd, onRemove = onRemove)
                }
            }
        }
    }
}

// ==================================================
// 11. SEARCH SCREEN (FIXED FAVORITES + CART + RECENT SEARCHES)
// ==================================================

@Composable
fun SearchScreen(
    searchText: String,
    onSearchChange: (String) -> Unit,
    onSearchSubmit: (String) -> Unit,
    recentSearches: List<String>,
    onClearRecent: () -> Unit,
    favorites: List<Int>,
    cart: Map<Int, Int>,
    onFavorite: (Int) -> Unit,
    onAdd: (Recipe) -> Unit,
    onRemove: (Int) -> Unit,
    onRecipeClick: (Recipe) -> Unit
) {
    val query = searchText.trim()
    val results = remember(query) {
        if (query.isEmpty()) emptyList()
        else recipes.filter { recipe ->
            recipe.name.contains(query, true) ||
                recipe.restaurantName.contains(query, true) ||
                recipe.category.contains(query, true) ||
                recipe.ingredients.any { it.contains(query, true) }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Search", fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, color = ZomatoDark)
            Text("Find dishes, restaurants, or ingredients", fontSize = 12.sp, color = ZomatoGray)
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = searchText,
                onValueChange = onSearchChange,
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Try Biryani, Dosa, Paneer, Idli...") },
                leadingIcon = { NavIcon(tab = "Search", color = ZomatoRed, modifier = Modifier.size(20.dp)) },
                trailingIcon = {
                    if (searchText.isNotEmpty()) {
                        IconButton(onClick = { onSearchChange("") }) {
                            Text("✕", color = ZomatoGray, fontWeight = FontWeight.Bold)
                        }
                    }
                },
                shape = RoundedCornerShape(14.dp),
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ZomatoRed,
                    unfocusedBorderColor = ZomatoBorder,
                    focusedContainerColor = ZomatoWhite,
                    unfocusedContainerColor = ZomatoWhite
                )
            )
        }

        if (query.isEmpty()) {
            if (recentSearches.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Recent searches", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        TextButton(onClick = onClearRecent) {
                            Text("Clear", color = ZomatoRed, fontSize = 12.sp)
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(recentSearches) { word ->
                            Surface(
                                shape = RoundedCornerShape(50.dp),
                                color = ZomatoWhite,
                                border = BorderStroke(1.dp, ZomatoBorder),
                                modifier = Modifier.clickable { onSearchChange(word) }
                            ) {
                                Text(
                                    text = "↺ $word",
                                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
                                    fontSize = 12.sp,
                                    color = ZomatoDark
                                )
                            }
                        }
                    }
                }
            }

            item {
                Text("Popular dishes", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(listOf("Biryani", "Dosa", "Paneer", "Idli", "Sandwich", "Tomato Rice", "Pancakes", "Fruit")) { word ->
                        Surface(
                            shape = RoundedCornerShape(50.dp),
                            color = ZomatoSoftRed,
                            modifier = Modifier.clickable {
                                onSearchChange(word)
                                onSearchSubmit(word)
                            }
                        ) {
                            Text(
                                text = word,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                color = ZomatoRed,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            item {
                Spacer(Modifier.height(6.dp))
                Text("Browse all dishes", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
            items(recipes, key = { it.id }) { recipe ->
                DishOrderCard(
                    recipe = recipe,
                    isFavorite = favorites.contains(recipe.id),
                    quantity = cart[recipe.id] ?: 0,
                    onFavorite = { onFavorite(recipe.id) },
                    onAdd = { onAdd(recipe) },
                    onRemove = { onRemove(recipe.id) },
                    onClick = { onRecipeClick(recipe) }
                )
            }
        } else if (results.isEmpty()) {
            item {
                EmptyState(
                    title = "No results for \"$query\"",
                    subtitle = "Try searching for Biryani, Dosa, Paneer, or Rice.",
                    emoji = "🔍",
                    actionLabel = "Clear Search",
                    onAction = { onSearchChange("") }
                )
            }
        } else {
            item {
                Text(
                    text = "${results.size} ${if (results.size == 1) "dish" else "dishes"} found",
                    color = ZomatoGray,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }
            items(results, key = { it.id }) { recipe ->
                DishOrderCard(
                    recipe = recipe,
                    isFavorite = favorites.contains(recipe.id),
                    quantity = cart[recipe.id] ?: 0,
                    onFavorite = { onFavorite(recipe.id) },
                    onAdd = { onAdd(recipe) },
                    onRemove = { onRemove(recipe.id) },
                    onClick = { onRecipeClick(recipe) }
                )
            }
        }
    }
}

// ==================================================
// 12. CART & CHECKOUT SCREEN (ZOMATO CORE FLOW)
// ==================================================

@Composable
fun CartScreen(
    cart: Map<Int, Int>,
    deliveryAddress: String,
    appliedCoupon: String?,
    onApplyCoupon: (String) -> Pair<Boolean, String>,
    onRemoveCoupon: () -> Unit,
    onChangeAddress: () -> Unit,
    onAdd: (Recipe) -> Unit,
    onRemove: (Int) -> Unit,
    onClearItem: (Int) -> Unit,
    onBrowseMenu: () -> Unit,
    onPlaceOrder: (Int, String) -> PlacedOrder,
    onTrackOrders: () -> Unit
) {
    var couponInput by rememberSaveable { mutableStateOf("") }
    var couponMessage by rememberSaveable { mutableStateOf("") }
    var couponIsError by rememberSaveable { mutableStateOf(false) }
    var cookingNote by rememberSaveable { mutableStateOf("") }
    var selectedPayment by rememberSaveable { mutableStateOf(paymentMethods.first()) }
    var confirmedOrder by remember { mutableStateOf<PlacedOrder?>(null) }

    val cartItems = cart.entries.mapNotNull { (id, qty) ->
        findRecipe(id)?.let { it to qty }
    }
    val itemTotal = cartItems.sumOf { (recipe, qty) -> recipe.price * qty }
    val discount = when (appliedCoupon) {
        "SMART50" -> if (itemTotal >= 199) 50 else 0
        "WELCOME30" -> if (itemTotal > 0) 30 else 0
        else -> 0
    }
    val deliveryFee = if (itemTotal >= 299 || itemTotal == 0) 0 else 30
    val taxes = (itemTotal * 0.05).roundToInt()
    val grandTotal = (itemTotal - discount + deliveryFee + taxes).coerceAtLeast(0)

    if (cartItems.isEmpty() && confirmedOrder == null) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            EmptyState(
                title = "Your cart is empty",
                subtitle = "Add delicious dishes from the menu to place your order.",
                emoji = "🛍️",
                actionLabel = "Browse Menu",
                onAction = onBrowseMenu
            )
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Your Cart", fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, color = ZomatoDark)
            Text(
                "${cart.values.sum()} ${if (cart.values.sum() == 1) "item" else "items"} ready for checkout",
                fontSize = 12.sp,
                color = ZomatoGray
            )
        }

        // Delivery address
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = ZomatoWhite)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LocationPinIcon(tint = ZomatoRed, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Delivering to", fontSize = 10.sp, color = ZomatoGray, fontWeight = FontWeight.Bold)
                        Text(deliveryAddress, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = ZomatoDark)
                    }
                    TextButton(onClick = onChangeAddress) {
                        Text("Change", color = ZomatoRed, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Items card
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = ZomatoWhite)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Order Items", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    cartItems.forEachIndexed { index, (recipe, qty) ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FoodImage(
                                recipe = recipe,
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(10.dp))
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    VegIndicator(isVeg = recipe.isVeg, size = 12.dp)
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        recipe.name,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text("₹${recipe.price} each", fontSize = 11.sp, color = ZomatoGray)
                                Text(
                                    "Remove",
                                    fontSize = 11.sp,
                                    color = ZomatoRed,
                                    modifier = Modifier.clickable { onClearItem(recipe.id) }
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                QuantityStepper(
                                    quantity = qty,
                                    onAdd = { onAdd(recipe) },
                                    onRemove = { onRemove(recipe.id) }
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    "₹${recipe.price * qty}",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = ZomatoDark
                                )
                            }
                        }
                        if (index < cartItems.lastIndex) {
                            HorizontalDivider(color = ZomatoBg)
                        }
                    }

                    OutlinedTextField(
                        value = cookingNote,
                        onValueChange = { cookingNote = it },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("Add cooking instructions (e.g. less spicy)", fontSize = 12.sp) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ZomatoRed,
                            unfocusedBorderColor = ZomatoBorder
                        )
                    )
                }
            }
        }

        // Coupons card
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = ZomatoWhite)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("Offers & Coupons", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Spacer(Modifier.height(8.dp))
                    if (appliedCoupon != null && discount > 0) {
                        Surface(
                            color = ZomatoSoftGreen,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, ZomatoGreen)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        "$appliedCoupon applied",
                                        color = ZomatoGreen,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    )
                                    Text("You saved ₹$discount on this order!", color = ZomatoDark, fontSize = 11.sp)
                                }
                                TextButton(onClick = {
                                    onRemoveCoupon()
                                    couponMessage = ""
                                }) {
                                    Text("Remove", color = ZomatoRed, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = couponInput,
                                onValueChange = { couponInput = it.uppercase(Locale.getDefault()); couponMessage = "" },
                                modifier = Modifier.weight(1f),
                                placeholder = { Text("Enter coupon code", fontSize = 12.sp) },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = ZomatoRed,
                                    unfocusedBorderColor = ZomatoBorder
                                )
                            )
                            Spacer(Modifier.width(8.dp))
                            Button(
                                onClick = {
                                    val (ok, msg) = onApplyCoupon(couponInput)
                                    couponIsError = !ok
                                    couponMessage = msg
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = ZomatoRed),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.height(52.dp)
                            ) {
                                Text("Apply", fontWeight = FontWeight.Bold)
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("SMART50" to "₹50 off ₹199+", "WELCOME30" to "₹30 off").forEach { (code, desc) ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = ZomatoSoftRed,
                                    modifier = Modifier.clickable {
                                        couponInput = code
                                        val (ok, msg) = onApplyCoupon(code)
                                        couponIsError = !ok
                                        couponMessage = msg
                                    }
                                ) {
                                    Text(
                                        text = "$code ($desc)",
                                        color = ZomatoRed,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                    if (couponMessage.isNotEmpty()) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            couponMessage,
                            fontSize = 11.sp,
                            color = if (couponIsError) MaterialTheme.colorScheme.error else ZomatoGreen,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }

        // Payment mode
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = ZomatoWhite)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Payment Method", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    paymentMethods.forEach { method ->
                        val selected = selectedPayment == method
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedPayment = method },
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) ZomatoSoftRed else ZomatoBg,
                            border = if (selected) BorderStroke(1.dp, ZomatoRed) else null
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = selected,
                                    onClick = { selectedPayment = method },
                                    colors = RadioButtonDefaults.colors(selectedColor = ZomatoRed)
                                )
                                Text(method, fontSize = 13.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal)
                            }
                        }
                    }
                }
            }
        }

        // Bill details
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = ZomatoWhite)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Bill Summary", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    BillRow("Item Total", "₹$itemTotal")
                    BillRow(
                        "Delivery Fee",
                        if (deliveryFee == 0) "FREE" else "₹$deliveryFee",
                        valueColor = if (deliveryFee == 0) ZomatoGreen else ZomatoDark
                    )
                    if (deliveryFee > 0) {
                        Text(
                            "Add ₹${299 - itemTotal} more for free delivery",
                            color = ZomatoGreen,
                            fontSize = 11.sp
                        )
                    }
                    BillRow("GST & Platform Charges", "₹$taxes")
                    if (discount > 0) {
                        BillRow("Coupon Discount ($appliedCoupon)", "− ₹$discount", valueColor = ZomatoGreen)
                    }
                    HorizontalDivider(color = ZomatoBg)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("To Pay", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = ZomatoDark)
                        Text("₹$grandTotal", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = ZomatoDark)
                    }
                }
            }
        }

        // Place order button
        item {
            Button(
                onClick = {
                    confirmedOrder = onPlaceOrder(grandTotal, selectedPayment)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ZomatoRed)
            ) {
                Text(
                    text = "Place Order  •  ₹$grandTotal",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
            Spacer(Modifier.height(10.dp))
        }
    }

    if (confirmedOrder != null) {
        AlertDialog(
            onDismissRequest = {
                confirmedOrder = null
                onBrowseMenu()
            },
            containerColor = ZomatoWhite,
            shape = RoundedCornerShape(22.dp),
            title = {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    Text("✅", fontSize = 42.sp)
                    Spacer(Modifier.height(6.dp))
                    Text("Order Confirmed!", fontWeight = FontWeight.ExtraBold, fontSize = 20.sp, color = ZomatoGreen)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Order ID: #${confirmedOrder!!.orderId}", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text("Total Paid: ₹${confirmedOrder!!.totalAmount} (${confirmedOrder!!.paymentMethod})", fontSize = 13.sp)
                    Text("Delivering to: ${confirmedOrder!!.address}", fontSize = 12.sp, color = ZomatoGray)
                    Text("Estimated arrival: 20-30 min", fontSize = 12.sp, color = ZomatoGreen, fontWeight = FontWeight.SemiBold)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        confirmedOrder = null
                        onTrackOrders()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ZomatoRed)
                ) {
                    Text("Track Order", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    confirmedOrder = null
                    onBrowseMenu()
                }) {
                    Text("Back to Home", color = ZomatoGray)
                }
            }
        )
    }
}

@Composable
private fun BillRow(label: String, value: String, valueColor: Color = ZomatoDark) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, fontSize = 13.sp, color = ZomatoGray)
        Text(value, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = valueColor)
    }
}

// ==================================================
// 13. WISHLIST / SAVED SCREEN
// ==================================================

@Composable
fun WishlistScreen(
    favorites: List<Int>,
    cart: Map<Int, Int>,
    onRecipeClick: (Recipe) -> Unit,
    onFavorite: (Int) -> Unit,
    onAdd: (Recipe) -> Unit,
    onRemove: (Int) -> Unit,
    onExploreClick: () -> Unit
) {
    val saved = recipes.filter { favorites.contains(it.id) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text("Saved Dishes", fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, color = ZomatoDark)
        Text("Your favourite dishes & recipes in one place", color = ZomatoGray, fontSize = 12.sp)
        Spacer(Modifier.height(14.dp))

        if (saved.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                EmptyState(
                    title = "Nothing saved yet",
                    subtitle = "Tap the heart icon on any dish to save it here.",
                    emoji = "❤️",
                    actionLabel = "Explore Dishes",
                    onAction = onExploreClick
                )
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(saved, key = { it.id }) { recipe ->
                    DishOrderCard(
                        recipe = recipe,
                        isFavorite = true,
                        quantity = cart[recipe.id] ?: 0,
                        onFavorite = { onFavorite(recipe.id) },
                        onAdd = { onAdd(recipe) },
                        onRemove = { onRemove(recipe.id) },
                        onClick = { onRecipeClick(recipe) }
                    )
                }
            }
        }
    }
}

// ==================================================
// 14. DISH DETAILS & RECIPE SCREEN
// ==================================================

@Composable
fun RecipeDetailsScreen(
    recipe: Recipe,
    isFavorite: Boolean,
    quantity: Int,
    onBack: () -> Unit,
    onFavorite: () -> Unit,
    onAdd: () -> Unit,
    onRemove: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ZomatoWhite),
        contentPadding = PaddingValues(bottom = 28.dp)
    ) {
        // Full-bleed hero image with overlay controls
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(270.dp)
                    .background(ZomatoSoftRed)
            ) {
                FoodImage(recipe = recipe, modifier = Modifier.fillMaxSize())

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Surface(
                        modifier = Modifier
                            .size(40.dp)
                            .clickable { onBack() },
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.94f),
                        shadowElevation = 4.dp
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            BackArrowIcon(tint = ZomatoDark, modifier = Modifier.size(20.dp))
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .size(40.dp)
                            .clickable { onFavorite() },
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.94f),
                        shadowElevation = 4.dp
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            HeartIcon(
                                filled = isFavorite,
                                tint = if (isFavorite) ZomatoRed else ZomatoGray,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                if (recipe.offerTag != null) {
                    Surface(
                        color = ZomatoRed,
                        shape = RoundedCornerShape(topEnd = 12.dp),
                        modifier = Modifier.align(Alignment.BottomStart)
                    ) {
                        Text(
                            recipe.offerTag,
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        // Info & Order controls
        item {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    VegIndicator(isVeg = recipe.isVeg, size = 15.dp)
                    Text(
                        recipe.category.uppercase(),
                        color = ZomatoRed,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                    if (recipe.isBestseller) {
                        Surface(color = Color(0xFFFFF4E0), shape = RoundedCornerShape(6.dp)) {
                            Text(
                                "BESTSELLER",
                                color = ZomatoGold,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(6.dp))
                Text(recipe.name, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, color = ZomatoDark)
                Text(
                    "${recipe.restaurantName}  •  ${recipe.distance}  •  ${recipe.time}",
                    fontSize = 12.sp,
                    color = ZomatoGray
                )

                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    RatingPill(rating = recipe.rating, compact = false)
                    Text("${recipe.ratingCount} ratings", fontSize = 12.sp, color = ZomatoGray, fontWeight = FontWeight.Medium)
                }

                Spacer(Modifier.height(12.dp))
                Text(recipe.description, fontSize = 13.sp, color = ZomatoGray, lineHeight = 19.sp)

                Spacer(Modifier.height(16.dp))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = ZomatoBg
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Price", fontSize = 10.sp, color = ZomatoGray, fontWeight = FontWeight.Bold)
                            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("₹${recipe.price}", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = ZomatoDark)
                                if (recipe.originalPrice != null) {
                                    Text(
                                        "₹${recipe.originalPrice}",
                                        fontSize = 13.sp,
                                        color = ZomatoGray,
                                        textDecoration = TextDecoration.LineThrough
                                    )
                                }
                            }
                        }
                        QuantityStepper(quantity = quantity, onAdd = onAdd, onRemove = onRemove, compact = false)
                    }
                }

                Spacer(Modifier.height(22.dp))
                Text("Ingredients", fontSize = 19.sp, fontWeight = FontWeight.ExtraBold, color = ZomatoDark)
                Spacer(Modifier.height(10.dp))
            }
        }

        items(recipe.ingredients) { ingredient ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(modifier = Modifier.size(24.dp), shape = CircleShape, color = ZomatoSoftGreen) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("✓", color = ZomatoGreen, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(Modifier.width(10.dp))
                Text(ingredient, fontSize = 14.sp, color = ZomatoDark)
            }
        }

        item {
            Spacer(Modifier.height(18.dp))
            Text(
                "Cooking Instructions",
                fontSize = 19.sp,
                fontWeight = FontWeight.ExtraBold,
                color = ZomatoDark,
                modifier = Modifier.padding(horizontal = 18.dp)
            )
            Spacer(Modifier.height(10.dp))
        }

        items(recipe.instructions.size) { index ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 5.dp),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = ZomatoBg)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(modifier = Modifier.size(30.dp), shape = CircleShape, color = ZomatoSoftRed) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("${index + 1}", color = ZomatoRed, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Text(recipe.instructions[index], fontSize = 13.sp, color = ZomatoDark, lineHeight = 18.sp)
                }
            }
        }
    }
}

// ==================================================
// 15. PROFILE SCREEN (IMAGE PICKER + EDIT/REMOVE + ORDERS + PERSISTENCE)
// ==================================================

@Composable
fun ProfileScreen(
    name: String,
    email: String,
    address: String,
    profileImagePath: String?,
    savedCount: Int,
    cartCount: Int,
    orders: List<PlacedOrder>,
    onPickProfileImage: (Uri) -> Unit,
    onRemoveProfileImage: () -> Unit,
    onSaveProfile: (String, String, String) -> Unit,
    onAdvanceOrderStatus: (String) -> Unit,
    onReorder: (PlacedOrder) -> Unit,
    onLogout: () -> Unit
) {
    var editMode by rememberSaveable { mutableStateOf(false) }
    var editedName by rememberSaveable(name) { mutableStateOf(name) }
    var editedEmail by rememberSaveable(email) { mutableStateOf(email) }
    var editedAddress by rememberSaveable(address) { mutableStateOf(address) }
    var statusMessage by rememberSaveable { mutableStateOf("") }
    var statusIsError by rememberSaveable { mutableStateOf(false) }
    var showPhotoMenu by rememberSaveable { mutableStateOf(false) }
    var showLogoutDialog by rememberSaveable { mutableStateOf(false) }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let(onPickProfileImage)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ZomatoBg)
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "My Profile",
            fontSize = 26.sp,
            fontWeight = FontWeight.ExtraBold,
            color = ZomatoDark,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(16.dp))

        // Profile photo card with edit badge
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = ZomatoWhite)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier.size(124.dp),
                    contentAlignment = Alignment.Center
                ) {
                    ProfileAvatar(
                        profileImagePath = profileImagePath,
                        name = name,
                        size = 114.dp,
                        borderColor = ZomatoRed,
                        borderWidth = 3.dp,
                        onClick = { showPhotoMenu = true }
                    )

                    Surface(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .offset(x = (-2).dp, y = (-2).dp)
                            .size(38.dp)
                            .clickable { showPhotoMenu = true },
                        shape = CircleShape,
                        color = ZomatoRed,
                        border = BorderStroke(2.5.dp, Color.White),
                        shadowElevation = 4.dp
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            CameraEditIcon(tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))
                Text(
                    text = name.ifBlank { "Food Lover" },
                    fontSize = 21.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = ZomatoDark
                )
                Text(text = email, color = ZomatoGray, fontSize = 13.sp)

                Spacer(Modifier.height(6.dp))
                TextButton(onClick = { showPhotoMenu = true }) {
                    Text(
                        text = if (profileImagePath != null) "Edit Profile Photo" else "Add Profile Photo",
                        color = ZomatoRed,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }

                Spacer(Modifier.height(8.dp))
                HorizontalDivider(color = ZomatoBg)
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    ProfileStat(value = "${orders.size}", label = "Orders")
                    ProfileStat(value = "$savedCount", label = "Saved")
                    ProfileStat(value = "$cartCount", label = "In Cart")
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        // Personal info card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = ZomatoWhite)
        ) {
            Column(Modifier.padding(18.dp)) {
                Text(
                    text = "Personal Information",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = ZomatoDark
                )
                Spacer(Modifier.height(12.dp))

                if (editMode) {
                    PremiumTextField(
                        value = editedName,
                        onValueChange = { editedName = it; statusMessage = "" },
                        label = "Full name"
                    )
                    Spacer(Modifier.height(10.dp))
                    PremiumTextField(
                        value = editedEmail,
                        onValueChange = { editedEmail = it; statusMessage = "" },
                        label = "Email address",
                        keyboardType = KeyboardType.Email
                    )
                    Spacer(Modifier.height(10.dp))
                    PremiumTextField(
                        value = editedAddress,
                        onValueChange = { editedAddress = it; statusMessage = "" },
                        label = "Delivery address"
                    )
                    Spacer(Modifier.height(8.dp))
                    TextButton(
                        onClick = { showPhotoMenu = true },
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Text(
                            text = if (profileImagePath != null) "Change or remove profile photo" else "Upload profile photo",
                            color = ZomatoRed,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = {
                                editMode = false
                                editedName = name
                                editedEmail = email
                                editedAddress = address
                                statusMessage = ""
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Cancel", color = ZomatoGray)
                        }
                        Button(
                            onClick = {
                                when {
                                    editedName.isBlank() -> {
                                        statusIsError = true
                                        statusMessage = "Please enter your name."
                                    }
                                    !Patterns.EMAIL_ADDRESS.matcher(editedEmail.trim()).matches() -> {
                                        statusIsError = true
                                        statusMessage = "Please enter a valid email address."
                                    }
                                    editedAddress.isBlank() -> {
                                        statusIsError = true
                                        statusMessage = "Please enter a delivery address."
                                    }
                                    else -> {
                                        onSaveProfile(editedName.trim(), editedEmail.trim(), editedAddress.trim())
                                        editMode = false
                                        statusIsError = false
                                        statusMessage = "Profile updated successfully."
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = ZomatoRed)
                        ) {
                            Text("Save", fontWeight = FontWeight.Bold)
                        }
                    }
                } else {
                    ProfileDetailRow("Name", name.ifBlank { "Food Lover" })
                    Spacer(Modifier.height(8.dp))
                    ProfileDetailRow("Email", email)
                    Spacer(Modifier.height(8.dp))
                    ProfileDetailRow("Address", address)
                    Spacer(Modifier.height(14.dp))
                    OutlinedButton(
                        onClick = {
                            editedName = name
                            editedEmail = email
                            editedAddress = address
                            editMode = true
                            statusMessage = ""
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, ZomatoRed)
                    ) {
                        Text("Edit Profile", color = ZomatoRed, fontWeight = FontWeight.Bold)
                    }
                }

                if (statusMessage.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = statusMessage,
                        color = if (statusIsError) MaterialTheme.colorScheme.error else ZomatoGreen,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        // Order history & live tracking
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = ZomatoWhite)
        ) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("My Orders", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = ZomatoDark)
                if (orders.isEmpty()) {
                    Text(
                        "You haven't placed any orders yet. Add dishes to your cart to order!",
                        fontSize = 12.sp,
                        color = ZomatoGray
                    )
                } else {
                    orders.forEach { order ->
                        val summary = order.items.entries.mapNotNull { (id, qty) ->
                            findRecipe(id)?.let { "${qty}× ${it.name}" }
                        }.joinToString(", ")
                        val statusText = orderStatusSteps.getOrElse(order.statusIndex) { "Order Placed" }
                        val isDelivered = order.statusIndex >= orderStatusSteps.lastIndex

                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = ZomatoBg
                        ) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("#${order.orderId}", fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = if (isDelivered) ZomatoSoftGreen else ZomatoSoftRed
                                    ) {
                                        Text(
                                            statusText,
                                            color = if (isDelivered) ZomatoGreen else ZomatoRed,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                                Text(summary, fontSize = 12.sp, color = ZomatoDark, fontWeight = FontWeight.Medium)
                                Text(
                                    "${order.placedAt}  •  ₹${order.totalAmount}  •  ${order.paymentMethod}",
                                    fontSize = 11.sp,
                                    color = ZomatoGray
                                )
                                // Progress bar
                                LinearProgressIndicator(
                                    progress = { (order.statusIndex + 1f) / orderStatusSteps.size },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(5.dp)
                                        .clip(RoundedCornerShape(4.dp)),
                                    color = if (isDelivered) ZomatoGreen else ZomatoRed,
                                    trackColor = Color.White
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    if (!isDelivered) {
                                        TextButton(
                                            onClick = { onAdvanceOrderStatus(order.orderId) },
                                            contentPadding = PaddingValues(0.dp)
                                        ) {
                                            Text("Update Status →", color = ZomatoRed, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        }
                                    } else {
                                        Spacer(Modifier.width(1.dp))
                                    }
                                    TextButton(
                                        onClick = { onReorder(order) },
                                        contentPadding = PaddingValues(0.dp)
                                    ) {
                                        Text("Reorder", color = ZomatoGreen, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        OutlinedButton(
            onClick = { showLogoutDialog = true },
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, ZomatoRed)
        ) {
            Text("Log Out", color = ZomatoRed, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(12.dp))
    }

    // Profile image edit dialog (Choose / Remove / Cancel)
    if (showPhotoMenu) {
        AlertDialog(
            onDismissRequest = { showPhotoMenu = false },
            containerColor = ZomatoWhite,
            shape = RoundedCornerShape(20.dp),
            title = { Text("Profile Photo", fontWeight = FontWeight.ExtraBold, fontSize = 18.sp) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                showPhotoMenu = false
                                imagePicker.launch("image/*")
                            },
                        shape = RoundedCornerShape(12.dp),
                        color = ZomatoSoftRed
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CameraEditIcon(tint = ZomatoRed, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = "Choose from Gallery",
                                color = ZomatoRed,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                        }
                    }

                    if (profileImagePath != null) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    showPhotoMenu = false
                                    onRemoveProfileImage()
                                },
                            shape = RoundedCornerShape(12.dp),
                            color = ZomatoBg
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("✕", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                                Spacer(Modifier.width(14.dp))
                                Text(
                                    text = "Remove Current Photo",
                                    color = MaterialTheme.colorScheme.error,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showPhotoMenu = false }) {
                    Text("Cancel", color = ZomatoGray)
                }
            }
        )
    }

    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            containerColor = ZomatoWhite,
            title = { Text("Log out of SmartBite?", fontWeight = FontWeight.Bold) },
            text = { Text("Your saved dishes, profile photo, and orders will stay safely stored.", fontSize = 13.sp, color = ZomatoGray) },
            confirmButton = {
                Button(
                    onClick = {
                        showLogoutDialog = false
                        onLogout()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ZomatoRed)
                ) {
                    Text("Log Out")
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) {
                    Text("Cancel", color = ZomatoGray)
                }
            }
        )
    }
}

@Composable
private fun ProfileStat(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold, color = ZomatoDark)
        Text(label, fontSize = 11.sp, color = ZomatoGray)
    }
}

@Composable
private fun ProfileDetailRow(label: String, value: String) {
    Column {
        Text(label, fontSize = 11.sp, color = ZomatoGray, fontWeight = FontWeight.Medium)
        Text(value, fontSize = 14.sp, color = ZomatoDark, fontWeight = FontWeight.SemiBold)
    }
}

// ==================================================
// 16. EMPTY STATE
// ==================================================

@Composable
fun EmptyState(
    title: String,
    subtitle: String,
    emoji: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 32.dp, horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(emoji, fontSize = 50.sp)
        Spacer(Modifier.height(10.dp))
        Text(title, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp, color = ZomatoDark)
        Spacer(Modifier.height(4.dp))
        Text(subtitle, color = ZomatoGray, fontSize = 12.sp)
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(14.dp))
            Button(
                onClick = onAction,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ZomatoRed)
            ) {
                Text(actionLabel, fontWeight = FontWeight.Bold)
            }
        }
    }
}
