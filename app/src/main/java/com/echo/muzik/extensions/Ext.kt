package com.echo.muzik.extensions
import com.echo.muzik.core.ResolvedAudioSource
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLRequest
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
class InnerTubeExt {
    fun resolve(vId: String): ResolvedAudioSource? {
        try {
            val ua = "com.google.ios.youtube/19.29.1 (iPhone16,2; U; CPU iOS 17_5_1 like Mac OS X;)"
            val c = (URL("https://www.youtube.com/youtubei/v1/player").openConnection() as HttpURLConnection).apply { requestMethod = "POST"; doOutput = true; setRequestProperty("Content-Type", "application/json"); setRequestProperty("User-Agent", ua); setRequestProperty("X-YouTube-Client-Name", "5"); setRequestProperty("X-YouTube-Client-Version", "19.29.1") }
            val body = JSONObject().apply { put("context", JSONObject().apply { put("client", JSONObject().apply { put("clientName", "IOS"); put("clientVersion", "19.29.1"); put("deviceModel", "iPhone16,2") }) }); put("videoId", vId) }
            c.outputStream.use { it.write(body.toString().toByteArray()) }
            if (c.responseCode == 200) {
                val j = JSONObject(c.inputStream.bufferedReader().readText())
                val fmts = j.optJSONObject("streamingData")?.optJSONArray("adaptiveFormats") ?: return null
                var best = ""; var bit = 0
                for (i in 0 until fmts.length()) { val f = fmts.getJSONObject(i); if (f.optString("mimeType").startsWith("audio") && f.optInt("bitrate") > bit) { bit = f.optInt("bitrate"); best = f.optString("url") } }
                if (best.isNotBlank()) return ResolvedAudioSource(best, ua, mapOf("User-Agent" to ua))
            }
        } catch (_: Exception) {}
        return null
    }
}
