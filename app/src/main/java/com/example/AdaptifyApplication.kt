package com.example

import android.app.Application

class AdaptifyApplication : Application() {
    val container: AppContainer by lazy { AppContainer(this) }
}
