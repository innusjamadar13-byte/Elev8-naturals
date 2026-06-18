package com.example.data.repository

import android.content.Context
import com.example.data.local.*
import com.example.data.models.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.UUID

class Elev8Repository(context: Context) {
    private val db = Elev8Database.getDatabase(context)
    private val dao = db.elev8Dao()
    private val ioScope = CoroutineScope(Dispatchers.IO)

    // --- Dynamic Memory States (for Admin panel or fast cache updates) ---
    private val _products = MutableStateFlow<List<Product>>(emptyList())
    val products: StateFlow<List<Product>> = _products.asStateFlow()

    private val _coupons = MutableStateFlow<List<Coupon>>(emptyList())
    val coupons: StateFlow<List<Coupon>> = _coupons.asStateFlow()

    private val _blogs = MutableStateFlow<List<BlogItem>>(emptyList())
    val blogs: StateFlow<List<BlogItem>> = _blogs.asStateFlow()

    private val _recipes = MutableStateFlow<List<RecipeItem>>(emptyList())
    val recipes: StateFlow<List<RecipeItem>> = _recipes.asStateFlow()

    private val _reels = MutableStateFlow<List<ReelVideo>>(emptyList())
    val reels: StateFlow<List<ReelVideo>> = _reels.asStateFlow()

    // --- Local DB Flow Proxies ---
    val cartItems: Flow<List<CartItem>> = dao.getCartItems()
    val wishlistItems: Flow<List<WishlistItem>> = dao.getWishlistItems()
    val savedAddresses: Flow<List<SavedAddress>> = dao.getAddresses()
    val orders: Flow<List<OrderEntity>> = dao.getOrders()
    val userProfile: Flow<UserProfile?> = dao.getUserProfile()

    init {
        // Load initial mock datasets (Seed data)
        _products.value = generateSeedProducts()
        _coupons.value = generateSeedCoupons()
        _blogs.value = generateSeedBlogs()
        _recipes.value = generateSeedRecipes()
        _reels.value = generateSeedReels()

        // Initialize user profile if empty
        ioScope.launch {
            dao.getUserProfile().firstOrNull()?.let {
                // If already existing, do nothing
            } ?: run {
                dao.insertUserProfile(UserProfile(
                    id = 1,
                    name = "Innus Jamadar",
                    email = "innusjamadar.13@gmail.com",
                    phone = "+91 9876543210",
                    loyaltyPoints = 250, // Initial bonus points
                    isReferralClaimed = false
                ))
                // Insert a default address
                dao.insertAddress(SavedAddress(
                    recipientName = "Innus Jamadar",
                    phoneNumber = "+91 9876543210",
                    street = "12, Golden Leaf Residency, Silk Board",
                    city = "Bengaluru",
                    zipCode = "560068",
                    isDefault = true
                ))
            }
        }
    }

    // --- Product Management (Admin + Filter Operations) ---
    fun addProduct(product: Product) {
        _products.value = _products.value + product
    }

    fun updateProduct(updatedProduct: Product) {
        _products.value = _products.value.map {
            if (it.id == updatedProduct.id) updatedProduct else it
        }
    }

    fun deleteProduct(productId: String) {
        _products.value = _products.value.filter { it.id != productId }
    }

    // --- Cart Actions ---
    fun addToCart(product: Product, weight: String, quantity: Int = 1) {
        ioScope.launch {
            // Find if item already inside cart for this specific weight
            val currentCart = cartItems.first()
            val existing = currentCart.find { it.productId == product.id && it.weight == weight }
            if (existing != null) {
                dao.updateCartItem(existing.copy(quantity = existing.quantity + quantity))
            } else {
                dao.insertCartItem(CartItem(
                    productId = product.id,
                    productName = product.name,
                    price = product.getPriceForWeight("100g"), // base price saved
                    weight = weight,
                    quantity = quantity,
                    discountPercent = product.discountPercent,
                    imageResName = product.imageResNames.firstOrNull() ?: "img_gift_hamper"
                ))
            }
        }
    }

