package com.example

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.example.data.ProductEntity
import com.example.ui.ProductCard
import com.example.ui.theme.MyApplicationTheme
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = RobolectricDeviceQualifiers.Pixel8, sdk = [36])
class GreetingScreenshotTest {

  @get:Rule val composeTestRule = createComposeRule()

  @Test
  fun greeting_screenshot() {
    val sampleProduct = ProductEntity(
        id = 1,
        name = "iPhone 15 Pro Max",
        brand = "Apple",
        category = "Smartphones",
        imageUrl = "https://images.unsplash.com/photo-1695048133142-1a20484d2569?auto=format&fit=crop&q=80&w=400",
        rating = 4.8f,
        reviewsCount = 3120,
        priceAmazon = 1199.00,
        priceBestBuy = 1199.99,
        priceWalmart = 1184.00,
        priceKlicker = 1179.00,
        description = "Test Description",
        specs = "Screen: 6.7 inch Super Retina",
        pros = "Pro 1, Pro 2",
        cons = "Con 1, Con 2",
        priceHistoryCsv = "1299,1199,1179"
    )

    composeTestRule.setContent { 
      MyApplicationTheme { 
        ProductCard(
          product = sampleProduct,
          isFavorite = true,
          isCompared = false,
          onCardClick = {},
          onFavoriteToggle = {},
          onCompareToggle = {}
        )
      } 
    }

    composeTestRule.onRoot().captureRoboImage(filePath = "src/test/screenshots/greeting.png")
  }
}
