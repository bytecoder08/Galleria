package com.bytecoder.galleria.feature.settings.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.RemoteViews
import android.graphics.BitmapFactory
import com.bytecoder.galleria.R

class ImageWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { updateWidget(context, manager, it) }
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        val preferences = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
        preferences.edit().apply {
            appWidgetIds.forEach { remove(uriKey(it)) }
        }.apply()
    }

    companion object {
        private const val PREFERENCES = "image_widget"
        private const val URI_PREFIX = "image_uri_"

        fun updateWidget(context: Context, manager: AppWidgetManager, widgetId: Int) {
            val views = RemoteViews(context.packageName, R.layout.widget_image)
            val uri = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
                .getString(uriKey(widgetId), null)
                ?.let(Uri::parse)
            val bitmap = uri?.let { decodeWidgetBitmap(context, it) }
            if (bitmap != null) {
                views.setImageViewBitmap(R.id.widget_image, bitmap)
                views.setViewVisibility(R.id.widget_placeholder, android.view.View.GONE)
            } else {
                views.setImageViewResource(R.id.widget_image, R.mipmap.ic_launcher)
                views.setViewVisibility(R.id.widget_placeholder, android.view.View.VISIBLE)
            }
            val configureIntent = Intent(context, ImageWidgetConfigureActivity::class.java).apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                widgetId,
                configureIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            views.setOnClickPendingIntent(R.id.widget_root, pendingIntent)
            manager.updateAppWidget(widgetId, views)
        }

        private fun decodeWidgetBitmap(context: Context, uri: Uri) = runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null
            val sample = calculateSample(bounds.outWidth, bounds.outHeight, 800, 800)
            val options = BitmapFactory.Options().apply { inSampleSize = sample }
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
        }.getOrNull()

        private fun calculateSample(width: Int, height: Int, maxWidth: Int, maxHeight: Int): Int {
            var sample = 1
            while (width / (sample * 2) >= maxWidth && height / (sample * 2) >= maxHeight) sample *= 2
            return sample
        }

        fun saveImage(context: Context, widgetId: Int, uri: Uri) {
            context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
                .edit().putString(uriKey(widgetId), uri.toString()).apply()
            updateWidget(context, AppWidgetManager.getInstance(context), widgetId)
        }

        fun imageUri(context: Context, widgetId: Int): Uri? =
            context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
                .getString(uriKey(widgetId), null)
                ?.let(Uri::parse)

        fun clearImage(context: Context, widgetId: Int) {
            context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
                .edit().remove(uriKey(widgetId)).apply()
            updateWidget(context, AppWidgetManager.getInstance(context), widgetId)
        }

        private fun uriKey(widgetId: Int) = "$URI_PREFIX$widgetId"
    }
}
