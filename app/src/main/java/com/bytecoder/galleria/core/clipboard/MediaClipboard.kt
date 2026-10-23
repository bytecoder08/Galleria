package com.bytecoder.galleria.core.clipboard

import android.net.Uri
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class PendingMediaOperation(val sources: List<Uri>, val cut: Boolean)

class MediaClipboard {
    private val _pending = MutableStateFlow<PendingMediaOperation?>(null)
    val pending: StateFlow<PendingMediaOperation?> = _pending.asStateFlow()
    fun copy(source: Uri) { copy(listOf(source)) }
    fun copy(sources: List<Uri>) { _pending.value = PendingMediaOperation(sources, cut = false) }
    fun cut(source: Uri) { cut(listOf(source)) }
    fun cut(sources: List<Uri>) { _pending.value = PendingMediaOperation(sources, cut = true) }
    fun clear() { _pending.value = null }
}
