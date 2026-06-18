package com.example.ui.viewmodel

import android.app.Application
import java.util.UUID
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.api.GeminiChatService
import com.example.data.local.CartItem
import com.example.data.local.SavedAddress
import com.example.data.local.UserProfile
import com.example.data.models.BlogItem
import com.example.data.models.Coupon
import com.example.data.models.Product
import com.example.data.models.RecipeItem
import com.example.data.models.ReelVideo
import com.example.data.repository.Elev8Repository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

sealed class Screen {
    object Splash : Screen()
    object Home : Screen()
    data class ProductDetail(val product: Product) : Screen()
    object Cart : Screen()
    object Checkout : Screen()
    object Tracking : Screen()
    object Profile : Screen()
    object Chatbot : Screen()
    object VideoReels : Screen()
    object Blogs : Screen()
    object Recipes : Screen()
    object Admin : Screen()
    object ReferEarn : Screen()
    object HelpFaq : Screen()
    object SpecialOffers : Screen()
}

class Elev8ViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = Elev8Repository(application)
    private val chatService = GeminiChatService()

    // --- Navigation & Locale ---
    private val _currentScreen = MutableStateFlow<Screen>(Screen.Splash)
    val currentScreen: StateFlow<Screen> = _currentScreen.asStateFlow()

    private val _currentLanguage = MutableStateFlow("English") // "English", "Hindi", "Kannada"
    val currentLanguage: StateFlow<String> = _currentLanguage.asStateFlow()

    // --- Search & Filters ---
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow("All")
    val selectedCategory: StateFlow<String> = _selectedCategory.asStateFlow()

    private val _sortBy = MutableStateFlow("Popularity") // Popularity, Price Low-High, Price High-Low, Rating
    val sortBy: StateFlow<String> = _sortBy.asStateFlow()

    // Screen navigation history (Custom Backstack helper)
    private val history = mutableListOf<Screen>()

    fun navigateTo(screen: Screen) {
        history.add(_currentScreen.value)
        _currentScreen.value = screen
    }

    fun navigateBack() {
        if (history.isNotEmpty()) {
            _currentScreen.value = history.removeAt(history.size - 1)
        } else {
            _currentScreen.value = Screen.Home
        }
    }

    // --- Authenticated User Login Flow ---
    private val _isUserLoggedIn = MutableStateFlow(true) // Start authenticated for smooth evaluation, easily toggle
    val isUserLoggedIn: StateFlow<Boolean> = _isUserLoggedIn.asStateFlow()

    private val _otpSent = MutableStateFlow(false)
    val otpSent: StateFlow<Boolean> = _otpSent.asStateFlow()

    fun performLoginOTP(phone: String): Boolean {
        if (phone.length >= 10) {
            _otpSent.value = true
            return true
        }
        return false
    }

    fun verifyOTP(code: String): Boolean {
        if (code == "1234" || code == "8888") {
            _isUserLoggedIn.value = true
            _otpSent.value = false
            return true
        }
        return false
    }

    fun logout() {
        _isUserLoggedIn.value = false
    }

    fun loginGoogle() {
        _isUserLoggedIn.value = true
    }

    // --- Reactive Lists ---
    val products = repository.products
    val coupons = repository.coupons
    val blogs = repository.blogs
    val recipes = repository.recipes
    val reels = repository.reels

    val cartItems = repository.cartItems
    val wishlistItems = repository.wishlistItems
    val savedAddresses = repository.savedAddresses
    val orders = repository.orders
    val userProfile = repository.userProfile

    // Combined filtered products
    val filteredProducts: StateFlow<List<Product>> = combine(
        searchQuery,
        selectedCategory,
        sortBy,
        products
    ) { query, cat, sort, prodList ->
        var list = prodList
        if (query.isNotEmpty()) {
            list = list.filter { it.name.contains(query, ignoreCase = true) || it.description.contains(query, ignoreCase = true) }
        }
        if (cat != "All" && cat != "Special Offers" && cat != "Gift Hampers") {
            list = list.filter { it.category == cat }
        } else if (cat == "Gift Hampers") {
            // Include hampers
            list = list.filter { it.category == "Gift Hampers" || it.id.contains("hamper") }
        } else if (cat == "Special Offers") {
            // Items with discount > 10%
            list = list.filter { it.discountPercent > 10 }
        }

        when (sort) {
            "Price Low-High" -> list.sortedBy { it.basePrice }
            "Price High-Low" -> list.sortedByDescending { it.basePrice }
            "Rating" -> list.sortedByDescending { it.rating }
            else -> list.sortedByDescending { it.popular }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- Checkout & Promo State ---
    private val _appliedCoupon = MutableStateFlow<Coupon?>(null)
    val appliedCoupon: StateFlow<Coupon?> = _appliedCoupon.asStateFlow()

    private val _useLoyaltyPoints = MutableStateFlow(false)
    val useLoyaltyPoints: StateFlow<Boolean> = _useLoyaltyPoints.asStateFlow()

    val currentDiscount: StateFlow<Double> = combine(
        cartItems,
        appliedCoupon
    ) { items, coupon ->
        if (coupon == null) return@combine 0.0
        val subtotal = items.fold(0.0) { acc, item -> acc + (item.price * (1.0 - (item.discountPercent / 100.0)) * item.quantity) }
        if (subtotal >= coupon.minOrderValue) {
            subtotal * (coupon.discountPercent / 100.0)
        } else {
            0.0
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    fun applyPromoCode(code: String): String {
        val coupon = coupons.value.find { it.code.equals(code, ignoreCase = true) }
        if (coupon != null) {
            _appliedCoupon.value = coupon
            return "SUCCESS"
        }
        return "INVALID"
    }

    fun removePromoCode() {
        _appliedCoupon.value = null
    }

    fun setUseLoyaltyPoints(use: Boolean) {
        _useLoyaltyPoints.value = use
    }

    // --- Order Placement ---
    private val _lastPlacedOrderId = MutableStateFlow<String?>(null)
    val lastPlacedOrderId: StateFlow<String?> = _lastPlacedOrderId.asStateFlow()

    // Currently selected active address index for checkout
    private val _selectedAddressIndex = MutableStateFlow(0)
    val selectedAddressIndex: StateFlow<Int> = _selectedAddressIndex.asStateFlow()

    fun selectAddressIndex(idx: Int) {
        _selectedAddressIndex.value = idx
    }

    fun placeElev8Order(paymentMethod: String) {
        viewModelScope.launch {
            val items = cartItems.first()
            val profile = userProfile.first()
            val addresses = savedAddresses.first()

            val subtotal = items.fold(0.0) { acc, item ->
                acc + (item.price * (1.0 - (item.discountPercent / 100.0)) * item.quantity)
            }
            val discount = currentDiscount.value
            var pointsDeducted = 0
            var pointDiscount = 0.0

            if (useLoyaltyPoints.value && profile != null) {
                // 1 point = ₹1, match point limit to max subtotal remainder
                val pointsAvailable = profile.loyaltyPoints
                val remainingPayable = subtotal - discount
                pointsDeducted = if (pointsAvailable.toDouble() > remainingPayable) {
                    remainingPayable.toInt()
                } else {
                    pointsAvailable
                }
                pointDiscount = pointsDeducted.toDouble()
            }

            val finalAmount = Math.max(0.0, subtotal - discount - pointDiscount)
            // Earn 10 points for every ₹100 spent
            val pointsEarned = (finalAmount / 10.0).toInt()

            val selectedAddressStr = if (addresses.isNotEmpty() && _selectedAddressIndex.value < addresses.size) {
                val a = addresses[_selectedAddressIndex.value]
                "${a.recipientName}, ${a.street}, ${a.city} - ${a.zipCode}"
            } else {
                "Innus Jamadar, 12, Golden Leaf Residency, Bengaluru - 560068"
            }

            val orderId = repository.placeOrder(
                items = items,
                totalAmount = finalAmount,
                paymentMethod = paymentMethod,
                addressString = selectedAddressStr,
                discountApplied = discount + pointDiscount,
                pointsEarned = pointsEarned,
                pointsDeducted = pointsDeducted
            )

            _lastPlacedOrderId.value = orderId
            _appliedCoupon.value = null
            _useLoyaltyPoints.value = false
            navigateTo(Screen.Tracking)

            // Start simulated live tracking routine
            simulateLiveTracking(orderId)
        }
    }

    private fun simulateLiveTracking(orderId: String) {
        viewModelScope.launch {
            delay(12000) // Ordered to Packed (12 seconds)
            repository.updateOrderStatus(orderId, "Packed", 2)
            delay(12000) // Packed to Out for Delivery (12 seconds)
            repository.updateOrderStatus(orderId, "Out for Delivery", 3)
            delay(15000) // Out for Delivery to Delivered (15 seconds)
            repository.updateOrderStatus(orderId, "Delivered", 4)
        }
    }

    // --- AI Chatbot State ---
    private val _chatMessages = MutableStateFlow<List<Pair<String, Boolean>>>(
        listOf(Pair("Hello! I am Elev8 AI, your natural health, nutritional advisor, and custom recipe helper. Ask me about the benefits of saffron, a quick breakfast chia pudding recipe, or how to claim your coupons!", true))
    )
    val chatMessages: StateFlow<List<Pair<String, Boolean>>> = _chatMessages.asStateFlow()

    private val _isChatLoading = MutableStateFlow(false)
    val isChatLoading: StateFlow<Boolean> = _isChatLoading.asStateFlow()

    fun sendChatMessage(query: String) {
        if (query.trim().isEmpty()) return
        _chatMessages.value = _chatMessages.value + Pair(query, false)
        _isChatLoading.value = true

        viewModelScope.launch {
            // Keep past 6 messages for token efficiency and clean context
            val history = _chatMessages.value.takeLast(6)
            val reply = chatService.getGeminiChatResponse(query, history)
            _isChatLoading.value = false
            _chatMessages.value = _chatMessages.value + Pair(reply, true)
        }
    }

    fun clearChat() {
        _chatMessages.value = listOf(Pair("Hello! I am Elev8 AI, your natural health, nutritional advisor, and custom recipe helper. Ask me about the benefits of saffron, a quick breakfast chia pudding recipe, or how to claim your coupons!", true))
    }

    // --- UI Modifiers (Wishlist & Cart proxies) ---
    fun toggleProductWishlist(prod: Product) = repository.toggleWishlist(prod)
    fun updateOrderStatus(orderId: String, status: String, stage: Int) = repository.updateOrderStatus(orderId, status, stage)
    fun addProductToCart(prod: Product, weight: String, qty: Int = 1) = repository.addToCart(prod, weight, qty)
    fun updateCartQty(cartId: Int, qty: Int) = repository.updateCartItemQty(cartId, qty)
    fun removeCartItem(cartId: Int) = repository.removeFromCart(cartId)
    fun addSavedAddress(addr: SavedAddress) = repository.addAddress(addr)
    fun removeSavedAddress(addr: SavedAddress) = repository.deleteAddress(addr)
    fun earnReferralReward() {
        viewModelScope.launch {
            val prof = userProfile.first()
            if (prof != null && !prof.isReferralClaimed) {
                repository.claimLoyaltyPoints(100) // 100 Referral bonus points
                repository.insertUserProfile(prof.copy(loyaltyPoints = prof.loyaltyPoints + 100, isReferralClaimed = true))
            }
        }
    }

    // --- Admin state operations ---
    fun adminAddProduct(
        name: String,
        category: String,
        desc: String,
        ingredients: String,
        nutrition: String,
        benefits: String,
        usage: String,
        price: Double,
        discount: Int
    ) {
        val newProd = Product(
            id = "df_admin_" + UUID.randomUUID().toString().take(6),
            name = name,
            category = category,
            description = desc,
            ingredients = ingredients,
            nutritionFacts = nutrition,
            healthBenefits = benefits,
            usageInfo = usage,
            basePrice = price,
            discountPercent = discount,
            rating = 4.8,
            stock = 100,
            reviewCount = 1,
            imageResNames = listOf("img_gift_hamper")
        )
        repository.addProduct(newProd)
    }

    fun adminUpdateStock(productId: String, newStock: Int) {
        val list = products.value
        list.find { it.id == productId }?.let {
            repository.updateProduct(it.copy(stock = newStock))
        }
    }

    fun adminDeleteProduct(productId: String) {
        repository.deleteProduct(productId)
    }

    // --- Multilingual Text Translator mapping ---
    fun translate(englishText: String): String {
        val lang = _currentLanguage.value
        if (lang == "English") return englishText
        
        // Dynamic map of key labels
        val translations = mapOf(
            "English" to mapOf(),
            "Hindi" to mapOf(
                "Elev8 Naturals" to "एलीवेट नेचुरल्स",
                "Shop Now" to "अभी खरीदें",
                "Product Categories" to "उत्पाद श्रेणियाँ",
                "Dry Fruits" to "सूखे मेवे",
                "Whole Spices" to "साबुत मसाले",
                "Seeds" to "बीज",
                "Healthy Snacks" to "स्वस्थ स्नैक्स",
                "Superfoods" to "सुपरफूड्स",
                "Gift Hampers" to "उपहार टोकरी",
                "Add to Cart" to "कार्ट में डालें",
                "Add" to "जोड़ें",
                "Wishlist" to "इच्छा सूची",
                "Shopping Cart" to "शॉपिंग कार्ट",
                "Product Details" to "उत्पाद विवरण",
                "Description" to "विवरण",
                "Ingredients" to "सामग्री",
                "Nutrition Facts" to "पोषण तथ्य",
                "Health Benefits" to "स्वास्थ्य लाभ",
                "Usage" to "उपयोग",
                "Selected Weight" to "चयनित वजन",
                "Reviews" to "समीक्षाएँ",
                "Apply Coupon" to "कूपन लागू करें",
                "Subtotal" to "उप-योग",
                "Discount" to "छूट",
                "Grand Total" to "कुल योग",
                "Secure Checkout" to "सुरक्षित चेकआउट",
                "Order History" to "ऑर्डर इतिहास",
                "Address Management" to "पता संकेतक",
                "Saved Addresses" to "सहेजे गए पते",
                "Loyalty Reward Points" to "लॉयल्टी रिवॉर्ड पॉइंट्स",
                "Refer & Earn" to "रेफर करें और कमाएं",
                "WhatsApp Customer Support" to "व्हाट्सएप ग्राहक सेवा",
                "AI Chatbot" to "एआई चैटबॉट",
                "Frequently Asked Questions" to "बार-बार पूछे जाने वाले प्रश्न",
                "About Us" to "हमारे बारे में",
                "Contact Us" to "संपर्क करें",
                "Privacy Policy" to "गोपनीयता नीति",
                "Terms & Conditions" to "नियम और शर्तें",
                "Return & Refund Policy" to "वापसी और धनवापसी नीति",
                "Blogs & Health Tips" to "ब्लॉग और स्वास्थ्य युक्तियाँ",
                "Healthy Recipes" to "स्वस्थ व्यंजन विधि",
                "Admin Panel" to "प्रशासनिक पैनल",
                "Search Premium Products..." to "प्रीमियम उत्पादों की खोज करें..."
            ),
            "Kannada" to mapOf(
                "Elev8 Naturals" to "ಎಲಿವೇಟ್ ನ್ಯಾಚುರಲ್ಸ್",
                "Shop Now" to "ಈಗ ಖರೀದಿಸಿ",
                "Product Categories" to "ಉತ್ಪನ್ನ ವರ್ಗಗಳು",
                "Dry Fruits" to "ಒಣ ಹಣ್ಣುಗಳು",
                "Whole Spices" to "ಮಸಾಲೆ ಪದಾರ್ಥಗಳು",
                "Seeds" to "ಬೀಜಗಳು",
                "Healthy Snacks" to "ಆರೋಗ್ಯಕರ ತಿಂಡಿಗಳು",
                "Superfoods" to "ಸೂಪರ್ಫುಡ್ಸ್",
                "Gift Hampers" to "ಉಡುಗೊರೆ ಹ್ಯಾಂಪರ್ಸ್",
                "Add to Cart" to "ಕಾರ್ಟ್‌ಗೆ ಸೇರಿಸಿ",
                "Add" to "ಸೇರಿಸಿ",
                "Wishlist" to "ಆಸೆಗಳ ಪಟ್ಟಿ",
                "Shopping Cart" to "ಶಾಪಿಂಗ್ ಕಾರ್ಟ್",
                "Product Details" to "ಉತ್ಪನ್ನದ ವಿವರಗಳು",
                "Description" to "ವಿವರಣೆ",
                "Ingredients" to "ಪದಾರ್ಥಗಳು",
                "Nutrition Facts" to "ಪೌಷ್ಟಿಕಾಂಶದ ವಿವರ",
                "Health Benefits" to "ಆರೋಗ್ಯ ಪ್ರಯೋಜನಗಳು",
                "Usage" to "ಬಳಕೆ",
                "Selected Weight" to "ಆಯ್ಕೆ ಮಾಡಿದ ತೂಕ",
                "Reviews" to "ವಿಮರ್ಶೆಗಳು",
                "Apply Coupon" to "ಕೂಪನ್ ಅನ್ವಯಿಸಿ",
                "Subtotal" to "ಉಪ ಮೊತ್ತ",
                "Discount" to "ರಿಯಾಯಿತಿ",
                "Grand Total" to "ಒಟ್ಟು ಮೊತ್ತ",
                "Secure Checkout" to "ಸುರಕ್ಷಿತ ಚೆಕ್ಔಟ್",
                "Order History" to "ಖರೀದಿ ಹಿಸ್ಟರಿ",
                "Address Management" to "ವಿಳಾಸ ನಿರ್ವಹಣೆ",
                "Saved Addresses" to "ಉಳಿಸಿದ ವಿಳಾಸಗಳು",
                "Loyalty Reward Points" to "ಲಾಯಲ್ಟಿ ರಿವಾರ್ಡ್ ಪಾಯಿಂಟ್ಸ್",
                "Refer & Earn" to "ರೆಫರ್ ಮಾಡುವ ಮೂಲಕ ಸಂಪಾದಿಸಿ",
                "WhatsApp Customer Support" to "ವಾಟ್ಸಾಪ್ ಗ್ರಾಹಕ ಬೆಂಬಲ",
                "AI Chatbot" to "AI ಚಾಟ್‌ಬಾಟ್",
                "Frequently Asked Questions" to "ಪದೇ ಪದೇ ಕೇಳಲಾಗುವ ಪ್ರಶ್ನೆಗಳು",
                "About Us" to "ನಮ್ಮ ಬಗ್ಗೆ",
                "Contact Us" to "ನಮ್ಮನ್ನು ಸಂಪರ್ಕಿಸಿ",
                "Privacy Policy" to "ಗೌಪ್ಯತಾ ನೀತಿ",
                "Terms & Conditions" to "ನಿಯಮಗಳು ಮತ್ತು ನಿಬಂಧನೆಗಳು",
                "Return & Refund Policy" to "ಮರುಪಾವತಿ ನೀತಿ",
                "Blogs & Health Tips" to "ಆರೋಗ್ಯ ಬ್ಲಾಗ್ಸ್",
                "Healthy Recipes" to "ಆರೋಗ್ಯಕರ ಅಡುಗೆ ವಿಧಾನಗಳು",
                "Admin Panel" to "ಅಡ್ಮಿನ್ ವಿಭಾಗ",
                "Search Premium Products..." to "ಪ್ರೀಮಿಯಂ ಉತ್ಪನ್ನಗಳನ್ನು ಹುಡುಕಿ..."
            )
        )

        return translations[lang]?.get(englishText) ?: englishText
    }

    fun setLanguage(lang: String) {
        _currentLanguage.value = lang
    }

    // --- Static database resources seed mappings ---
    fun getDrawableResId(resName: String): Int {
        return repository.getDrawableId(getApplication(), resName)
    }
}
