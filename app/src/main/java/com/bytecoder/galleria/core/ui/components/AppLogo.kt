package com.bytecoder.galleria.core.ui.components

import android.widget.ImageView
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.bytecoder.galleria.R

/** Renders the complete existing adaptive launcher logo without changing its resources. */
@Composable
fun AppLogo(
    modifier: Modifier = Modifier,
    contentDescription: String? = "Galleria logo",
) {
    AndroidView(
        modifier = modifier,
        factory = { context ->
            ImageView(context).apply {
                scaleType = ImageView.ScaleType.CENTER_INSIDE
                setImageResource(R.mipmap.ic_launcher)
                this.contentDescription = contentDescription
            }
        },
        update = { imageView -> imageView.contentDescription = contentDescription },
    )
}