    fun updateCartItemQty(cartItemId: Int, newQty: Int) {
        ioScope.launch {
            if (newQty <= 0) {
                val currentCart = cartItems.first()
                currentCart.find { it.id == cartItemId }?.let { dao.deleteCartItem(it) }
            } else {
                val currentCart = cartItems.first()
                currentCart.find { it.id == cartItemId }?.let {
                    dao.updateCartItem(it.copy(quantity = newQty))
                }
            }
        }
    }

    fun removeFromCart(cartItemId: Int) {
        ioScope.launch {
            val currentCart = cartItems.first()
            currentCart.find { it.id == cartItemId }?.let { dao.deleteCartItem(it) }
        }
    }

    fun clearCart() {
        ioScope.launch {
            dao.clearCart()
        }
    }

    // --- Wishlist Actions ---
    fun toggleWishlist(product: Product) {
        ioScope.launch {
            val isPresent = dao.isWishlisted(product.id).first()
            if (isPresent) {
                dao.deleteWishlistItem(WishlistItem(
                    productId = product.id,
                    productName = product.name,
                    price = product.basePrice,
                    category = product.category,
                    discountPercent = product.discountPercent,
                    imageResName = product.imageResNames.first()
                ))
            } else {
                dao.insertWishlistItem(WishlistItem(
                    productId = product.id,
                    productName = product.name,
                    price = product.basePrice,
                    category = product.category,
                    discountPercent = product.discountPercent,
                    imageResName = product.imageResNames.first()
                ))
            }
        }
    }

    fun isWishlisted(productId: String): Flow<Boolean> = dao.isWishlisted(productId)

    // --- Address Actions ---
    fun addAddress(address: SavedAddress) {
        ioScope.launch {
            dao.setDefaultAddressTx(address)
        }
    }

    fun deleteAddress(address: SavedAddress) {
        ioScope.launch {
            dao.deleteAddress(address)
        }
    }

    // --- Coupons Actions ---
    fun addCoupon(coupon: Coupon) {
        _coupons.value = _coupons.value + coupon
    }

    // --- Loyalty Points Actions ---
    fun claimLoyaltyPoints(points: Int) {
        ioScope.launch {
            dao.addLoyaltyPoints(points)
        }
    }

    fun insertUserProfile(profile: UserProfile) {
        ioScope.launch {
            dao.insertUserProfile(profile)
        }
    }

    // --- Place Order & Status updates ---
    fun placeOrder(
        items: List<CartItem>,
        totalAmount: Double,
        paymentMethod: String,
        addressString: String,
        discountApplied: Double,
        pointsEarned: Int,
        pointsDeducted: Int
    ): String {
        val orderId = "ELV8-" + (100000 + (Math.random() * 900000).toInt()).toString()
        val summary = items.joinToString(", ") { "${it.productName} (${it.weight} x${it.quantity})" }

        ioScope.launch {
            dao.insertOrder(
                OrderEntity(
                    orderId = orderId,
                    timestamp = System.currentTimeMillis(),
                    status = "Ordered",
                    totalAmount = totalAmount,
                    paymentMethod = paymentMethod,
                    itemsSummary = summary,
                    trackingStage = 1
                )
            )
            // Adjust Loyalty Points
            if (pointsDeducted > 0) {
                dao.deductLoyaltyPoints(pointsDeducted)
            }
            if (pointsEarned > 0) {
                dao.addLoyaltyPoints(pointsEarned)
            }
            // Clear cart
            dao.clearCart()
        }
        return orderId
    }

    // Update order status (Admin operation or live simulated demo)
    fun updateOrderStatus(orderId: String, status: String, stage: Int) {
        ioScope.launch {
            dao.updateOrderStatus(orderId, status, stage)
        }
    }

