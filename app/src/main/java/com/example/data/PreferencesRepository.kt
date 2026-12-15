package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.R
import com.example.model.SportsChannel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.koraDataStore by preferencesDataStore(name = "kora_live_prefs")

class PreferencesRepository(private val context: Context) {

    companion object {
        private val KEY_YALLASHOOT_URL = stringPreferencesKey("yallashoot_source_url")
        private val KEY_IMPORTED_M3U = stringPreferencesKey("imported_m3u_playlist")
        private const val PLAYLIST_DELIMITER = "\n###KORA_PLAYLIST_SPLIT###\n"
        private const val CHANNEL_URL_PREFIX = "channel_stream_"
        const val DEFAULT_YALLASHOOT_URL = "https://www.yallashoot.com"
    }

    val yallaShootUrlFlow: Flow<String> = context.koraDataStore.data.map { prefs ->
        prefs[KEY_YALLASHOOT_URL]?.takeIf { it.isNotBlank() } ?: DEFAULT_YALLASHOOT_URL
    }

    val hasImportedPlaylistsFlow: Flow<Boolean> = context.koraDataStore.data.map { prefs ->
        !prefs[KEY_IMPORTED_M3U].isNullOrBlank()
    }

    val channelsFlow: Flow<List<SportsChannel>> = context.koraDataStore.data.map { prefs ->
        val baseM3u = readBundledChannelsM3u()
        val importedRaw = prefs[KEY_IMPORTED_M3U].orEmpty()
        val baseChannels = M3uPlaylistParser.parse(baseM3u)

        val importedChannels = if (importedRaw.isNotBlank()) {
            importedRaw.split(PLAYLIST_DELIMITER)
                .filter { it.isNotBlank() }
                .flatMap { M3uPlaylistParser.parse(it) }
        } else {
            emptyList()
        }

        val merged = linkedMapOf<String, SportsChannel>()
        baseChannels.forEach { merged[it.id] = it }

        importedChannels.forEachIndexed { idx, imported ->
            val existingByName = merged.values.firstOrNull {
                it.name.equals(imported.name, ignoreCase = true)
            }
            if (existingByName != null && imported.hasPlayableStream) {
                merged[existingByName.id] = existingByName.copy(streamUrl = imported.streamUrl)
            } else if (!merged.containsKey(imported.id)) {
                merged[imported.id] = imported
            } else {
                val uniqueId = "${imported.id}_ext_$idx"
                merged[uniqueId] = imported.copy(id = uniqueId)
            }
        }

        merged.values.map { ch ->
            val overrideUrl = prefs[stringPreferencesKey("$CHANNEL_URL_PREFIX${ch.id}")]
            if (!overrideUrl.isNullOrBlank()) ch.copy(streamUrl = overrideUrl) else ch
        }
    }

    suspend fun saveYallaShootUrl(url: String) {
        val cleaned = url.trim().ifBlank { DEFAULT_YALLASHOOT_URL }
        context.koraDataStore.edit { prefs ->
            prefs[KEY_YALLASHOOT_URL] = cleaned
        }
    }

    suspend fun saveChannelStreamUrl(channelId: String, streamUrl: String) {
        context.koraDataStore.edit { prefs ->
            val key = stringPreferencesKey("$CHANNEL_URL_PREFIX$channelId")
            val trimmed = streamUrl.trim()
            if (trimmed.isBlank()) {
                prefs.remove(key)
            } else {
                prefs[key] = trimmed
            }
        }
    }

    suspend fun saveImportedM3u(rawM3u: String) {
        appendImportedM3u(rawM3u)
    }

    suspend fun appendImportedM3u(rawM3u: String) {
        val cleaned = rawM3u.trim()
        if (cleaned.isBlank()) return
        context.koraDataStore.edit { prefs ->
            val existing = prefs[KEY_IMPORTED_M3U].orEmpty().trim()
            prefs[KEY_IMPORTED_M3U] = if (existing.isBlank()) {
                cleaned
            } else {
                "$existing$PLAYLIST_DELIMITER$cleaned"
            }
        }
    }

    suspend fun clearImportedM3u() {
        context.koraDataStore.edit { prefs ->
            prefs.remove(KEY_IMPORTED_M3U)
        }
    }

    private fun readBundledChannelsM3u(): String =
        context.resources.openRawResource(R.raw.channels).bufferedReader().use { it.readText() }
}
