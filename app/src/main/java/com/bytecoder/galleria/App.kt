package com.bytecoder.galleria

import android.app.Application
import com.bytecoder.galleria.core.di.AppContainer

/**
  Application entry point. App-wide dependencies are created once here and
  shared by activities, navigation, widgets, and feature ViewModels.
 */
class App : Application() {
    lateinit var appContainer: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        appContainer = AppContainer(this)
    }
}
