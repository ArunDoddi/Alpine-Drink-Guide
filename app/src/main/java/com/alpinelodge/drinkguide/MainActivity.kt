package com.alpinelodge.drinkguide

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.alpinelodge.drinkguide.ui.AlpineTheme
import com.alpinelodge.drinkguide.ui.DrinkGuideApp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val store = (application as DrinkGuideApplication).store
        store.start()
        setContent { AlpineTheme { DrinkGuideApp(store) } }
    }
}
