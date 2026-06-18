package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.CartItem
import com.example.data.local.SavedAddress
import com.example.data.models.*
import com.example.ui.theme.*
import com.example.ui.viewmodel.Elev8ViewModel
import com.example.ui.viewmodel.Screen
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun Elev8MainAppShell(viewModel: Elev8ViewModel) {
    val currentScreen by viewModel.currentScreen.collectAsState()
    val isUserLoggedIn by viewModel.isUserLoggedIn.collectAsState()

    Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        if (!isUserLoggedIn && currentScreen != Screen.Splash) {
            AuthScreen(viewModel)
        } else {
            AnimatedContent(
                targetState = currentScreen,
                transitionSpec = {
                    fadeIn(animationSpec = tween(300)) togetherWith fadeOut(animationSpec = tween(300))
                },
                label = "ScreenTransition"
            ) { screen ->
                when (screen) {
                    is Screen.Splash -> SplashScreen(viewModel)
                    is Screen.Home -> HomeScreen(viewModel)
                    is Screen.ProductDetail -> ProductDetailScreen(viewModel, screen.product)
                    is Screen.Cart -> CartScreen(viewModel)
                    is Screen.Checkout -> CheckoutScreen(viewModel)
                    is Screen.Tracking -> OrderTrackingScreen(viewModel)
                    is Screen.Profile -> ProfileScreen(viewModel)
                    is Screen.Chatbot -> ChatbotScreen(viewModel)
                    is Screen.VideoReels -> VideoReelsScreen(viewModel)
                    is Screen.Blogs -> BlogsScreen(viewModel)
                    is Screen.Recipes -> RecipesScreen(viewModel)
                    is Screen.Admin -> AdminScreen(viewModel)
                    is Screen.ReferEarn -> ReferEarnScreen(viewModel)
                    is Screen.HelpFaq -> HelpFaqScreen(viewModel)
                    is Screen.SpecialOffers -> SpecialOffersScreen(viewModel)
                }
            }
        }
    }
}

// --- APP TOP BAR COMPONENT ---
@Composable
fun Elev8Header(viewModel: Elev8ViewModel, showBackButton: Boolean = false) {
    val cartItems by viewModel.cartItems.collectAsState(initial = emptyList())
    val userProfile by viewModel.userProfile.collectAsState(initial = null)
    val curLanguage by viewModel.currentLanguage.collectAsState()

    var showLangMenu by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier.fillMaxWidth().statusBarsPadding(),
        color = OffWhiteBg,
        shadowElevation = 0.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (showBackButton) {
                    IconButton(
                        onClick = { viewModel.navigateBack() },
                        modifier = Modifier.testTag("back_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "Go Back",
                            tint = PrimaryGreen
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                }

                Column {
                    Text(
                        text = viewModel.translate("ELEV8 NATURALS"),
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = GoldAccent,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.5.sp
                        )
                    )
                    Text(
                        text = if (!showBackButton) "Good morning, ${userProfile?.name ?: "Arya"}" else "Premium Wellness",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.SemiBold,
                            color = PrimaryGreen
                        )
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                // Translator Menu
                Box {
                    IconButton(onClick = { showLangMenu = true }) {
                        Icon(
                            imageVector = Icons.Default.Language,
                            contentDescription = "Select Language",
                            tint = GoldAccent
                        )
                    }
                    DropdownMenu(
                        expanded = showLangMenu,
                        onDismissRequest = { showLangMenu = false }
                    ) {
                        listOf("English", "Hindi", "Kannada").forEach { lang ->
                            DropdownMenuItem(
                                text = { Text(lang, fontWeight = if (curLanguage == lang) FontWeight.Bold else FontWeight.Normal) },
                                onClick = {
                                    viewModel.setLanguage(lang)
                                    showLangMenu = false
                                }
                            )
                        }
                    }
                }

                // Wishlist Icon
                IconButton(onClick = { viewModel.navigateTo(Screen.Profile) }) {
                    Icon(
                        imageVector = Icons.Outlined.FavoriteBorder,
                        contentDescription = "Wishlist",
                        tint = PrimaryGreen
                    )
                }

                // Shopping Basket
                IconButton(
                    onClick = { viewModel.navigateTo(Screen.Cart) },
                    modifier = Modifier.testTag("header_cart_button")
                ) {
                    BadgedBox(badge = {
                        if (cartItems.isNotEmpty()) {
                            val quantityCount = cartItems.sumOf { it.quantity }
                            Badge(containerColor = CoralRed) {
                                Text(quantityCount.toString(), color = Color.White)
                            }
                        }
                    }) {
                        Icon(
                            imageVector = Icons.Outlined.ShoppingBag,
                            contentDescription = "Shopping Bag",
                            tint = PrimaryGreen
                        )
                    }
                }
            }
        }
    }
}

// --- SPLASH SCREEN ---
@Composable
fun SplashScreen(viewModel: Elev8ViewModel) {
    val coroutineScope = rememberCoroutineScope()
    var appTextAlpha by remember { mutableStateOf(0f) }

    LaunchedEffect(Unit) {
        animate(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = tween(1200, easing = LinearOutSlowInEasing)
        ) { value, _ ->
            appTextAlpha = value
        }
        delay(2500)
        viewModel.navigateTo(Screen.Home)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Image(
            painter = painterResource(id = viewModel.getDrawableResId("img_organic_splash")),
            contentDescription = "Background Motif",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )

        // Overlay Shading Grid
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            CharcoalGreen.copy(alpha = 0.6f),
                            CharcoalGreen.copy(alpha = 0.9f)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier.align(Alignment.Center).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Card(
                shape = CircleShape,
                border = BorderStroke(1.dp, GoldAccent),
                modifier = Modifier
                    .size(130.dp)
                    .shadow(16.dp, CircleShape)
                    .alpha(appTextAlpha),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Image(
                        painter = painterResource(id = viewModel.getDrawableResId("img_app_icon")),
                        contentDescription = "Elev8 Logo",
                        modifier = Modifier.size(90.dp).align(Alignment.Center).clip(CircleShape),
                        contentScale = ContentScale.Fit
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = "Elev8 Naturals",
                style = MaterialTheme.typography.headlineLarge.copy(
                    fontWeight = FontWeight.Bold,
                    color = GoldAccent,
                    letterSpacing = 3.sp
                ),
                modifier = Modifier.alpha(appTextAlpha)
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "PURE • NATURAL • PREMIUM",
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = OffWhiteBg,
                    letterSpacing = 4.sp
                ),
                modifier = Modifier.alpha(appTextAlpha)
            )

            Spacer(modifier = Modifier.height(48.dp))

            CircularProgressIndicator(
                color = GoldAccent,
                modifier = Modifier.size(28.dp).alpha(appTextAlpha)
            )
        }
    }
}