    // --- Helper Resource Id Loader ---
    fun getDrawableId(context: Context, resName: String): Int {
        if (resName.startsWith("img_hero_banner")) {
            val bannerId = context.resources.getIdentifier("img_hero_banner_1781821213476", "drawable", context.packageName)
            if (bannerId != 0) return bannerId
        }
        if (resName.startsWith("img_app_icon")) {
            val iconId = context.resources.getIdentifier("img_app_icon_1781821226002", "drawable", context.packageName)
            if (iconId != 0) return iconId
        }
        if (resName.startsWith("img_organic_splash")) {
            val splashId = context.resources.getIdentifier("img_organic_splash_1781821238018", "drawable", context.packageName)
            if (splashId != 0) return splashId
        }
        if (resName.startsWith("img_gift_hamper")) {
            val giftId = context.resources.getIdentifier("img_gift_hamper_1781821250445", "drawable", context.packageName)
            if (giftId != 0) return giftId
        }

        val id = context.resources.getIdentifier(resName, "drawable", context.packageName)
        return if (id != 0) id else android.R.drawable.ic_menu_gallery
    }

    // --- Generate Seed Data ---
    private fun generateSeedProducts(): List<Product> = listOf(
        // Category 1: Dry Fruits
        Product(
            id = "df_cal_almonds",
            name = "Premium California Almonds (Badam)",
            category = "Dry Fruits",
            description = "Selected premium handpicked almonds loaded with vitamin E, magnesium and antioxidants. Carefully dried under controlled natural sunshine to retain crispiness and nutrients.",
            ingredients = "100% Raw Premium California Almonds",
            nutritionFacts = "Per 100g: Energy: 579 kcal, Protein: 21.1g, Fats: 49.9g, Carbohydrates: 21.5g, Dietary Fiber: 12.5g",
            healthBenefits = "Aids brain health, improves cholesterol levels, promotes glowing skin, and provides sustainable daily physical energy.",
            usageInfo = "Eat raw in the morning, soak overnight for maximum nutrition efficiency, or toss onto dry fruit milkshakes and oatmeal bowls.",
            basePrice = 120.0,
            discountPercent = 10,
            rating = 4.8,
            stock = 150,
            reviewCount = 98,
            imageResNames = listOf("img_gift_hamper"), // We will map back to loaded image
            popular = true
        ),
        Product(
            id = "df_figs_anjeer",
            name = "Royal Afghan Anjeer (Figs)",
            category = "Dry Fruits",
            description = "Plump, premium juicy dried figs imported straight from Afghan orchards. Packed with copper, potassium and rich dietary fibers. Excellent sugar alternative.",
            ingredients = "100% Dried Afghan Figs",
            nutritionFacts = "Per 100g: Energy: 249 kcal, Protein: 3.3g, Fats: 0.9g, Carbohydrates: 63.9g, Dietary Fiber: 9.8g",
            healthBenefits = "Improves overall digestion, controls high blood pressure, and boosts cell-rejuvenation stamina.",
            usageInfo = "Consume directly, chop and blend into luxury smoothies, or boil in milk for an energy-boosting cozy sleep tonic.",
            basePrice = 250.0,
            discountPercent = 15,
            rating = 4.6,
            stock = 75,
            reviewCount = 42,
            imageResNames = listOf("img_gift_hamper")
        ),
        Product(
            id = "df_chilean_walnuts",
            name = "Chilean Light Walnut Kernels (Akhrot)",
            category = "Dry Fruits",
            description = "Crisp and buttery, light-colored extra-bold Chilean walnuts. Loaded with healthy plant-based Omega-3 fatty acids for cognitive sharpening.",
            ingredients = "100% Chilean Walnut Kernels",
            nutritionFacts = "Per 100g: Energy: 654 kcal, Protein: 15.2g, Fats: 65.2g, Carbohydrates: 13.7g, Dietary Fiber: 6.7g",
            healthBenefits = "Enhances cognitive function, supports cardiovascular heart system, and reduces inflammation.",
            usageInfo = "Perfect snack for mid-day cravings, blends wonderfully into breakfast porridges, or folds into premium nut bread batters.",
            basePrice = 180.0,
            discountPercent = 12,
            rating = 4.7,
            stock = 120,
            reviewCount = 61,
            imageResNames = listOf("img_gift_hamper"),
            popular = true
        ),

        // Category 2: Whole Spices
        Product(
            id = "ws_green_cardamom",
            name = "Bold Green Cardamom (Elaichi) - 8mm",
            category = "Whole Spices",
            description = "Extra-large 8mm aromatic capsules filled with deep dark seeds. Sourced directly from the high altitude valleys of Idukki, Kerala. Highly fragrant.",
            ingredients = "100% Pure Green Cardamom Pods",
            nutritionFacts = "Per 100g: Energy: 311 kcal, Protein: 10.7g, Fats: 6.7g, Carbohydrates: 68g, Dietary Fiber: 28g",
            healthBenefits = "Acts as a powerful breath freshener, aids digestion, cools stomach, and is rich in aromatic compound antioxidants.",
            usageInfo = "Crush pods and add to traditional Indian Chai, Indian biryanis, aromatic curries, and festival kheer/pudding desserts.",
            basePrice = 320.0,
            discountPercent = 8,
            rating = 4.9,
            stock = 90,
            reviewCount = 76,
            imageResNames = listOf("img_hero_banner")
        ),
        Product(
            id = "ws_kashmiri_chillies",
            name = "Stemless Kashmiri Red Chilli",
            category = "Whole Spices",
            description = "Premium selected bright red, highly crinkled Kashmiri chillies. Yields high color appeal with low mild heat. Best choice for premium chef grading.",
            ingredients = "100% Dried Kashmiri Chillies",
            nutritionFacts = "Per 100g: Energy: 324 kcal, Protein: 12g, Fats: 13g, Carbohydrates: 56g",
            healthBenefits = "Supplies rich vitamin C, stimulates metabolic digestion rate, and has powerful natural capsicum anti-inflammatories.",
            usageInfo = "Sauté in tempering oils, blend into luxury curry pastes, or grind fresh for premium red spice sprinkles.",
            basePrice = 90.0,
            discountPercent = 5,
            rating = 4.5,
            stock = 200,
            reviewCount = 53,
            imageResNames = listOf("img_hero_banner")
        ),

        // Category 3: Seeds
        Product(
            id = "sd_organic_chia",
            name = "A-Grade Organic Chia Seeds",
            category = "Seeds",
            description = "Premium high-swelling white-speckled raw chia seeds. Super rich in minerals, plant protein and soluble fiber. Sourced from organic cert-farms.",
            ingredients = "100% Certified Organic White and Black Chia Seeds",
            nutritionFacts = "Per 100g: Energy: 486 kcal, Protein: 16.5g, Fats: 30.7g, Carbohydrates: 42.1g, Dietary Fiber: 34.4g",
            healthBenefits = "Expands weight fullness, helps maintain heart strength, regulates hydration balance, and improves digestion.",
            usageInfo = "Soak in water/milk for 15 minutes before consumption. Perfect for luxury pudding pots, summer cooling shakes, and salads.",
            basePrice = 80.0,
            discountPercent = 20,
            rating = 4.7,
            stock = 300,
            reviewCount = 112,
            imageResNames = listOf("img_hero_banner"),
            popular = true
        ),
        Product(
            id = "sd_roasted_pumpkin",
            name = "Himalayan Roasted Pumpkin Seeds",
            category = "Seeds",
            description = "Slightly salted, dry-roasted, extra green pumpkin seed kernels (pepitas). A stellar source of organic Zinc, Magnesium and plant proteins.",
            ingredients = "Roasted Pumpkin Seed Kernels, trace Himalayan Pink Salt",
            nutritionFacts = "Per 100g: Energy: 559 kcal, Protein: 30.2g, Fats: 49g, Carbohydrates: 10.7g, Dietary Fiber: 6g",
            healthBenefits = "Supports immune defense systems, promotes sound night sleeping pattern, and maintains bone and structure density.",
            usageInfo = "Excellent directly as an evening tea snack, mixes beautifully with dynamic granolas, or sprinkle onto stir-fry vegetables.",
            basePrice = 110.0,
            discountPercent = 10,
            rating = 4.8,
            stock = 140,
            reviewCount = 85,
            imageResNames = listOf("img_hero_banner")
        ),

        // Category 4: Healthy Snacks
        Product(
            id = "hs_baked_makhana",
            name = "Cheese & Jalapeño Baked Makhana",
            category = "Healthy Snacks",
            description = "Crisp, fully popped Foxnuts (Makhana) roasted slowly and coated in premium natural cheddar and spicy jalapeño. Perfect oil-free nutritious snack.",
            ingredients = "Lotus Water Lily Seeds, Cheddar Cheese Powder, Onion Powder, Garlic Powder, Jalapeño flakes, Olive oil drizzle",
            nutritionFacts = "Per 100g: Energy: 382 kcal, Protein: 9.7g, Fats: 8g, Carbohydrates: 65g, Dietary Fiber: 7.5g",
            healthBenefits = "Low-calorie filling, rich in calcium for strong bones, loaded with plant protein, and completely gluten-free.",
            usageInfo = "Keep inside your office desk or car glove box for any-time healthy, guilt-free crunching.",
            basePrice = 95.0,
            discountPercent = 15,
            rating = 4.6,
            stock = 110,
            reviewCount = 59,
            imageResNames = listOf("img_hero_banner")
        ),

        // Category 5: Superfoods
        Product(
            id = "sf_royal_saffron",
            name = "Royal Kashmiri Mogra Saffron (Kesar)",
            category = "Superfoods",
            description = "The highest grade premium crimson thread saffron harvested by hand from Kashmir's Pampore valley fields. Deep distinct aroma and golden hue coloring.",
            ingredients = "100% Pure Mogra Saffron Filaments",
            nutritionFacts = "Aromatic herb of pure therapeutic grade. Trace elements of copper, potassium.",
            healthBenefits = "Naturally mood elevating, skin complexion booster, robust immune aid, and loaded with cell-repair carotenes.",
            usageInfo = "Steep 3-4 delicate threads in a spoonful of hot warm milk for 10 mins before stirring into milk desserts or rice dishes.",
            basePrice = 350.0, // base price high as Mogra is super prime
            discountPercent = 5,
            rating = 4.9,
            stock = 45,
            reviewCount = 290,
            imageResNames = listOf("img_gift_hamper"),
            popular = true
        )
    )

