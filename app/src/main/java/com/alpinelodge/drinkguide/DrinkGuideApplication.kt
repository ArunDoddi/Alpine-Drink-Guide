package com.alpinelodge.drinkguide

import android.app.Application

class DrinkGuideApplication : Application() {
    val store: DrinkStore by lazy { DrinkStore(this) }
}
