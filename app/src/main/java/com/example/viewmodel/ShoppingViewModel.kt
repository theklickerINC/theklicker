package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.api.Content
import com.example.api.GenerateContentRequest
import com.example.api.GenerationConfig
import com.example.api.Part
import com.example.api.RetrofitClient
import com.example.data.AppDatabase
import com.example.data.ProductEntity
import com.example.data.ProductRepository
import com.example.data.SearchHistoryEntity
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ChatMessage(
    val id: String = java.util.UUID.randomUUID().toString(),
    val sender: String, // "user" or "ai" or "system"
    val text: String,
    val timestamp: Long = System.currentTimeMillis()
)

class ShoppingViewModel(
    application: Application,
    private val repository: ProductRepository
) : AndroidViewModel(application) {

    private val _searchQuery = MutableStateFlow("")
    val searchQuery = _searchQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow("All")
    val selectedCategory = _selectedCategory.asStateFlow()

    private val _selectedProduct = MutableStateFlow<ProductEntity?>(null)
    val selectedProduct = _selectedProduct.asStateFlow()

    private val _compareList = MutableStateFlow<List<ProductEntity>>(emptyList())
    val compareList = _compareList.asStateFlow()

    private val _chatMessages = MutableStateFlow<List<ChatMessage>>(
        listOf(
            ChatMessage(
                sender = "ai",
                text = "Hello! I'm your **The Klicker AI Shopping Assistant**. Ask me anything about electronics, specs, price comparisons, or request a 'Smart Choice Recommendation'!"
            )
        )
    )
    val chatMessages = _chatMessages.asStateFlow()

    private val _isChatLoading = MutableStateFlow(false)
    val isChatLoading = _isChatLoading.asStateFlow()

    // Reactive list of products based on category and search query
    val filteredProducts: StateFlow<List<ProductEntity>> = combine(
        repository.allProducts,
        _selectedCategory,
        _searchQuery
    ) { products, category, query ->
        products.filter { product ->
            val matchesCategory = category == "All" || product.category.equals(category, ignoreCase = true)
            val matchesQuery = query.isBlank() || 
                    product.name.contains(query, ignoreCase = true) ||
                    product.brand.contains(query, ignoreCase = true) ||
                    product.description.contains(query, ignoreCase = true) ||
                    product.specs.contains(query, ignoreCase = true)
            matchesCategory && matchesQuery
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val wishlistProductIds = repository.wishlistProductIds.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val recentSearches = repository.recentSearches.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    init {
        viewModelScope.launch {
            repository.checkAndPopulateDatabase()
        }
    }

    // UI State Actions
    fun setSearchQuery(query: String) {
        _searchQuery.value = query
        if (query.isNotBlank()) {
            viewModelScope.launch {
                repository.addSearchQuery(query)
            }
        }
    }

    fun setCategory(category: String) {
        _selectedCategory.value = category
    }

    fun selectProduct(product: ProductEntity?) {
        _selectedProduct.value = product
    }

    fun toggleWishlist(productId: Int) {
        viewModelScope.launch {
            repository.toggleWishlist(productId)
        }
    }

    fun clearSearchHistory() {
        viewModelScope.launch {
            repository.clearHistory()
        }
    }

    // Comparison Logic
    fun toggleCompare(product: ProductEntity) {
        val currentList = _compareList.value.toMutableList()
        if (currentList.any { it.id == product.id }) {
            currentList.removeAll { it.id == product.id }
        } else {
            if (currentList.size < 4) { // Cap comparison to max 4 products
                currentList.add(product)
            }
        }
        _compareList.value = currentList
    }

    fun clearCompareList() {
        _compareList.value = emptyList()
    }

    // AI Smart Choice trigger for current comparison list
    fun getSmartChoiceRecommendation() {
        val currentCompare = _compareList.value
        if (currentCompare.isEmpty()) {
            _chatMessages.value = _chatMessages.value + ChatMessage(
                sender = "system",
                text = "Please add at least 1 product to your compare slot first."
            )
            return
        }
        
        val productNames = currentCompare.joinToString(" vs ") { it.name }
        val prompt = "Provide a 'Smart Choice Recommendation' and detailed comparison for these products: $productNames. Review which one is the absolute best value based on real-time prices."
        sendChatPrompt(prompt)
    }

    fun addProductToCompareDirectly(product: ProductEntity) {
        val currentList = _compareList.value.toMutableList()
        if (!currentList.any { it.id == product.id }) {
            if (currentList.size < 4) {
                currentList.add(product)
                _compareList.value = currentList
            }
        }
    }

    // Gemini API Interaction
    fun sendChatPrompt(promptText: String) {
        if (promptText.isBlank()) return

        // 1. Add user message
        _chatMessages.value = _chatMessages.value + ChatMessage(sender = "user", text = promptText)
        _isChatLoading.value = true

        viewModelScope.launch {
            val liveProducts = repository.allProducts.first()
            val apiKey = BuildConfig.GEMINI_API_KEY

            if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
                _chatMessages.value = _chatMessages.value + ChatMessage(
                    sender = "ai",
                    text = "⚠️ **Gemini API Key is missing.**\n\nPlease add your `GEMINI_API_KEY` in the AI Studio Secrets panel to enable the real-time AI Shopping Assistant features!"
                )
                _isChatLoading.value = false
                return@launch
            }

            // Build dynamic catalog-aware instruction context
            val catalogBuilder = StringBuilder()
            liveProducts.forEach { prod ->
                val lowPrice = prod.getLowestPriceAndRetailer()
                catalogBuilder.append("- **${prod.name}** (${prod.brand} - ${prod.category}):\n")
                catalogBuilder.append("  - Specifications: ${prod.specs}\n")
                catalogBuilder.append("  - Prices: Amazon ($${prod.priceAmazon}), BestBuy ($${prod.priceBestBuy}), Walmart ($${prod.priceWalmart}), Klicker ($${prod.priceKlicker})\n")
                catalogBuilder.append("  - Lowest: $${lowPrice.first} on ${lowPrice.second}\n")
                catalogBuilder.append("  - Pros: ${prod.pros}\n")
                catalogBuilder.append("  - Cons: ${prod.cons}\n\n")
            }

            val systemPromptText = """
                You are 'The Klicker AI Shopping Assistant', an elite, tech-savvy electronic shopping representative and technical comparison advisor on 'theklicker' platform.
                
                Your goal: Provide objective, clear, structured, and extremely helpful buying suggestions, pricing insights, and feature comparisons using dynamic facts about our live catalog.
                
                Here is the current live electronic database of products inside our store:
                ${catalogBuilder}
                
                CRITICAL INSTRUCTIONS:
                1. Match recommendations to user preferences (budget, brand, specific use case like gaming, student, fitness).
                2. Highlight the absolute lowest price option and the retailer providing it.
                3. Offer side-by-side pros & cons.
                4. Maintain Markdown format. Use bulleted lists and bold headings for scannability.
                5. Do not invent products or specifications outside this list unless clarifying they are third-party alternatives.
                6. Always sign off with a professional, inviting note.
            """.trimIndent()

            // 2. Perform API request on Dispatchers.IO
            val responseText = withContext(Dispatchers.IO) {
                try {
                    val contents = listOf(
                        Content(parts = listOf(Part(text = promptText)))
                    )
                    val systemInstruction = Content(parts = listOf(Part(text = systemPromptText)))
                    val request = GenerateContentRequest(
                        contents = contents,
                        systemInstruction = systemInstruction,
                        generationConfig = GenerationConfig(temperature = 0.7f)
                    )
                    
                    val response = RetrofitClient.service.generateContent(apiKey, request)
                    response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text 
                        ?: "I apologize, but I couldn't generate a recommendation right now. Please try again."
                } catch (e: Exception) {
                    "Error contact the assistant: ${e.localizedMessage ?: e.message ?: "Unknown Connection Error"}"
                }
            }

            // 3. Post back AI response
            _chatMessages.value = _chatMessages.value + ChatMessage(sender = "ai", text = responseText)
            _isChatLoading.value = false
        }
    }
}

class ShoppingViewModelFactory(
    private val application: Application,
    private val repository: ProductRepository
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ShoppingViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return ShoppingViewModel(application, repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
