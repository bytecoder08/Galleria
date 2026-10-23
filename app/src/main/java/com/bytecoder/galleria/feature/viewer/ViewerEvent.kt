package com.bytecoder.galleria.feature.viewer

sealed interface ViewerEvent {
    data object ToggleFavorite : ViewerEvent
    data object Archive : ViewerEvent
    data object MoveToRecycleBin : ViewerEvent
    data object Share : ViewerEvent
}
