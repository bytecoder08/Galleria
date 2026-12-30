package com.bytecoder.galleria

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bytecoder.galleria.core.navigation.AppNavHost
import com.bytecoder.galleria.core.ui.theme.GalleriaTheme
import com.bytecoder.galleria.core.ui.util.AppToastHost
import com.bytecoder.galleria.domain.model.AppSettings

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val appContainer = (application as App).appContainer
            val settings by appContainer.getSettingsUseCase().collectAsStateWithLifecycle(initialValue = AppSettings())
            GalleriaTheme(themePreference = settings.theme) {
                Box(modifier = Modifier.fillMaxSize()) {
                    AppNavHost(appContainer)
                    AppToastHost(modifier = Modifier.align(Alignment.BottomCenter))
                }
            }
        }
    }
}