    private fun generateSeedCoupons(): List<Coupon> = listOf(
        Coupon("NATURAL8", 15, 500.0, "Get 15% off on orders above ₹500 across all categories!"),
        Coupon("ELEV8GOLD", 20, 1000.0, "Luxury Brand Launch offer: Save 20% on our premium items on purchases above ₹1000."),
        Coupon("YOUTHWELL", 10, 300.0, "Save 10% on superfoods and seeds. Invest in health!")
    )

    private fun generateSeedBlogs(): List<BlogItem> = listOf(
        BlogItem(
            id = "blog_1",
            title = "The Power of Soaked Dry Fruits",
            category = "Health Tips",
            readTime = "3 min read",
            snippet = "Learn why soaking almonds, walnuts, and raisins overnight unlocks 3x higher bio-absorption of vitamins and lowers digestive strain.",
            content = "Eating raw dry fruits is beneficial, but soaking them overnight initiates germination, which breaks down phytates (nutritious cell inhibitors) and enzyme blockers. For instance, almond skins contain tannins which inhibit nutrient digestion. Soaking makes peeling easier and yields smooth protein extraction. Eat 5 soaked almonds, 2 walnut halves, and 4 raisins every morning for maximum cellular revitalization.",
            imageResName = "img_gift_hamper",
            publishedDate = "June 15, 2026",
            likesCount = 205
        ),
        BlogItem(
            id = "blog_2",
            title = "Whole Spices vs. Ground Powers",
            category = "Wellness",
            readTime = "4 min read",
            snippet = "Discover why cooking with fresh-ground whole spices preserves dynamic anti-carcinogenic volatile oils compared to pre-packaged dust.",
            content = "Volatile oils like cinnamaldehyde in cinnamon and piperine in black pepper start degrading rapidly upon exposure to air when ground into powder. Retaining them as whole spices and grinding them directly into the hot cooking oil locks up these aromatic molecules, creating gourmet flavors and carrying therapeutic health benefits directly to your digestive tracts.",
            imageResName = "img_hero_banner",
            publishedDate = "May 28, 2026",
            likesCount = 143
        )
    )

