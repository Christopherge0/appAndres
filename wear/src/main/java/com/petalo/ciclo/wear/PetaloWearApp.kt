package com.petalo.ciclo.wear

import android.app.Application
import com.petalo.ciclo.wear.data.WatchRepository

class PetaloWearApp : Application() {
    lateinit var repository: WatchRepository
        private set

    override fun onCreate() {
        super.onCreate()
        repository = WatchRepository(this)
    }
}

val android.content.Context.watchRepository: WatchRepository
    get() = (applicationContext as PetaloWearApp).repository
