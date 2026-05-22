package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModelProvider
import com.example.data.AppDatabase
import com.example.data.ProductRepository
import com.example.ui.ShoppingAppContent
import com.example.ui.theme.MyApplicationTheme
import com.example.viewmodel.ShoppingViewModel
import com.example.viewmodel.ShoppingViewModelFactory

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // 1. Initialize local SQLite Room persistence
        val database = AppDatabase.getDatabase(applicationContext)
        val repository = ProductRepository(
            productDao = database.productDao(),
            wishlistDao = database.wishlistDao(),
            searchHistoryDao = database.searchHistoryDao()
        )
        
        // 2. Setup standard architectural ViewModel
        val factory = ShoppingViewModelFactory(application, repository)
        val viewModel = ViewModelProvider(this, factory)[ShoppingViewModel::class.java]

        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    ShoppingAppContent(
                        viewModel = viewModel,
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
    }
}
