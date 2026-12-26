package com.bytecoder.galleria

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bytecoder.galleria.core.navigation.AppNavHost
import com.bytecoder.galleria.core.ui.theme.GalleriaTheme
import com.bytecoder.galleria.domain.model.AppSettings

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val appContainer = (application as App).appContainer
            val settings by appContainer.getSettingsUseCase().collectAsStateWithLifecycle(initialValue = AppSettings())
            GalleriaTheme(themePreference = settings.theme) {
                AppNavHost(appContainer)
            }
        }
    }
}