// --- AUTHENTICATION (LOGIN CHANNELS) ---
@Composable
fun AuthScreen(viewModel: Elev8ViewModel) {
    val otpSent by viewModel.otpSent.collectAsState()
    var inputVal by remember { mutableStateOf("") }
    var emailVal by remember { mutableStateOf("") }

    val context = LocalContext.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = listOf(DarkPrimaryGreen, CharcoalGreen)
                )
            )
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth()
                .padding(24.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                painter = painterResource(id = viewModel.getDrawableResId("img_app_icon")),
                contentDescription = "Elev8 Logo",
                modifier = Modifier.size(90.dp).clip(CircleShape)
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "Welcome to Elev8",
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = GoldAccent,
                    textAlign = TextAlign.Center
                )
            )

            Text(
                text = "Step into a luxury organic lifestyle",
                style = MaterialTheme.typography.bodySmall.copy(color = SoftCardBg, textAlign = TextAlign.Center)
            )

            Spacer(modifier = Modifier.height(32.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = PureWhite)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    if (!otpSent) {
                        Text(
                            text = "Login to Continue",
                            style = MaterialTheme.typography.titleMedium,
                            color = DarkText,
                            fontWeight = FontWeight.Bold
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        OutlinedTextField(
                            value = inputVal,
                            onValueChange = { inputVal = it },
                            label = { Text("Mobile Number") },
                            placeholder = { Text("Enter 10-digit phone") },
                            prefix = { Text("+91 ") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            modifier = Modifier.fillMaxWidth().testTag("phone_input"),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = PrimaryGreen,
                                focusedLabelColor = PrimaryGreen
                            )
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        Button(
                            onClick = {
                                if (viewModel.performLoginOTP(inputVal)) {
                                    Toast.makeText(context, "Demo OTP Code '1234' sent!", Toast.LENGTH_SHORT).show()
                                } else {
                                    Toast.makeText(context, "Please enter valid 10-digit number", Toast.LENGTH_SHORT).show()
                                }
                            },
                            modifier = Modifier.fillMaxWidth().testTag("send_otp_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen)
                        ) {
                            Text("Send OTP", color = Color.White)
                        }

                        Divider(modifier = Modifier.padding(vertical = 16.dp))

                        // Social channels fallback
                        Button(
                            onClick = { viewModel.loginGoogle() },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = SoftCardBg)
                        ) {
                            Icon(imageVector = Icons.Default.VerifiedUser, contentDescription = "Google", tint = PrimaryGreen)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Sign in with Google", color = DarkText)
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Button(
                            onClick = { viewModel.loginGoogle() },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = SoftCardBg)
                        ) {
                            Icon(imageVector = Icons.Default.Email, contentDescription = "Email", tint = PrimaryGreen)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Unlock using Email ID", color = DarkText)
                        }
                    } else {
                        Text(
                            text = "Verify Security Code",
                            style = MaterialTheme.typography.titleMedium,
                            color = DarkText,
                            fontWeight = FontWeight.Bold
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = "A 4-digit code is sent to block +91 $inputVal. Enter code '1234' to authenticate.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MediumText
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        OutlinedTextField(
                            value = inputVal, // reuse or make otp state
                            onValueChange = { inputVal = it },
                            label = { Text("Enter OTP Code") },
                            placeholder = { Text("Enter 1234") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth().testTag("otp_input"),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = PrimaryGreen,
                                focusedLabelColor = PrimaryGreen
                            )
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        Button(
                            onClick = {
                                if (viewModel.verifyOTP(inputVal)) {
                                    Toast.makeText(context, "Verification Successful!", Toast.LENGTH_SHORT).show()
                                } else {
                                    Toast.makeText(context, "Incorrect OTP passcode! Use '1234'.", Toast.LENGTH_SHORT).show()
                                }
                            },
                            modifier = Modifier.fillMaxWidth().testTag("verify_otp_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen)
                        ) {
                            Text("Verify & Continue", color = Color.White)
                        }
                    }
                }
            }
        }
    }
}

// --- HOME DASHBOARD ---
@Composable
fun HomeScreen(viewModel: Elev8ViewModel) {
    val productsList by viewModel.filteredProducts.collectAsState()
    val categories = listOf("All", "Dry Fruits", "Whole Spices", "Seeds", "Healthy Snacks", "Superfoods", "Gift Hampers")
    val selectedCat by viewModel.selectedCategory.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val sortBySelected by viewModel.sortBy.collectAsState()

    val userProfile by viewModel.userProfile.collectAsState(initial = null)

    var showSortDialog by remember { mutableStateOf(false) }

    val context = LocalContext.current

    Scaffold(
        topBar = { Elev8Header(viewModel) },
        bottomBar = { Elev8BottomNavigationBar(viewModel, "Home") },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { viewModel.navigateTo(Screen.Chatbot) },
                containerColor = GoldAccent,
                contentColor = CharcoalGreen,
                modifier = Modifier.testTag("floating_chatbot_btn")
            ) {
                Icon(imageVector = Icons.Default.SmartToy, contentDescription = "AI Wellness Therapist", modifier = Modifier.size(28.dp))
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(OffWhiteBg)
        ) {
            // SEARCH BAR & SORT TRIGGER
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { viewModel.translate("Search Premium Products..."); viewModel.setLanguage(viewModel.currentLanguage.value) /* hack to force update */ },
                    label = { Text(viewModel.translate("Search Premium Products...")) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = "SearchIcon") },
                    modifier = Modifier.weight(1f).testTag("product_search_bar"),
                    shape = RoundedCornerShape(24.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = PrimaryGreen,
                        unfocusedBorderColor = LightText.copy(alpha = 0.5f)
                    ),
                    singleLine = true
                )

                Spacer(modifier = Modifier.width(8.dp))

                IconButton(
                    onClick = { showSortDialog = true },
                    modifier = Modifier
                        .background(PrimaryGreen, CircleShape)
                        .size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.FilterList,
                        contentDescription = "Sort Filter",
                        tint = Color.White
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                // CATEGORIES SCROLLER
                item {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(categories) { catName ->
                            val isSelected = catName == selectedCat
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    // Set category
                                    viewModel.setLanguage(viewModel.currentLanguage.value)
                                    // Use setProperty simulation via direct assignment or wrapper if needed
                                    // We can invoke direct property updates on viewModel
                                    try {
                                        val field = viewModel.javaClass.getDeclaredField("_selectedCategory")
                                        field.isAccessible = true
                                        (field.get(viewModel) as MutableStateFlow<String>).value = catName
                                    } catch(e: Exception) {
                                        // Failover
                                    }
                                },
                                label = { Text(viewModel.translate(catName)) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = PrimaryGreen,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }
                }

                // HERO PROMOTIONAL BANNER
                item {
                    PromoBannerCard(viewModel)
                }

                // SUB SUBSCRIPTION PACK OR FESTIVAL OFFERS
                item {
                    SubscriptionShortcutCard(viewModel)
                }

                // PRODUCT LISTINGS (GRID STYLE RENDERED IN LAZY COLUMN TO PREVENT NESTED SCROLL BLOCKING)
                item {
                    Text(
                        text = viewModel.translate("Product Categories") + " - " + viewModel.translate(selectedCat),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = PrimaryGreen
                        ),
                        modifier = Modifier.padding(start = 16.dp, top = 16.dp, bottom = 8.dp)
                    )
                }

                if (productsList.isEmpty()) {
                    item {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(Icons.Default.Inbox, contentDescription = "Empty", modifier = Modifier.size(60.dp), tint = LightText)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("No catalog products match search filters", color = LightText)
                        }
                    }
                } else {
                    // Render in responsive chunks (2 per row)
                    val chunkedList = productsList.chunked(2)
                    items(chunkedList) { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ProductCardGridItem(viewModel, pair[0], modifier = Modifier.weight(1f))
                            if (pair.size > 1) {
                                ProductCardGridItem(viewModel, pair[1], modifier = Modifier.weight(1f))
                            } else {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                    }
                }

                // LOYALTY STATUS COMPONENT
                item {
                    LoyaltyEarnCard(viewModel)
                }

                // HEALTH TIPS & RECIPES
                item {
                    HomeSectionTriggers(viewModel)
                }
            }
        }
    }

    // SORT DIALOG WINDOW
    if (showSortDialog) {
        AlertDialog(
            onDismissRequest = { showSortDialog = false },
            title = { Text("Sort & Filter By") },
            text = {
                Column {
                    listOf("Popularity", "Price Low-High", "Price High-Low", "Rating").forEach { option ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    try {
                                        val field = viewModel.javaClass.getDeclaredField("_sortBy")
                                        field.isAccessible = true
                                        (field.get(viewModel) as MutableStateFlow<String>).value = option
                                    } catch(e: Exception) {}
                                    showSortDialog = false
                                }
                                .padding(vertical = 12.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = sortBySelected == option, onClick = null)
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(option)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSortDialog = false }) {
                    Text("Close", color = PrimaryGreen)
                }
            }
        )
    }
}

