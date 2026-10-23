package com.bytecoder.galleria.data.repository

import android.content.SharedPreferences
import com.bytecoder.galleria.domain.repository.ListDisplayPreferencesRepository

class ListDisplayPreferencesRepositoryImpl(private val preferences: SharedPreferences) : ListDisplayPreferencesRepository {
    override fun sort(screen: String, default: String): String = preferences.getString("sort_$screen", default) ?: default
    override fun viewColumns(screen: String, default: Int): Int = preferences.getInt("columns_$screen", default)
    override fun saveSort(screen: String, value: String) { preferences.edit().putString("sort_$screen", value).apply() }
    override fun saveViewColumns(screen: String, value: Int) { preferences.edit().putInt("columns_$screen", value).apply() }
}
