package com.petalo.ciclo

import android.app.Application
import com.petalo.ciclo.di.AppContainer

/** Punto de entrada: crea el contenedor de dependencias una sola vez. */
class PetaloApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        container.start()
    }
}