    private fun generateSeedRecipes(): List<RecipeItem> = listOf(
        RecipeItem(
            id = "rc_1",
            title = "Golden Saffron Spiced Energy Milk",
            prepTime = "10 mins",
            difficulty = "Easy",
            productsUsed = listOf("Premium California Almonds", "Royal Kashmiri Mogra Saffron (Kesar)", "Bold Green Cardamom (Elaichi)"),
            ingredients = listOf(
                "2 cups Raw Almond or Cow Milk",
                "4-5 Threads of Royal Kashmiri Mogra Saffron",
                "2 Pods of Bold Green Cardamom (crushed)",
                "5 Premium California Almonds (sliced)",
                "1 tsp Raw honey"
            ),
            instructions = listOf(
                "Warm the milk in a ceramic saucepan over low flame.",
                "Add the crushed bold cardamom pods and saffron threads, allowing them to gently infuse and turn the milk golden.",
                "Boil gently for 3-5 minutes while stirring.",
                "Pour into a luxury serving cup, mix in honey, and garnish with crisp almond slices. Enjoy warm."
            ),
            imageResName = "img_gift_hamper"
        ),
        RecipeItem(
            id = "rc_2",
            title = "Antioxidant Pumpkin Chia Porridge",
            prepTime = "15 mins",
            difficulty = "Easy",
            productsUsed = listOf("A-Grade Organic Chia Seeds", "Himalayan Roasted Pumpkin Seeds"),
            ingredients = listOf(
                "3 tbsp Organic Chia Seeds",
                "1 cup Coconut or Soy Milk",
                "1/2 banana (mashed)",
                "2 tbsp Roasted Pumpkin Seeds (toppings)",
                "Fresh berries"
            ),
            instructions = listOf(
                "Combine organic chia seeds and coconut milk in a glass jar, stir vigorously, and refrigerate for 10 minutes to gel.",
                "Stir in mashed banana for organic sweetness.",
                "Top generously with healthy roasted pumpkin seeds and summer berries. Enjoy cool as a high-fiber muscle repair breakfast."
            ),
            imageResName = "img_hero_banner"
        )
    )

    private fun generateSeedReels(): List<ReelVideo> = listOf(
        ReelVideo(
            id = "re_1",
            title = "Golden Saffron Latte in 30 Seconds!",
            uploaderName = "Chef Amara",
            uploaderImg = "img_app_icon",
            durationSeconds = 25,
            likes = 3450,
            shares = 840,
            views = "45K views",
            description = "Transform your regular milk into a therapeutic, premium gold liquid using Elev8 saffron threads! Natural antioxidant booster.",
            productReference = "sf_royal_saffron"
        ),
        ReelVideo(
            id = "re_2",
            title = "Guilt-Free Crispy Makhana Toss",
            uploaderName = "FitWithInnus",
            uploaderImg = "img_app_icon",
            durationSeconds = 18,
            likes = 1205,
            shares = 320,
            views = "18K views",
            description = "Ditch store-bought potato chips. Learn the ultimate 5-minute spices toss with Elev8 high-grade makhana! Oil-free snacking.",
            productReference = "hs_baked_makhana"
        )
    )
}
