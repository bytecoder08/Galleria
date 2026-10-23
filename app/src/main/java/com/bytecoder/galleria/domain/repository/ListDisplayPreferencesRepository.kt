package com.bytecoder.galleria.domain.repository

interface ListDisplayPreferencesRepository {
    fun sort(screen: String, default: String = "Newest first"): String
    fun viewColumns(screen: String, default: Int = 3): Int
    fun saveSort(screen: String, value: String)
    fun saveViewColumns(screen: String, value: Int)
}
