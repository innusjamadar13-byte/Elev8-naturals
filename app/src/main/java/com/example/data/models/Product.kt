package com.example.data.models

data class Product(
    val id: String,
    val name: String,
    val category: String, // Dry Fruits, Whole Spices, Seeds, Healthy Snacks, Superfoods, Gift Hampers
    val description: String,
    val ingredients: String,
    val nutritionFacts: String,
    val healthBenefits: String,
    val usageInfo: String,
    val basePrice: Double, // price for 100g
    val discountPercent: Int, // e.g. 15%
    val rating: Double,
    val stock: Int,
    val reviewCount: Int,
    val imageResNames: List<String>, // List of drawable image resource names
    val popular: Boolean = false
) {
    // Helper to calculate price based on weight option
    fun getPriceForWeight(weight: String): Double {
        val multiplier = when (weight) {
            "100g" -> 1.0
            "250g" -> 2.3  // Bulk discount
            "500g" -> 4.2  // More bulk discount
            "1kg"  -> 7.8  // High bulk discount
            else -> 1.0
        }
        val rawPrice = basePrice * multiplier
        // Apply discount
        val discounted = rawPrice * (1.0 - (discountPercent / 100.0))
        return Math.round(discounted * 100.0) / 100.0
    }

    fun getOriginalPriceForWeight(weight: String): Double {
        val multiplier = when (weight) {
            "100g" -> 1.0
            "250g" -> 2.3
            "500g" -> 4.2
            "1kg"  -> 7.8
            else -> 1.0
        }
        return Math.round(basePrice * multiplier * 100.0) / 100.0
    }
}

data class ProductReview(
    val reviewerName: String,
    val rating: Int,
    val date: String,
    val comment: String
)

data class Coupon(
    val code: String,
    val discountPercent: Int,
    val minOrderValue: Double,
    val description: String
)

data class BlogItem(
    val id: String,
    val title: String,
    val category: String, // Health, Wellness, Diet
    val readTime: String,
    val snippet: String,
    val content: String,
    val imageResName: String,
    val publishedDate: String,
    val likesCount: Int
)

data class RecipeItem(
    val id: String,
    val title: String,
    val prepTime: String,
    val difficulty: String, // Easy, Medium, Hard
    val productsUsed: List<String>, // list of product names/Ids
    val ingredients: List<String>,
    val instructions: List<String>,
    val imageResName: String
)

data class ReelVideo(
    val id: String,
    val title: String,
    val uploaderName: String,
    val uploaderImg: String,
    val durationSeconds: Int,
    val likes: Int,
    val shares: Int,
    val views: String,
    val description: String,
    val productReference: String? = null // Associated productId
)
