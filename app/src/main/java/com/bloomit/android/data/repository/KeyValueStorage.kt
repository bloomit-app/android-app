package com.bloomit.android.data.repository

import android.content.Context

/** Small key value storage, so SharedPreferences can be replaced in tests and previews */

interface KeyValueStorage {
    fun read(key: String): String?
    fun write(key: String, value: String)
    fun clear()
}

// Excluded from Android cloud backup, see res/xml/data_extraction_rules.xml
class SharedPreferencesStorage(context: Context) : KeyValueStorage {
    private val prefs = context.applicationContext.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)

    override fun read(key: String): String? = prefs.getString(key, null)

    override fun write(key: String, value: String) {
        prefs.edit().putString(key, value).apply()
    }

    override fun clear() {
        prefs.edit().clear().apply()
    }

    companion object {
        const val FILE_NAME = "bloomit_local"
    }
}

class InMemoryStorage : KeyValueStorage {
    private val values = mutableMapOf<String, String>()
    override fun read(key: String): String? = values[key]
    override fun write(key: String, value: String) {
        values[key] = value
    }

    override fun clear() = values.clear()
}
