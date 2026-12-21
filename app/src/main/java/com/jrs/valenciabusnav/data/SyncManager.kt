package com.jrs.valenciabusnav.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "sync_prefs")

class SyncManager(private val context: Context) {

    private val KEY_LAST_MODIFIED = stringPreferencesKey("gtfs_last_modified")
    private val KEY_ETAG = stringPreferencesKey("gtfs_etag")
    private val KEY_DATA_SOURCE = stringPreferencesKey("gtfs_data_source")

    suspend fun getLastModified(): String? {
        return context.dataStore.data.map { it[KEY_LAST_MODIFIED] }.first()
    }

    suspend fun getETag(): String? {
        return context.dataStore.data.map { it[KEY_ETAG] }.first()
    }

    suspend fun getDataSource(): String? {
        return context.dataStore.data.map { it[KEY_DATA_SOURCE] }.first()
    }

    suspend fun setDataSource(source: String) {
        context.dataStore.edit { prefs ->
            prefs[KEY_DATA_SOURCE] = source
        }
    }

    suspend fun updateMetadata(lastModified: String?, etag: String?) {
        context.dataStore.edit { prefs ->
            if (lastModified != null) prefs[KEY_LAST_MODIFIED] = lastModified
            else prefs.remove(KEY_LAST_MODIFIED)
            
            if (etag != null) prefs[KEY_ETAG] = etag
            else prefs.remove(KEY_ETAG)
        }
    }

    suspend fun clearMetadata() {
        context.dataStore.edit { prefs ->
            prefs.clear()
        }
    }
}
