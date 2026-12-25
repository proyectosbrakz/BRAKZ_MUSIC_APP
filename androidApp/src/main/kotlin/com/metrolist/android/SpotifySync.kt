package com.metrolist.android

import com.metrolist.shared.settings.Settings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object SpotifySync {
    data class Result(val ok: Boolean, val message: String)

    suspend fun syncNow(): Result = withContext(Dispatchers.IO) {
        val token = Settings.shared.spotifyAccessToken
        if (token.isBlank()) return@withContext Result(false, "Conecta Spotify primero")
        try {
            val me = apiGet("https://api.spotify.com/v1/me", token)
            val name = me.optString("display_name", me.optString("id", "Spotify"))
            Settings.shared.spotifyUserName = name
            Settings.shared.spotifyUserId = me.optString("id", "")

            val tracks = apiGet("https://api.spotify.com/v1/me/tracks?limit=50", token)
            val playlists = apiGet("https://api.spotify.com/v1/me/playlists?limit=50", token)
            val likedCount = tracks.optInt("total", 0)
            val playlistCount = playlists.optInt("total", 0)

            Settings.shared.spotifyLastSyncAt = System.currentTimeMillis().toString()
            Settings.shared.spotifyLikedCount = likedCount
            Settings.shared.spotifyPlaylistCount = playlistCount

            Result(true, "Spotify sincronizado: $name · $likedCount likes · $playlistCount playlists")
        } catch (e: Throwable) {
            Result(false, "Error al sincronizar Spotify")
        }
    }

    private fun apiGet(url: String, token: String): JSONObject {
        val conn = (URL(url).openConnection() as HttpURLConnection)
        conn.setRequestProperty("Authorization", "Bearer $token")
        conn.connectTimeout = 15000
        conn.readTimeout = 15000
        val body = (if (conn.responseCode in 200..299) conn.inputStream else conn.errorStream)
            .bufferedReader().readText()
        conn.disconnect()
        return JSONObject(body)
    }
}
