package com.bytecoder.galleria.data.datasource.local

import android.content.SharedPreferences
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MediaStatePreferencesDataSourceTest {

    @Test
    fun archivingPreservesUnderlyingFavoriteAndExcludesFromNormalState() {
        val ds = MediaStatePreferencesDataSource(TestSharedPreferences())
        ds.setState(1L, "favorite", true)
        ds.setState(1L, "archived", true)

        val states = ds.states.value
        assertTrue(1L in states["archived"].orEmpty())
        assertFalse(1L in states["recycle_bin"].orEmpty())
        // Underlying favorite flag is preserved so unarchiving restores visibility in Favorites.
        assertTrue(1L in states["favorite"].orEmpty())
    }

    @Test
    fun favoritingArchivedOrRecycledItemIsBlocked() {
        val ds = MediaStatePreferencesDataSource(TestSharedPreferences())
        ds.setState(10L, "archived", true)
        ds.setState(20L, "recycle_bin", true)

        ds.setState(10L, "favorite", true)
        ds.setState(20L, "favorite", true)

        assertFalse(10L in ds.states.value["favorite"].orEmpty())
        assertFalse(20L in ds.states.value["favorite"].orEmpty())
    }

    @Test
    fun deletingArchivedItemRemovesFromArchivedAndMovesToRecycleBin() {
        val ds = MediaStatePreferencesDataSource(TestSharedPreferences())
        ds.setState(5L, "archived", true)
        assertTrue(5L in ds.states.value["archived"].orEmpty())

        ds.setState(5L, "recycle_bin", true)

        val states = ds.states.value
        assertFalse("Deleted archived item must not remain in Archived", 5L in states["archived"].orEmpty())
        assertTrue("Deleted archived item must appear in Recycle Bin", 5L in states["recycle_bin"].orEmpty())
    }

    @Test
    fun cannotArchiveItemAlreadyInRecycleBin() {
        val ds = MediaStatePreferencesDataSource(TestSharedPreferences())
        ds.setState(7L, "recycle_bin", true)

        ds.setState(7L, "archived", true)

        val states = ds.states.value
        assertTrue(7L in states["recycle_bin"].orEmpty())
        assertFalse(7L in states["archived"].orEmpty())
    }

    @Test
    fun unarchivingRestoresNormalEligibilityWithoutTouchingOtherItems() {
        val ds = MediaStatePreferencesDataSource(TestSharedPreferences())
        ds.setState(1L, "archived", true)
        ds.setState(2L, "archived", true)

        ds.setState(1L, "archived", false)
        ds.setState(1L, "favorite", true)

        val states = ds.states.value
        assertFalse(1L in states["archived"].orEmpty())
        assertTrue(2L in states["archived"].orEmpty())
        assertTrue(1L in states["favorite"].orEmpty())
    }

    @Test
    fun restoringFromRecycleBinKeepsItemOutOfArchived() {
        val ds = MediaStatePreferencesDataSource(TestSharedPreferences())
        ds.setState(9L, "archived", true)
        ds.setState(9L, "recycle_bin", true)
        ds.setState(9L, "recycle_bin", false)

        val states = ds.states.value
        assertFalse(9L in states["recycle_bin"].orEmpty())
        assertFalse(9L in states["archived"].orEmpty())
    }

    private class TestSharedPreferences : SharedPreferences {
        private val data = mutableMapOf<String, Any?>()

        override fun getAll(): MutableMap<String, *> = data.toMutableMap()
        override fun getString(key: String?, defValue: String?): String? = data[key] as? String ?: defValue
        @Suppress("UNCHECKED_CAST")
        override fun getStringSet(key: String?, defValues: MutableSet<String>?): MutableSet<String>? =
            (data[key] as? Set<String>)?.toMutableSet() ?: defValues
        override fun getInt(key: String?, defValue: Int): Int = data[key] as? Int ?: defValue
        override fun getLong(key: String?, defValue: Long): Long = data[key] as? Long ?: defValue
        override fun getFloat(key: String?, defValue: Float): Float = data[key] as? Float ?: defValue
        override fun getBoolean(key: String?, defValue: Boolean): Boolean = data[key] as? Boolean ?: defValue
        override fun contains(key: String?): Boolean = data.containsKey(key)
        override fun edit(): SharedPreferences.Editor = EditorImpl()
        override fun registerOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) = Unit
        override fun unregisterOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) = Unit

        private inner class EditorImpl : SharedPreferences.Editor {
            private val pending = mutableMapOf<String, Any?>()
            private val removals = mutableSetOf<String>()
            private var clearAll = false

            override fun putString(key: String?, value: String?): SharedPreferences.Editor = apply {
                if (key != null) pending[key] = value
            }
            override fun putStringSet(key: String?, values: MutableSet<String>?): SharedPreferences.Editor = apply {
                if (key != null) pending[key] = values?.toSet()
            }
            override fun putInt(key: String?, value: Int): SharedPreferences.Editor = apply {
                if (key != null) pending[key] = value
            }
            override fun putLong(key: String?, value: Long): SharedPreferences.Editor = apply {
                if (key != null) pending[key] = value
            }
            override fun putFloat(key: String?, value: Float): SharedPreferences.Editor = apply {
                if (key != null) pending[key] = value
            }
            override fun putBoolean(key: String?, value: Boolean): SharedPreferences.Editor = apply {
                if (key != null) pending[key] = value
            }
            override fun remove(key: String?): SharedPreferences.Editor = apply {
                if (key != null) removals += key
            }
            override fun clear(): SharedPreferences.Editor = apply { clearAll = true }
            override fun commit(): Boolean {
                apply()
                return true
            }
            override fun apply() {
                if (clearAll) data.clear()
                removals.forEach { data.remove(it) }
                pending.forEach { (k, v) -> data[k] = v }
            }
        }
    }
}
