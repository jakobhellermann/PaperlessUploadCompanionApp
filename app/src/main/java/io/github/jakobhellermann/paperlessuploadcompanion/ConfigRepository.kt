package io.github.jakobhellermann.paperlessuploadcompanion

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "config")

data class ConnectionConfig(val address: String, val token: String)

class ConfigRepository(private val context: Context) {
    private val addressKey = stringPreferencesKey("address")
    private val tokenKey = stringPreferencesKey("token")

    val config: Flow<ConnectionConfig?> = context.dataStore.data.map { prefs ->
        val address = prefs[addressKey] ?: return@map null
        val token = prefs[tokenKey] ?: return@map null
        ConnectionConfig(address, token)
    }

    suspend fun save(address: String, token: String) {
        context.dataStore.edit { prefs ->
            prefs[addressKey] = address
            prefs[tokenKey] = token
        }
    }
}
