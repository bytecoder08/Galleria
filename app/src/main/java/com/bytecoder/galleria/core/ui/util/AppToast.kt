package com.bytecoder.galleria.core.ui.util

import android.content.Context
import android.os.SystemClock
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class ActiveToast(
    val token: Long,
    val message: String,
    val firstShownAtMs: Long,
    val lastTriggeredAtMs: Long,
    val activeDurationMs: Long,
    val expiresAtMs: Long,
)

class ToastStateController(
    private val timeSource: () -> Long,
    val shortDurationMs: Long = DEFAULT_SHORT_DURATION_MS,
    val longDurationMs: Long = DEFAULT_LONG_DURATION_MS,
    val extensionStepMs: Long = EXTENSION_STEP_MS,
    val maxDurationMs: Long = MAX_DURATION_MS,
) {
    private val lock = Any()
    private val _activeToast = MutableStateFlow<ActiveToast?>(null)
    val activeToast: StateFlow<ActiveToast?> = _activeToast.asStateFlow()
    private var nextToken: Long = 0L

    fun show(message: String, durationMs: Long = shortDurationMs): ActiveToast? {
        if (message.isBlank()) return _activeToast.value
        synchronized(lock) {
            val now = timeSource()
            val current = _activeToast.value
            if (current != null && current.message == message && now < current.expiresAtMs) {
                val updatedDuration = minOf(
                    maxDurationMs,
                    current.activeDurationMs + extensionStepMs,
                )
                val updated = current.copy(
                    lastTriggeredAtMs = now,
                    activeDurationMs = updatedDuration,
                    expiresAtMs = now + updatedDuration,
                )
                _activeToast.value = updated
                return updated
            }

            nextToken += 1L
            val initialDuration = durationMs.coerceIn(0L, maxDurationMs)
            val created = ActiveToast(
                token = nextToken,
                message = message,
                firstShownAtMs = now,
                lastTriggeredAtMs = now,
                activeDurationMs = initialDuration,
                expiresAtMs = now + initialDuration,
            )
            _activeToast.value = created
            return created
        }
    }

    fun dismissIfExpired(token: Long): Boolean {
        synchronized(lock) {
            val current = _activeToast.value ?: return false
            if (current.token != token) return false
            if (timeSource() < current.expiresAtMs) return false
            _activeToast.value = null
            return true
        }
    }

    fun dismissIfTokenMatches(token: Long): Boolean {
        synchronized(lock) {
            val current = _activeToast.value ?: return false
            if (current.token != token) return false
            _activeToast.value = null
            return true
        }
    }

    fun remainingMs(toast: ActiveToast): Long =
        (toast.expiresAtMs - timeSource()).coerceAtLeast(0L)

    companion object {
        const val DEFAULT_SHORT_DURATION_MS = 2_000L
        const val DEFAULT_LONG_DURATION_MS = 3_500L
        const val EXTENSION_STEP_MS = 750L
        const val MAX_DURATION_MS = 6_000L
    }
}

object AppToast {
    internal val controller = ToastStateController(
        timeSource = { SystemClock.elapsedRealtime() },
    )

    val activeToast: StateFlow<ActiveToast?> get() = controller.activeToast

    @Suppress("UNUSED_PARAMETER")
    fun show(context: Context, message: String, duration: Int = Toast.LENGTH_SHORT) {
        val durationMs = if (duration == Toast.LENGTH_LONG) {
            ToastStateController.DEFAULT_LONG_DURATION_MS
        } else {
            ToastStateController.DEFAULT_SHORT_DURATION_MS
        }
        controller.show(message, durationMs)
    }

    internal fun dismissIfExpired(token: Long) {
        controller.dismissIfExpired(token)
    }

    internal fun remainingMs(toast: ActiveToast): Long =
        controller.remainingMs(toast)
}

@Composable
fun AppToastHost(modifier: Modifier = Modifier) {
    val toast by AppToast.activeToast.collectAsStateWithLifecycle()

    LaunchedEffect(toast?.token, toast?.expiresAtMs) {
        val current = toast ?: return@LaunchedEffect
        val remaining = AppToast.remainingMs(current)
        if (remaining > 0L) {
            delay(remaining)
        }
        AppToast.dismissIfExpired(current.token)
    }

    AnimatedVisibility(
        visible = toast != null,
        enter = fadeIn(tween(150)),
        exit = fadeOut(tween(180)),
        modifier = modifier
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 28.dp),
    ) {
        val message = toast?.message.orEmpty()
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.inverseSurface.copy(alpha = 0.94f),
            contentColor = MaterialTheme.colorScheme.inverseOnSurface,
            tonalElevation = 6.dp,
            shadowElevation = 4.dp,
            modifier = Modifier.widthIn(max = 360.dp),
        ) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
            )
        }
    }
}