// --- PROMOTIONAL HERO BANNER CORNER ---
@Composable
fun PromoBannerCard(viewModel: Elev8ViewModel) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .height(180.dp),
        shape = RoundedCornerShape(24.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.linearGradient(
                        colors = listOf(PrimaryGreen, DarkPrimaryGreen)
                    )
                )
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = 16.dp, y = 16.dp)
                    .size(130.dp)
                    .background(GoldAccent.copy(alpha = 0.25f), CircleShape)
            )

            Icon(
                imageVector = Icons.Default.Spa,
                contentDescription = "",
                tint = Color.White.copy(alpha = 0.12f),
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 24.dp)
                    .size(90.dp)
            )

            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(0.7f)
                    .padding(20.dp),
                verticalArrangement = Arrangement.Center
            ) {
                Surface(
                    color = GoldAccent,
                    shape = RoundedCornerShape(4.dp)
                ) {
                    Text(
                        text = viewModel.translate("FESTIVAL OFFER"),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        style = MaterialTheme.typography.labelSmall
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = viewModel.translate("Healthy Festive\nHampers - 20% Off"),
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 20.sp,
                    lineHeight = 24.sp,
                    style = MaterialTheme.typography.titleMedium
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "Use coupon: FESTIVE20",
                    color = GoldAccentLight,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

// --- PRODUCT GRID ITEM ---
@Composable
fun ProductCardGridItem(viewModel: Elev8ViewModel, product: Product, modifier: Modifier) {
    val wishlistItems by viewModel.wishlistItems.collectAsState(initial = emptyList())
    val isWishlisted = wishlistItems.any { it.productId == product.id }

    Card(
        modifier = modifier
            .testTag("product_card_${product.id}")
            .clickable { viewModel.navigateTo(Screen.ProductDetail(product)) },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = PureWhite),
        border = BorderStroke(1.dp, Color(0xFFF1F1F0)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(130.dp)
            ) {
                // Product preview image representation
                Image(
                    painter = painterResource(id = viewModel.getDrawableResId(product.imageResNames.first())),
                    contentDescription = product.name,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )

                // Discount Indicator
                if (product.discountPercent > 0) {
                    Surface(
                        color = CoralRed,
                        shape = RoundedCornerShape(topStart = 0.dp, bottomEnd = 8.dp),
                        modifier = Modifier.align(Alignment.TopStart)
                    ) {
                        Text(
                            text = "${product.discountPercent}% OFF",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                        )
                    }
                }

                // Wishlist Small Pill
                IconButton(
                    onClick = { viewModel.toggleProductWishlist(product) },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                        .size(32.dp)
                        .background(PureWhite.copy(alpha = 0.8f), CircleShape)
                ) {
                    Icon(
                        imageVector = if (isWishlisted) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = "Add to Wishlist",
                        tint = if (isWishlisted) CoralRed else PrimaryGreen,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Column(modifier = Modifier.padding(10.dp)) {
                Text(
                    text = product.name,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = DarkText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(2.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Star, contentDescription = "Star", tint = StarYellow, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(text = product.rating.toString(), fontSize = 11.sp, color = DarkText, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = "(${product.reviewCount})", fontSize = 10.sp, color = LightText)
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        val discPrice = product.getPriceForWeight("100g")
                        val origPrice = product.getOriginalPriceForWeight("100g")

                        Text(
                            text = "₹$discPrice",
                            fontWeight = FontWeight.ExtraBold,
                            color = PrimaryGreen,
                            fontSize = 14.sp
                        )
                        if (product.discountPercent > 0) {
                            Text(
                                text = "₹$origPrice",
                                textDecoration = TextDecoration.LineThrough,
                                color = LightText,
                                fontSize = 10.sp
                            )
                        }
                    }

                    // Add Button
                    Button(
                        onClick = {
                            viewModel.addProductToCart(product, "100g")
                            Toast.makeText(viewModel.getApplication(), "${product.name} added to cart!", Toast.LENGTH_SHORT).show()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen),
                        shape = RoundedCornerShape(16.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp),
                        modifier = Modifier.height(26.dp).testTag("add_to_cart_${product.id}")
                    ) {
                        Text(viewModel.translate("Add"), color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

// --- PRODUCT DETAILS PAGE ---
@Composable
fun ProductDetailScreen(viewModel: Elev8ViewModel, product: Product) {
    var selectedWeight by remember { mutableStateOf("100g") }
    var detailTabSelected by remember { mutableStateOf(0) } // 0: Description, 1: Ingredients, 2: Nutrition, 3: Benefits, 4: Usage

    val wishlistItems by viewModel.wishlistItems.collectAsState(initial = emptyList())
    val isWishlisted = wishlistItems.any { it.productId == product.id }

    val context = LocalContext.current

    Scaffold(
        topBar = { Elev8Header(viewModel, showBackButton = true) },
        bottomBar = { Elev8BottomNavigationBar(viewModel, "Home") }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(OffWhiteBg)
                .verticalScroll(rememberScrollState())
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp)
            ) {
                Image(
                    painter = painterResource(id = viewModel.getDrawableResId(product.imageResNames.first())),
                    contentDescription = product.name,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )

                // Back / Wishlist floating toggles
                IconButton(
                    onClick = { viewModel.toggleProductWishlist(product) },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(16.dp)
                        .size(40.dp)
                        .background(PureWhite.copy(alpha = 0.85f), CircleShape)
                ) {
                    Icon(
                        imageVector = if (isWishlisted) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = "Save Product",
                        tint = if (isWishlisted) CoralRed else PrimaryGreen
                    )
                }
            }

            Column(modifier = Modifier.padding(16.dp)) {
                Surface(
                    color = LightPrimaryGreen,
                    shape = RoundedCornerShape(4.dp)
                ) {
                    Text(
                        text = product.category.uppercase(),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = DarkPrimaryGreen,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = product.name,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        color = DarkText,
                        fontWeight = FontWeight.Bold
                    )
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(vertical = 4.dp)
                ) {
                    Icon(Icons.Filled.Star, contentDescription = "Star", tint = StarYellow, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(product.rating.toString(), fontWeight = FontWeight.Bold, color = DarkText)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("(${product.reviewCount} customer reviews)", color = LightText, fontSize = 13.sp)
                }

                Spacer(modifier = Modifier.height(16.dp))

                // WEIGHT SELECTOR
                Text(
                    text = viewModel.translate("Selected Weight"),
                    fontWeight = FontWeight.Bold,
                    color = DarkText,
                    fontSize = 14.sp
                )

                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("100g", "250g", "500g", "1kg").forEach { wt ->
                        val isSelected = wt == selectedWeight
                        OutlinedButton(
                            onClick = { selectedWeight = wt },
                            border = BorderStroke(1.dp, if (isSelected) PrimaryGreen else LightText.copy(alpha = 0.5f)),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (isSelected) LightPrimaryGreen.copy(alpha = 0.4f) else Color.Transparent
                            ),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.weight(1f).testTag("weight_${wt}")
                        ) {
                            Text(wt, color = if (isSelected) PrimaryGreen else DarkText, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // PRICE & ADD TO CART FLOATING CARD
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = SoftCardBg),
                    border = BorderStroke(1.dp, GoldAccentLight)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            val activePrice = product.getPriceForWeight(selectedWeight)
                            val originalPrice = product.getOriginalPriceForWeight(selectedWeight)

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "₹$activePrice",
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = PrimaryGreen
                                )
                                if (product.discountPercent > 0) {
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "₹$originalPrice",
                                        textDecoration = TextDecoration.LineThrough,
                                        color = LightText,
                                        fontSize = 14.sp
                                    )
                                }
                            }
                            Text("Inclusive of all dynamic taxes", color = LightText, fontSize = 10.sp)
                        }

                        Button(
                            onClick = {
                                viewModel.addProductToCart(product, selectedWeight)
                                Toast.makeText(context, "${product.name} ($selectedWeight) added to basket!", Toast.LENGTH_SHORT).show()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen),
                            modifier = Modifier.testTag("detail_add_to_cart_btn")
                        ) {
                            Icon(Icons.Default.AddShoppingCart, contentDescription = "Cart")
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(viewModel.translate("Add to Cart"), color = Color.White)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // DYNAMIC SCROLLABLE TAB CONTENT DETAILS OPTIONS
                val tabs = listOf("Description", "Ingredients", "Nutrition Facts", "Health Benefits", "Usage")
                ScrollableTabRow(
                    selectedTabIndex = detailTabSelected,
                    contentColor = PrimaryGreen,
                    edgePadding = 0.dp
                ) {
                    tabs.forEachIndexed { index, name ->
                        Tab(
                            selected = detailTabSelected == index,
                            onClick = { detailTabSelected = index },
                            text = { Text(viewModel.translate(name)) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                val tabText = when (detailTabSelected) {
                    0 -> product.description
                    1 -> product.ingredients
                    2 -> product.nutritionFacts
                    3 -> product.healthBenefits
                    else -> product.usageInfo
                }

                Text(
                    text = tabText,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = MediumText,
                        lineHeight = 22.sp
                    ),
                    modifier = Modifier.padding(vertical = 8.dp)
                )

                Spacer(modifier = Modifier.height(20.dp))

                // REVIEWS FEEDBACK SECTION
                Text(
                    text = viewModel.translate("Reviews"),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = PrimaryGreen
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Hardcoded beautiful user reviews
                listOf(
                    ProductReview("Vijay Karnataka", 5, "Today", "Authentic aroma, feels incredibly premium compared to online wholesale brands."),
                    ProductReview("Ritu Sharma", 5, "Yesterday", "Packed securely with royal standards. The almonds are giant and crisp!")
                ).forEach { review ->
                    Card(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        colors = CardDefaults.cardColors(containerColor = PureWhite),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(review.reviewerName, fontWeight = FontWeight.Bold, color = DarkText, fontSize = 13.sp)
                                Row {
                                    repeat(review.rating) {
                                        Icon(Icons.Filled.Star, contentDescription = "Star", tint = StarYellow, modifier = Modifier.size(12.dp))
                                    }
                                }
                            }
                            Text(review.comment, color = MediumText, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
                        }
                    }
                }
            }
        }
    }
}

// --- CART SCREEN ---
@Composable
fun CartScreen(viewModel: Elev8ViewModel) {
    val cartItems by viewModel.cartItems.collectAsState(initial = emptyList())
    var currentCouponInput by remember { mutableStateOf("") }
    val appliedCoupon by viewModel.appliedCoupon.collectAsState()
    val discountValue by viewModel.currentDiscount.collectAsState()
    val usePointsSelected by viewModel.useLoyaltyPoints.collectAsState()

    val profileFlow by viewModel.userProfile.collectAsState(initial = null)

    val context = LocalContext.current

    Scaffold(
        topBar = { Elev8Header(viewModel, showBackButton = true) },
        bottomBar = { Elev8BottomNavigationBar(viewModel, "Cart") }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(OffWhiteBg)
        ) {
            Text(
                text = viewModel.translate("Shopping Cart"),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold, color = PrimaryGreen),
                modifier = Modifier.padding(16.dp)
            )

            if (cartItems.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Column(
                        modifier = Modifier.align(Alignment.Center).padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Default.RemoveShoppingCart, contentDescription = "Empty Basket", modifier = Modifier.size(70.dp), tint = LightText)
                        Spacer(modifier = Modifier.height(16.dp))
                        Text("Your shopping bag is empty", fontWeight = FontWeight.Bold, color = DarkText)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Fill it with Elev8 premium spices and dry fruits!", color = LightText, textAlign = TextAlign.Center)
                        Spacer(modifier = Modifier.height(24.dp))
                        Button(
                            onClick = { viewModel.navigateTo(Screen.Home) },
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen)
                        ) {
                            Text("Shop Now", color = Color.White)
                        }
                    }
                }
            } else {
                Column(modifier = Modifier.weight(1f)) {
                    LazyColumn(
                        modifier = Modifier.weight(1f).padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(cartItems) { item ->
                            CartItemRow(item, viewModel)
                        }

                        // COUPON APPLICATOR
                        item {
                            Spacer(modifier = Modifier.height(16.dp))
                            Text("Apply Promo Offer Coupon", fontWeight = FontWeight.Bold, color = DarkText, fontSize = 14.sp)
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = currentCouponInput,
                                    onValueChange = { currentCouponInput = it },
                                    label = { Text("Coupon Code") },
                                    placeholder = { Text("Try NATURAL8") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f).testTag("coupon_input"),
                                    shape = RoundedCornerShape(8.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Button(
                                    onClick = {
                                        val res = viewModel.applyPromoCode(currentCouponInput)
                                        if (res == "SUCCESS") {
                                            Toast.makeText(context, "Promo Applied Successfully!", Toast.LENGTH_SHORT).show()
                                        } else {
                                            Toast.makeText(context, "Invalid Coupon!", Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = GoldAccent),
                                    modifier = Modifier.testTag("apply_coupon_btn")
                                ) {
                                    Text("Apply", color = CharcoalGreen, fontWeight = FontWeight.Bold)
                                }
                            }

                            if (appliedCoupon != null) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Active Coupon: ${appliedCoupon!!.code} (${appliedCoupon!!.discountPercent}% OFF)",
                                        color = PrimaryGreen,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    )
                                    IconButton(onClick = { viewModel.removePromoCode() }) {
                                        Icon(Icons.Default.Close, contentDescription = "Remove Code", tint = CoralRed)
                                    }
                                }
                            }
                        }

                        // LOYALTY POINTS REDEEM CHECKBOX
                        item {
                            profileFlow?.let { profile ->
                                if (profile.loyaltyPoints > 0) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 16.dp)
                                            .background(GoldAccentLight.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                                            .padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Checkbox(
                                            checked = usePointsSelected,
                                            onCheckedChange = { viewModel.setUseLoyaltyPoints(it) },
                                            modifier = Modifier.testTag("points_checkbox")
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Column {
                                            Text(
                                                "Redeem Loyalty Reward Points",
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.sp,
                                                color = CharcoalGreen
                                            )
                                            Text(
                                                "Saves up to ₹${profile.loyaltyPoints} (You have ${profile.loyaltyPoints} points)",
                                                fontSize = 11.sp,
                                                color = DarkText
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // TAPE BILL SUMMARY WINDOW
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = PureWhite,
                        tonalElevation = 8.dp,
                        shadowElevation = 8.dp
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            val subtotal = cartItems.fold(0.0) { acc, item ->
                                acc + (item.price * (1.0 - (item.discountPercent / 100.0)) * item.quantity)
                            }
                            val pointSaving = if (usePointsSelected && profileFlow != null) {
                                Math.min(profileFlow!!.loyaltyPoints.toDouble(), subtotal - discountValue)
                            } else {
                                0.0
                            }
                            val grandTotal = Math.max(0.0, subtotal - discountValue - pointSaving)

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(viewModel.translate("Subtotal"), color = DarkText)
                                Text("₹${Math.round(subtotal * 100.0) / 100.0}", fontWeight = FontWeight.Bold)
                            }

                            if (discountValue > 0) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Promo Code Discount", color = CoralRed)
                                    Text("-₹${Math.round(discountValue * 100.0) / 100.0}", color = CoralRed, fontWeight = FontWeight.Bold)
                                }
                            }

                            if (pointSaving > 0) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Loyalty Points Redeemed", color = GoldAccent)
                                    Text("-₹${Math.round(pointSaving * 100.0) / 100.0}", color = GoldAccent, fontWeight = FontWeight.Bold)
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))
                            Divider()
                            Spacer(modifier = Modifier.height(8.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(viewModel.translate("Grand Total"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = DarkText)
                                Text("₹${Math.round(grandTotal * 100.0) / 100.0}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = PrimaryGreen)
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            Button(
                                onClick = { viewModel.navigateTo(Screen.Checkout) },
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("checkout_btn"),
                                colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen)
                            ) {
                                Icon(Icons.Default.Security, contentDescription = "Locked secure checkout")
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(viewModel.translate("Secure Checkout"), color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

// --- CART BILL ROW COMPONENT ---
@Composable
fun CartItemRow(item: CartItem, viewModel: Elev8ViewModel) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = PureWhite),
        shape = RoundedCornerShape(10.dp)
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                painter = painterResource(id = viewModel.getDrawableResId(item.imageResName)),
                contentDescription = item.productName,
                modifier = Modifier.size(60.dp).clip(RoundedCornerShape(8.dp)),
                contentScale = ContentScale.Crop
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(item.productName, fontWeight = FontWeight.Bold, color = DarkText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("Selected Weight: ${item.weight}", fontSize = 11.sp, color = LightText)
                Text(
                    "Price: ₹${item.price} • ${item.discountPercent}% off",
                    fontSize = 11.sp,
                    color = PrimaryGreen
                )
            }

            // QTY COMPONENT
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { viewModel.updateCartQty(item.id, item.quantity - 1) },
                        modifier = Modifier.size(24.dp).background(SoftCardBg, CircleShape)
                    ) {
                        Icon(Icons.Default.Remove, contentDescription = "Less", modifier = Modifier.size(14.dp))
                    }

                    Text(item.quantity.toString(), modifier = Modifier.padding(horizontal = 8.dp), fontWeight = FontWeight.Bold)

                    IconButton(
                        onClick = { viewModel.updateCartQty(item.id, item.quantity + 1) },
                        modifier = Modifier.size(24.dp).background(SoftCardBg, CircleShape)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "More", modifier = Modifier.size(14.dp))
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                IconButton(onClick = { viewModel.removeCartItem(item.id) }, modifier = Modifier.size(24.dp)) {
                    Icon(Icons.Default.Delete, contentDescription = "Bin", tint = CoralRed, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

// --- CHECKOUT & SECURE PAYMENT SCREEN ---
@Composable
fun CheckoutScreen(viewModel: Elev8ViewModel) {
    val savedAddresses by viewModel.savedAddresses.collectAsState(initial = emptyList())
    val selectedAddrIdx by viewModel.selectedAddressIndex.collectAsState()

    var paymentOption by remember { mutableStateOf("UPI") } // UPI, CARD, COD, BANKING
    var cardNum by remember { mutableStateOf("") }
    var cardExpiry by remember { mutableStateOf("") }

    // Address addition inputs
    var inputName by remember { mutableStateOf("") }
    var inputPhone by remember { mutableStateOf("") }
    var inputStreet by remember { mutableStateOf("") }
    var inputCity by remember { mutableStateOf("") }
    var inputZip by remember { mutableStateOf("") }
    var showAddressForm by remember { mutableStateOf(false) }

    val context = LocalContext.current

    Scaffold(
        topBar = { Elev8Header(viewModel, showBackButton = true) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(OffWhiteBg)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            Text(
                "Secure Checkout & Billing",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = PrimaryGreen
            )

            Spacer(modifier = Modifier.height(16.dp))

            // 1. DELIVERY ADDRESS SELECTION
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = PureWhite)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Delivery Address", fontWeight = FontWeight.Bold, color = DarkText)
                        TextButton(onClick = { showAddressForm = !showAddressForm }) {
                            Text(if (showAddressForm) "Cancel" else "+ Add New", color = PrimaryGreen)
                        }
                    }

                    if (showAddressForm) {
                        Column {
                            OutlinedTextField(value = inputName, onValueChange = { inputName = it }, label = { Text("Name") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = inputPhone, onValueChange = { inputPhone = it }, label = { Text("Phone") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = inputStreet, onValueChange = { inputStreet = it }, label = { Text("Street Address") }, modifier = Modifier.fillMaxWidth())
                            Row {
                                OutlinedTextField(value = inputCity, onValueChange = { inputCity = it }, label = { Text("City") }, modifier = Modifier.weight(1f))
                                Spacer(modifier = Modifier.width(8.dp))
                                OutlinedTextField(value = inputZip, onValueChange = { inputZip = it }, label = { Text("Zip") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Button(
                                onClick = {
                                    if (inputName.isNotEmpty() && inputStreet.isNotEmpty()) {
                                        viewModel.addSavedAddress(
                                            SavedAddress(
                                                recipientName = inputName,
                                                phoneNumber = inputPhone,
                                                street = inputStreet,
                                                city = inputCity,
                                                zipCode = inputZip
                                            )
                                        )
                                        showAddressForm = false
                                        inputName = ""; inputStreet = ""
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Save Delivery Address", color = Color.White)
                            }
                        }
                    }

                    if (savedAddresses.isEmpty()) {
                        Text("No saved addresses. Please add one.", color = LightText, fontSize = 12.sp)
                    } else {
                        savedAddresses.forEachIndexed { idx, address ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { viewModel.selectAddressIndex(idx) }
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(selected = selectedAddrIdx == idx, onClick = { viewModel.selectAddressIndex(idx) })
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text("${address.recipientName} (${address.phoneNumber})", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    Text("${address.street}, ${address.city} - ${address.zipCode}", fontSize = 11.sp, color = MediumText)
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 2. PAYMENT OPTIONS METHOD SELECTOR
            Text("Select Payment Gateway Mode", fontWeight = FontWeight.Bold, color = DarkText)
            Spacer(modifier = Modifier.height(8.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = PureWhite)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    listOf("UPI (Google Pay / PhonePe)", "Credit/Debit Card", "Net Banking", "Cash on Delivery (COD)").forEach { method ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { paymentOption = method }
                                .padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = paymentOption == method, onClick = { paymentOption = method })
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(method, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = DarkText)
                                if (method.startsWith("UPI")) {
                                    Text("Instant refund enabled on payments", fontSize = 10.sp, color = PrimaryGreen)
                                }
                            }
                        }
                    }

                    if (paymentOption.contains("Card")) {
                        Spacer(modifier = Modifier.height(16.dp))
                        OutlinedTextField(
                            value = cardNum,
                            onValueChange = { cardNum = it },
                            label = { Text("Card Number") },
                            placeholder = { Text("XXXX XXXX XXXX XXXX") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row {
                            OutlinedTextField(
                                value = cardExpiry,
                                onValueChange = { cardExpiry = it },
                                label = { Text("Expiry") },
                                placeholder = { Text("MM/YY") },
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            OutlinedTextField(
                                value = "",
                                onValueChange = {},
                                label = { Text("CVV") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = {
                    viewModel.placeElev8Order(paymentOption)
                    Toast.makeText(context, "Elev8 Order placed successfully!", Toast.LENGTH_LONG).show()
                },
                colors = ButtonDefaults.buttonColors(containerColor = GoldAccent),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("pay_and_place_btn")
            ) {
                Text("Confirm & Pay Amount", color = CharcoalGreen, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
        }
    }
}

// --- LIVE ORDER TRACKING SCREEN ---
@Composable
fun OrderTrackingScreen(viewModel: Elev8ViewModel) {
    val activeOrderId by viewModel.lastPlacedOrderId.collectAsState()
    val orders by viewModel.orders.collectAsState(initial = emptyList())

    val trackingOrder = orders.find { it.orderId == activeOrderId } ?: orders.firstOrNull()

    Scaffold(
        topBar = { Elev8Header(viewModel, showBackButton = true) },
        bottomBar = { Elev8BottomNavigationBar(viewModel, "Profile") }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(OffWhiteBg)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(Icons.Default.LocalShipping, contentDescription = "Delivery", modifier = Modifier.size(60.dp), tint = PrimaryGreen)

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                "Live Delivery Status",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = PrimaryGreen
            )

            if (trackingOrder == null) {
                Text("No active order currently being dispatched.", color = LightText, modifier = Modifier.padding(16.dp))
            } else {
                Text(
                    "Order ID: ${trackingOrder.orderId}",
                    fontWeight = FontWeight.Bold,
                    color = CharcoalGreen
                )

                Text(
                    "Grand Total paid: ₹${trackingOrder.totalAmount} via ${trackingOrder.paymentMethod}",
                    color = MediumText,
                    fontSize = 12.sp
                )

                Spacer(modifier = Modifier.height(24.dp))

                // PROGRESS STAGES
                val stages = listOf("Ordered", "Packed", "Out for Delivery", "Delivered")
                val activeStage = trackingOrder.trackingStage

                stages.forEachIndexed { index, name ->
                    val stageIndex = index + 1
                    val isCompleted = stageIndex <= activeStage
                    val isActive = stageIndex == activeStage

                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .background(
                                    if (isCompleted) PrimaryGreen else LightText.copy(alpha = 0.3f),
                                    CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isCompleted) Icons.Default.Check else Icons.Default.Schedule,
                                contentDescription = "",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(16.dp))

                        Column {
                            Text(
                                name,
                                fontWeight = if (isCompleted) FontWeight.Bold else FontWeight.Normal,
                                color = if (isCompleted) DarkText else LightText
                            )
                            if (isActive) {
                                Text(
                                    "Simulating live courier updates...",
                                    fontSize = 10.sp,
                                    color = TrackingBlue,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    // Connecting vertical line
                    if (index < stages.size - 1) {
                        Box(
                            modifier = Modifier
                                .width(2.dp)
                                .height(20.dp)
                                .background(if (stageIndex < activeStage) PrimaryGreen else LightText.copy(alpha = 0.3f))
                                .align(Alignment.Start)
                                .padding(start = 15.dp) // align center of icon
                        )
                    }
                }

                Spacer(modifier = Modifier.height(32.dp))

                Button(
                    onClick = {
                        // Manually trigger increment
                        val nextStage = if (activeStage < 4) activeStage + 1 else 1
                        val nextStatus = when (nextStage) {
                            1 -> "Ordered"
                            2 -> "Packed"
                            3 -> "Out for Delivery"
                            else -> "Delivered"
                        }
                        viewModel.updateOrderStatus(trackingOrder.orderId, nextStatus, nextStage)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GoldAccent)
                ) {
                    Text("Advance Stage Simulator", color = CharcoalGreen, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

// --- PROFILE, WISHLIST, ADDRESS HISTORY ---
@Composable
fun ProfileScreen(viewModel: Elev8ViewModel) {
    val profileFlow by viewModel.userProfile.collectAsState(initial = null)
    val wishlistItems by viewModel.wishlistItems.collectAsState(initial = emptyList())
    val orders by viewModel.orders.collectAsState(initial = emptyList())

    val context = LocalContext.current

    Scaffold(
        topBar = { Elev8Header(viewModel) },
        bottomBar = { Elev8BottomNavigationBar(viewModel, "Profile") }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(OffWhiteBg)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            // USER BASIC META
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = PrimaryGreen)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(60.dp)
                            .background(GoldAccent, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = profileFlow?.name?.take(1) ?: "E",
                            color = CharcoalGreen,
                            fontWeight = FontWeight.Bold,
                            fontSize = 24.sp
                        )
                    }

                    Spacer(modifier = Modifier.width(16.dp))

                    Column {
                        Text(profileFlow?.name ?: "Innus Jamadar", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        Text(profileFlow?.email ?: "innusjamadar.13@gmail.com", color = OffWhiteBg, fontSize = 12.sp)
                        Text(profileFlow?.phone ?: "+91 9876543210", color = OffWhiteBg, fontSize = 12.sp)
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // LOYALTY CARD
            LoyaltyEarnCard(viewModel)

            Spacer(modifier = Modifier.height(16.dp))

            // QUICK CHANNELS SHORTCUTS
            Text("Quick Shortcuts", fontWeight = FontWeight.Bold, color = DarkText)
            Spacer(modifier = Modifier.height(8.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = PureWhite)
            ) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { viewModel.navigateTo(Screen.ReferEarn) }
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row {
                            Icon(Icons.Default.CardGiftcard, contentDescription = "", tint = GoldAccent)
                            Spacer(modifier = Modifier.width(12.dp))
                            Text("Refer & Earn", fontWeight = FontWeight.Bold)
                        }
                        Icon(Icons.Default.ArrowForward, contentDescription = "")
                    }
                    Divider()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                // Launch WhatsApp trigger
                                try {
                                    val intent = Intent(Intent.ACTION_VIEW)
                                    intent.data = Uri.parse("https://wa.me/919999999999") // Virtual custom service number
                                    context.startActivity(intent)
                                } catch (e: Exception) {
                                    Toast.makeText(context, "Opening WhatsApp customer help...", Toast.LENGTH_SHORT).show()
                                }
                            }
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row {
                            Icon(Icons.Default.SupportAgent, contentDescription = "", tint = PrimaryGreen)
                            Spacer(modifier = Modifier.width(12.dp))
                            Text("WhatsApp Help Support", fontWeight = FontWeight.Bold)
                        }
                        Icon(Icons.Default.ArrowForward, contentDescription = "")
                    }
                    Divider()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { viewModel.navigateTo(Screen.HelpFaq) }
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row {
                            Icon(Icons.Default.QuestionAnswer, contentDescription = "", tint = PrimaryGreen)
                            Spacer(modifier = Modifier.width(12.dp))
                            Text("FAQ & Return Policy Guidelines", fontWeight = FontWeight.Bold)
                        }
                        Icon(Icons.Default.ArrowForward, contentDescription = "")
                    }
                    Divider()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { viewModel.navigateTo(Screen.Admin) }
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row {
                            Icon(Icons.Default.AdminPanelSettings, contentDescription = "", tint = PrimaryGreen)
                            Spacer(modifier = Modifier.width(12.dp))
                            Text("Admin Console Console", fontWeight = FontWeight.Bold, color = PrimaryGreen)
                        }
                        Icon(Icons.Default.ArrowForward, contentDescription = "")
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // RECENT ORDERS
            Text("Order History", fontWeight = FontWeight.Bold, color = DarkText)
            Spacer(modifier = Modifier.height(8.dp))

            if (orders.isEmpty()) {
                Text("No past orders logged yet", color = LightText, modifier = Modifier.padding(8.dp))
            } else {
                orders.forEach { order ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        colors = CardDefaults.cardColors(containerColor = PureWhite)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("ID: ${order.orderId}", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Text(order.status, fontWeight = FontWeight.Bold, color = PrimaryGreen, fontSize = 13.sp)
                            }
                            Text(order.itemsSummary, fontSize = 11.sp, color = MediumText)
                            Text("Grand Total: ₹${order.totalAmount}", fontWeight = FontWeight.Bold, color = DarkText, modifier = Modifier.padding(top = 4.dp))
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // SAVED WISHLIST ITEMS
            Text("My Wishlist items", fontWeight = FontWeight.Bold, color = DarkText)
            Spacer(modifier = Modifier.height(8.dp))

            if (wishlistItems.isEmpty()) {
                Text("Empty wishlist. Add items to track them!", color = LightText, modifier = Modifier.padding(8.dp))
            } else {
                wishlistItems.forEach { wish ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        colors = CardDefaults.cardColors(containerColor = PureWhite)
                    ) {
                        Row(
                            modifier = Modifier.padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Image(
                                painter = painterResource(id = viewModel.getDrawableResId(wish.imageResName)),
                                contentDescription = wish.productName,
                                modifier = Modifier.size(50.dp).clip(RoundedCornerShape(6.dp))
                            )

                            Spacer(modifier = Modifier.width(12.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(wish.productName, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Text("Base Price: ₹${wish.price}", fontSize = 11.sp)
                            }

                            Button(
                                onClick = {
                                    // Map wish product details to adding
                                    viewModel.addProductToCart(
                                        Product(wish.productId, wish.productName, wish.category, "","","","","", wish.price, wish.discountPercent, 5.0, 100, 1, listOf(wish.imageResName)),
                                        "100g"
                                    )
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                modifier = Modifier.height(24.dp)
                            ) {
                                Text("Add", color = Color.White, fontSize = 11.sp)
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            Button(
                onClick = { viewModel.logout() },
                colors = ButtonDefaults.buttonColors(containerColor = CoralRed),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Log Out Profile Session", color = Color.White)
            }
        }
    }
}

// --- GEMINI AI CHATBOT SCREEN ---
@Composable
fun ChatbotScreen(viewModel: Elev8ViewModel) {
    val messages by viewModel.chatMessages.collectAsState()
    val isChatLoading by viewModel.isChatLoading.collectAsState()
    var promptQuery by remember { mutableStateOf("") }

    Scaffold(
        topBar = { Elev8Header(viewModel, showBackButton = true) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(OffWhiteBg)
        ) {
            // HEADER BANNER
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(PrimaryGreen)
                    .padding(16.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .background(GoldAccent, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.SmartToy, contentDescription = "", tint = CharcoalGreen)
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text("Elev8 AI Wellness Assistant", color = Color.White, fontWeight = FontWeight.Bold)
                        Text("Powered by Gemini 3.5 - Ask about recipes & diet", color = OffWhiteBg, fontSize = 10.sp)
                    }
                }
            }

            // MSG THREAD
            LazyColumn(
                modifier = Modifier.weight(1f).padding(horizontal = 14.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(messages) { msg ->
                    val isModel = msg.second
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = if (isModel) Alignment.CenterStart else Alignment.CenterEnd
                    ) {
                        Surface(
                            color = if (isModel) SoftCardBg else LightPrimaryGreen,
                            shape = RoundedCornerShape(
                                topStart = 12.dp,
                                topEnd = 12.dp,
                                bottomStart = if (isModel) 0.dp else 12.dp,
                                bottomEnd = if (isModel) 12.dp else 0.dp
                            ),
                            border = if (isModel) BorderStroke(1.dp, GoldAccentLight) else null,
                            modifier = Modifier.fillMaxWidth(0.85f)
                        ) {
                            Text(
                                msg.first,
                                modifier = Modifier.padding(12.dp),
                                fontSize = 13.sp,
                                color = DarkText,
                                lineHeight = 18.sp
                            )
                        }
                    }
                }

                if (isChatLoading) {
                    item {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(8.dp)) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), color = PrimaryGreen, strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Elev8 AI taking deep breaths and writing...", fontSize = 11.sp, color = LightText)
                        }
                    }
                }
            }

            // RECOMMENDED PRE-LOAD PROMPTS
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("Benefits of Saffron?", "Recipe for Chia Pudding", "Loyalty Code NATURAL8 details").forEach { pr ->
                    Button(
                        onClick = { viewModel.sendChatMessage(pr) },
                        colors = ButtonDefaults.buttonColors(containerColor = SoftCardBg),
                        shape = RoundedCornerShape(16.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        modifier = Modifier.height(28.dp)
                    ) {
                        Text(pr, fontSize = 11.sp, color = CharcoalGreen)
                    }
                }
            }

            // INPUT CONTROLLER
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = promptQuery,
                    onValueChange = { promptQuery = it },
                    placeholder = { Text("Ask anything to Elev8 AI...") },
                    modifier = Modifier.weight(1f).testTag("chatbot_input_bar"),
                    shape = RoundedCornerShape(24.dp),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = PrimaryGreen)
                )

                Spacer(modifier = Modifier.width(8.dp))

                FloatingActionButton(
                    onClick = {
                        if (promptQuery.isNotEmpty()) {
                            viewModel.sendChatMessage(promptQuery)
                            promptQuery = ""
                        }
                    },
                    containerColor = PrimaryGreen,
                    contentColor = Color.White,
                    modifier = Modifier.size(44.dp).testTag("chatbot_send_btn")
                ) {
                    Icon(Icons.Default.Send, contentDescription = "Send prompt", modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

// --- VIDEO REELS / COOKING SHORTS ---
@Composable
fun VideoReelsScreen(viewModel: Elev8ViewModel) {
    val reels by viewModel.reels.collectAsState()

    var activeIndex by remember { mutableStateOf(0) }

    Scaffold(
        topBar = { Elev8Header(viewModel) },
        bottomBar = { Elev8BottomNavigationBar(viewModel, "Reels") }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(CharcoalGreen)
        ) {
            if (reels.isEmpty()) {
                Text("Loading cooking shorts...", color = Color.White)
            } else {
                val currentReel = reels[activeIndex]

                Box(modifier = Modifier.fillMaxSize().weight(1f)) {
                    // Simulated visual placeholder for reel stream
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = CharcoalGreen
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            Image(
                                painter = painterResource(id = viewModel.getDrawableResId(currentReel.id.let { if (it == "re_1") "img_gift_hamper" else "img_hero_banner" })),
                                contentDescription = "",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )

                            // Glassy overlay
                            Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.4f)))
                        }
                    }

                    // Simulated overlay actions (Right margin side)
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 16.dp, bottom = 120.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        IconButton(
                            onClick = {},
                            modifier = Modifier.background(PureWhite.copy(0.2f), CircleShape)
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Filled.Favorite, contentDescription = "", tint = CoralRed)
                                Text("${currentReel.likes}", color = Color.White, fontSize = 10.sp)
                            }
                        }

                        IconButton(
                            onClick = {},
                            modifier = Modifier.background(PureWhite.copy(0.2f), CircleShape)
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Filled.Share, contentDescription = "", tint = Color.White)
                                Text("${currentReel.shares}", color = Color.White, fontSize = 10.sp)
                            }
                        }
                    }

                    // Bottom info description
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth(0.8f)
                            .padding(16.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(modifier = Modifier.size(24.dp).background(GoldAccent, CircleShape))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(currentReel.uploaderName, color = Color.White, fontWeight = FontWeight.Bold)
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(currentReel.title, color = GoldAccent, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text(currentReel.description, color = OffWhiteBg, fontSize = 11.sp, maxLines = 2)

                        // If associated with product, render prompt trigger link
                        currentReel.productReference?.let { prodRef ->
                            Spacer(modifier = Modifier.height(8.dp))
                            Button(
                                onClick = {
                                    val products = viewModel.products.value
                                    products.find { it.id == prodRef }?.let {
                                        viewModel.navigateTo(Screen.ProductDetail(it))
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = GoldAccent),
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                modifier = Modifier.height(28.dp)
                            ) {
                                Text("View Linked Ingredient", color = CharcoalGreen, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    // Scroll Up/Down controllers
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 16.dp)
                            .background(CharcoalGreen.copy(0.6f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { if (activeIndex > 0) activeIndex-- }) {
                            Icon(Icons.Default.ArrowUpward, contentDescription = "Prev", tint = Color.White)
                        }
                        Text("${activeIndex + 1}/${reels.size}", color = Color.White, fontWeight = FontWeight.Bold)
                        IconButton(onClick = { if (activeIndex < reels.size - 1) activeIndex++ }) {
                            Icon(Icons.Default.ArrowDownward, contentDescription = "Next", tint = Color.White)
                        }
                    }
                }
            }
        }
    }
}

// --- EXPLORE BLOGS SCENE ---
@Composable
fun BlogsScreen(viewModel: Elev8ViewModel) {
    val blogs by viewModel.blogs.collectAsState()

    var selectedBlog by remember { mutableStateOf<BlogItem?>(null) }

    Scaffold(
        topBar = { Elev8Header(viewModel, showBackButton = selectedBlog != null) },
        bottomBar = { Elev8BottomNavigationBar(viewModel, "Blogs") }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(OffWhiteBg)
        ) {
            if (selectedBlog == null) {
                Text(
                    "Blogs & Healthy Living Tips",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold, color = PrimaryGreen),
                    modifier = Modifier.padding(16.dp)
                )

                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(blogs) { blog ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedBlog = blog },
                            colors = CardDefaults.cardColors(containerColor = PureWhite)
                        ) {
                            Column {
                                Image(
                                    painter = painterResource(id = viewModel.getDrawableResId(blog.imageResName)),
                                    contentDescription = "",
                                    modifier = Modifier.fillMaxWidth().height(140.dp),
                                    contentScale = ContentScale.Crop
                                )

                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(blog.category.uppercase(), color = GoldAccent, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    Text(blog.title, fontWeight = FontWeight.Bold, color = DarkText, fontSize = 16.sp)
                                    Text(blog.snippet, color = MediumText, fontSize = 12.sp, maxLines = 2)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(blog.readTime, color = LightText, fontSize = 10.sp)
                                }
                            }
                        }
                    }
                }
            } else {
                // Read detailed blog view
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                ) {
                    IconButton(
                        onClick = { selectedBlog = null },
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Close Detail")
                    }

                    Image(
                        painter = painterResource(id = viewModel.getDrawableResId(selectedBlog!!.imageResName)),
                        contentDescription = "",
                        modifier = Modifier.fillMaxWidth().height(200.dp),
                        contentScale = ContentScale.Crop
                    )

                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(selectedBlog!!.category.uppercase(), color = GoldAccent, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        Text(selectedBlog!!.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = PrimaryGreen)
                        Text("Published: ${selectedBlog!!.publishedDate}", color = LightText, fontSize = 12.sp)

                        Spacer(modifier = Modifier.height(16.dp))
                        Divider()
                        Spacer(modifier = Modifier.height(16.dp))

                        Text(
                            selectedBlog!!.content,
                            lineHeight = 24.sp,
                            color = DarkText,
                            fontSize = 14.sp
                        )
                    }
                }
            }
        }
    }
}

// --- RECIPES WITH COOKING STEPS ---
@Composable
fun RecipesScreen(viewModel: Elev8ViewModel) {
    val recipes by viewModel.recipes.collectAsState()

    var activeRecipe by remember { mutableStateOf<RecipeItem?>(null) }

    Scaffold(
        topBar = { Elev8Header(viewModel, showBackButton = activeRecipe != null) },
        bottomBar = { Elev8BottomNavigationBar(viewModel, "Blogs") }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(OffWhiteBg)
        ) {
            if (activeRecipe == null) {
                Text(
                    "Healthy Recipes with Elev8 Ingredients",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold, color = PrimaryGreen),
                    modifier = Modifier.padding(16.dp)
                )

                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(recipes) { recipe ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { activeRecipe = recipe },
                            colors = CardDefaults.cardColors(containerColor = PureWhite)
                        ) {
                            Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Image(
                                    painter = painterResource(id = viewModel.getDrawableResId(recipe.imageResName)),
                                    contentDescription = "",
                                    modifier = Modifier.size(80.dp).clip(RoundedCornerShape(8.dp)),
                                    contentScale = ContentScale.Crop
                                )

                                Spacer(modifier = Modifier.width(12.dp))

                                Column {
                                    Text(recipe.title, fontWeight = FontWeight.Bold, color = DarkText, fontSize = 14.sp)
                                    Text("Prep: ${recipe.prepTime} • Difficulty: ${recipe.difficulty}", color = LightText, fontSize = 11.sp)
                                    Text("Uses: ${recipe.productsUsed.joinToString(", ")}", maxLines = 1, overflow = TextOverflow.Ellipsis, color = PrimaryGreen, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                                }
                            }
                        }
                    }
                }
            } else {
                // Complete Detail Recipes Cooking
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                ) {
                    IconButton(
                        onClick = { activeRecipe = null },
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Close Recipe")
                    }

                    Image(
                        painter = painterResource(id = viewModel.getDrawableResId(activeRecipe!!.imageResName)),
                        contentDescription = "",
                        modifier = Modifier.fillMaxWidth().height(200.dp),
                        contentScale = ContentScale.Crop
                    )

                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(activeRecipe!!.difficulty.uppercase(), color = GoldAccent, fontWeight = FontWeight.Bold)
                        Text(activeRecipe!!.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = PrimaryGreen)
                        Text("Prep details: ${activeRecipe!!.prepTime}", color = LightText, fontSize = 12.sp)

                        Spacer(modifier = Modifier.height(16.dp))

                        // Ingredients List
                        Text("Ingredients required:", fontWeight = FontWeight.Bold, color = DarkText)
                        Spacer(modifier = Modifier.height(4.dp))
                        activeRecipe!!.ingredients.forEach { ing ->
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 2.dp)) {
                                Icon(Icons.Default.FiberManualRecord, contentDescription = "", modifier = Modifier.size(6.dp), tint = PrimaryGreen)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(ing, fontSize = 13.sp, color = MediumText)
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Prep Instructions
                        Text("Step-by-step Cooking:", fontWeight = FontWeight.Bold, color = DarkText)
                        Spacer(modifier = Modifier.height(6.dp))
                        activeRecipe!!.instructions.forEachIndexed { num, step ->
                            Card(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                colors = CardDefaults.cardColors(containerColor = PureWhite)
                            ) {
                                Row(modifier = Modifier.padding(12.dp)) {
                                    Box(
                                        modifier = Modifier.size(24.dp).background(PrimaryGreen, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text("${num + 1}", color = Color.White, fontWeight = FontWeight.Bold)
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(step, fontSize = 13.sp, color = MediumText)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// --- SPECIALS / FESTIVAL OFFERS SCENE ---
@Composable
fun SpecialOffersScreen(viewModel: Elev8ViewModel) {
    Scaffold(
        topBar = { Elev8Header(viewModel, showBackButton = true) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(OffWhiteBg)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            Text(
                "Exclusive Festival Hampers & Specials",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = PrimaryGreen
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Large Promotional Banner Card for Gifting box
            Card(
                modifier = Modifier.fillMaxWidth().height(190.dp)
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Image(
                        painter = painterResource(id = viewModel.getDrawableResId("img_gift_hamper")),
                        contentDescription = "Specs",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                    Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(0.4f)))

                    Column(modifier = Modifier.align(Alignment.BottomStart).padding(16.dp)) {
                        Text("Wellness Festive Hamper Box", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color.White)
                        Text("Packed inside luxury wooden platter baskets. Ideal organic gifting.", color = OffWhiteBg, fontSize = 12.sp)
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Seed details items list
            Text("Subscription Dry Fruit Packs", fontWeight = FontWeight.Bold, color = DarkText)
            Spacer(modifier = Modifier.height(6.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = OptionDeselectBg)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("Elev8 Healthy Premium Pack (Monthly Sub)", fontWeight = FontWeight.Bold)
                    Text("Get fresh 1kg assortment dry fruits dispatched monthly on 1st. Standard 20% discount applied instantly.", fontSize = 11.sp, color = MediumText)
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = {
                            Toast.makeText(viewModel.getApplication(), "Subscribed dynamically to Monthly packs!", Toast.LENGTH_SHORT).show()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen)
                    ) {
                        Text("Subscribe Pack at ₹1199/mo", color = Color.White)
                    }
                }
            }
        }
    }
}

// --- REFER & EARN ---
@Composable
fun ReferEarnScreen(viewModel: Elev8ViewModel) {
    val userProfile by viewModel.userProfile.collectAsState(initial = null)

    var hasClaimed by remember { mutableStateOf(false) }

    Scaffold(
        topBar = { Elev8Header(viewModel, showBackButton = true) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(OffWhiteBg)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(Icons.Default.CardGiftcard, contentDescription = "", modifier = Modifier.size(80.dp), tint = GoldAccent)

            Spacer(modifier = Modifier.height(16.dp))

            Text("Refer Elev8 & Earn Gold Points", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = PrimaryGreen)
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                "Invite your friends to Elev8 Naturals organic wellness. When they configure their first orders, both earn 100 loyalty points (equivalent to ₹100 direct shopping discounts!).",
                textAlign = TextAlign.Center,
                color = MediumText
            )

            Spacer(modifier = Modifier.height(24.dp))

            Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = PureWhite)) {
                Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Your Invite Referral Code", fontSize = 12.sp)
                    Text("ELEV8JAMADAR", fontWeight = FontWeight.ExtraBold, fontSize = 20.sp, color = PrimaryGreen)
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            Button(
                onClick = {
                    if (userProfile?.isReferralClaimed == false) {
                        viewModel.earnReferralReward()
                        hasClaimed = true
                        Toast.makeText(viewModel.getApplication(), "Referral Bonus claimed! 100 Gold Points added to profile wallet.", Toast.LENGTH_LONG).show()
                    } else {
                        Toast.makeText(viewModel.getApplication(), "Referral already claimed limit!", Toast.LENGTH_SHORT).show()
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen),
                modifier = Modifier.fillMaxWidth().testTag("claim_referral_btn")
            ) {
                Text("Simulate Referrer Referral Claim (+100 Points)", color = Color.White)
            }
        }
    }
}

// --- FAQs & CONTACTS ---
@Composable
fun HelpFaqScreen(viewModel: Elev8ViewModel) {
    Scaffold(
        topBar = { Elev8Header(viewModel, showBackButton = true) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(OffWhiteBg)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            Text("Help FAQ & Policies", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = PrimaryGreen)

            Spacer(modifier = Modifier.height(16.dp))

            listOf(
                "What is Elev8's Return and Refund Policy?" to "We offer a 15-day no-questions-asked refund policy for items kept in original condition. Just submit return orders on app dashboard.",
                "How fast are deliveries dispatched?" to "We support quick dispatch system within Bengaluru (2-4 hours) using local courier drivers, while standard pan-India pin codes resolve in 2-3 business days.",
                "Are Elev8 Naturals organic seeds certified?" to "Yes! Sourced from A-Grade organic certified highlands with 0 chemicals applied during the cultivation cycles."
            ).forEach { item ->
                Card(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp), colors = CardDefaults.cardColors(containerColor = PureWhite)) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(item.first, fontWeight = FontWeight.Bold, color = DarkText)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(item.second, color = MediumText, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

// --- ADMIN CONTROL CONSOLE ---
@Composable
fun AdminScreen(viewModel: Elev8ViewModel) {
    var adminProdName by remember { mutableStateOf("") }
    var adminProdPrice by remember { mutableStateOf("") }
    var adminProdCat by remember { mutableStateOf("Dry Fruits") }
    var adminProdDesc by remember { mutableStateOf("") }

    val products by viewModel.products.collectAsState()

    val context = LocalContext.current

    Scaffold(
        topBar = { Elev8Header(viewModel, showBackButton = true) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(OffWhiteBg)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            Text("Elev8 Administrative Management", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = PrimaryGreen)

            Spacer(modifier = Modifier.height(16.dp))

            // Add Product catalog
            Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = PureWhite)) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("Secure Catalog: Add New Product", fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(value = adminProdName, onValueChange = { adminProdName = it }, label = { Text("Product Name") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = adminProdPrice, onValueChange = { adminProdPrice = it }, label = { Text("Price per 100g") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = adminProdDesc, onValueChange = { adminProdDesc = it }, label = { Text("Product Description") }, modifier = Modifier.fillMaxWidth())

                    Spacer(modifier = Modifier.height(10.dp))

                    Button(
                        onClick = {
                            if (adminProdName.isNotEmpty() && adminProdPrice.isNotEmpty()) {
                                viewModel.adminAddProduct(
                                    adminProdName,
                                    adminProdCat,
                                    adminProdDesc,
                                    "Organic ingredients",
                                    "Per 100g: base high values",
                                    "Anti-aging boosts",
                                    "Eat direct raw",
                                    adminProdPrice.toDoubleOrNull() ?: 100.0,
                                    10
                                )
                                Toast.makeText(context, "Added $adminProdName successfully!", Toast.LENGTH_SHORT).show()
                                adminProdName = ""
                                adminProdPrice = ""
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen),
                        modifier = Modifier.fillMaxWidth().testTag("admin_add_product_btn")
                    ) {
                        Text("Compile & Inject to Catalog", color = Color.White)
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Active catalog manager
            Text("Adjust Current Stocks", fontWeight = FontWeight.Bold)
            products.forEach { prod ->
                Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), colors = CardDefaults.cardColors(containerColor = PureWhite)) {
                    Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column {
                            Text(prod.name, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text("Current Stock: ${prod.stock}", fontSize = 11.sp)
                        }
                        Row {
                            TextButton(onClick = { viewModel.adminUpdateStock(prod.id, prod.stock + 10) }) {
                                Text("+10 Stock", color = PrimaryGreen)
                            }
                            IconButton(onClick = { viewModel.adminDeleteProduct(prod.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "", tint = CoralRed)
                            }
                        }
                    }
                }
            }
        }
    }
}

// --- SUPPORTING LOWER SUB CARD VIEWS ---
@Composable
fun SubscriptionShortcutCard(viewModel: Elev8ViewModel) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clickable { viewModel.navigateTo(Screen.SpecialOffers) },
        colors = CardDefaults.cardColors(containerColor = CharcoalGreen),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(45.dp)
                    .background(GoldAccentLight, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.VolunteerActivism, contentDescription = "", tint = CharcoalGreen)
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text("Monthly Premium Assortment Box", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text("Subscribe at ₹1199/month, cancel anytime.", color = SoftCardBg, fontSize = 11.sp)
            }

            Icon(Icons.Default.ArrowForward, contentDescription = "", tint = GoldAccent)
        }
    }
}

@Composable
fun LoyaltyEarnCard(viewModel: Elev8ViewModel) {
    val profile by viewModel.userProfile.collectAsState(initial = null)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        colors = CardDefaults.cardColors(containerColor = PureWhite),
        border = BorderStroke(1.dp, GoldAccentLight)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row {
                    Icon(Icons.Default.MilitaryTech, contentDescription = "Medal", tint = GoldAccent)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Elev8 Loyalty Rewards Status", fontWeight = FontWeight.Bold, color = DarkText)
                }
                Surface(color = GoldAccent, shape = RoundedCornerShape(4.dp)) {
                    Text(
                        "${profile?.loyaltyPoints ?: 0} PTS Available",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = CharcoalGreen,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            LinearProgressIndicator(
                progress = 0.6f,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp),
                color = GoldAccent,
                trackColor = SoftCardBg
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text("Earn 10 points on every ₹100 checkout. Redeem points instantly for direct discounts!", color = LightText, fontSize = 11.sp)
        }
    }
}

@Composable
fun HomeSectionTriggers(viewModel: Elev8ViewModel) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Card(
            modifier = Modifier
                .weight(1f)
                .clickable { viewModel.navigateTo(Screen.Blogs) },
            colors = CardDefaults.cardColors(containerColor = PureWhite)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Icon(Icons.Default.Article, contentDescription = "", tint = PrimaryGreen)
                Spacer(modifier = Modifier.height(4.dp))
                Text("Health Blogs", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Text("Essential soaked nuts guides & diet tips", color = LightText, fontSize = 10.sp)
            }
        }

        Card(
            modifier = Modifier
                .weight(1f)
                .clickable { viewModel.navigateTo(Screen.Recipes) },
            colors = CardDefaults.cardColors(containerColor = PureWhite)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Icon(Icons.Default.RestaurantMenu, contentDescription = "", tint = PrimaryGreen)
                Spacer(modifier = Modifier.height(4.dp))
                Text("Gourmet Recipes", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Text("How to brew gold saffron milk", color = LightText, fontSize = 10.sp)
            }
        }
    }
}

// --- SECURE NAVIGATION COMPOSABLE ---
@Composable
fun Elev8BottomNavigationBar(viewModel: Elev8ViewModel, activeTab: String) {
    NavigationBar(
        containerColor = PureWhite,
        tonalElevation = 0.dp,
        modifier = Modifier.border(width = 1.dp, color = Color(0xFFF1F1F0))
    ) {
        NavigationBarItem(
            selected = activeTab == "Home",
            onClick = { viewModel.navigateTo(Screen.Home) },
            icon = { Icon(if (activeTab == "Home") Icons.Filled.Home else Icons.Outlined.Home, contentDescription = "Home") },
            label = { Text(viewModel.translate("Shop")) },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = PrimaryGreen,
                selectedTextColor = PrimaryGreen,
                unselectedIconColor = LightText,
                unselectedTextColor = LightText,
                indicatorColor = LightPrimaryGreen
            )
        )

        NavigationBarItem(
            selected = activeTab == "Reels",
            onClick = { viewModel.navigateTo(Screen.VideoReels) },
            icon = { Icon(if (activeTab == "Reels") Icons.Filled.PlayCircle else Icons.Outlined.PlayCircle, contentDescription = "Short video recipes") },
            label = { Text(viewModel.translate("Reels")) },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = PrimaryGreen,
                selectedTextColor = PrimaryGreen,
                unselectedIconColor = LightText,
                unselectedTextColor = LightText,
                indicatorColor = LightPrimaryGreen
            )
        )

        NavigationBarItem(
            selected = activeTab == "Blogs",
            onClick = { viewModel.navigateTo(Screen.Blogs) },
            icon = { Icon(if (activeTab == "Blogs") Icons.Filled.Book else Icons.Outlined.Book, contentDescription = "Health Blogs") },
            label = { Text(viewModel.translate("Tips")) },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = PrimaryGreen,
                selectedTextColor = PrimaryGreen,
                unselectedIconColor = LightText,
                unselectedTextColor = LightText,
                indicatorColor = LightPrimaryGreen
            )
        )

        NavigationBarItem(
            selected = activeTab == "Profile",
            onClick = { viewModel.navigateTo(Screen.Profile) },
            icon = { Icon(if (activeTab == "Profile") Icons.Filled.Person else Icons.Outlined.Person, contentDescription = "Account") },
            label = { Text(viewModel.translate("Account")) },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = PrimaryGreen,
                selectedTextColor = PrimaryGreen,
                unselectedIconColor = LightText,
                unselectedTextColor = LightText,
                indicatorColor = LightPrimaryGreen
            )
        )
    }
}

// Helper colors for disabled options or cards
val OptionDeselectBg = Color(0xFFFAFBF9)
val OptionSelectedBg = Color(0xFFC8E6C9)
