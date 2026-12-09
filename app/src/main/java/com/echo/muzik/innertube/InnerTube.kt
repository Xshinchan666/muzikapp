package com.echo.muzik.innertube
import android.net.Uri
import com.echo.muzik.core.TrackItem
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
class InnerTube {
    fun sanitizeUrl(raw: String): String = try { val u = Uri.parse(raw); val v = u.getQueryParameter("v"); if (!v.isNullOrBlank()) "https://www.youtube.com/watch?v=$v" else raw } catch (_: Exception) { raw }
    fun getVideoId(url: String): String = try { Uri.parse(sanitizeUrl(url)).getQueryParameter("v") ?: "" } catch (_: Exception) { "" }
    fun search(q: String): List<TrackItem> {
        try {
            val c = (URL("https://www.youtube.com/youtubei/v1/search?prettyPrint=false").openConnection() as HttpURLConnection).apply { requestMethod = "POST"; doOutput = true; setRequestProperty("Content-Type", "application/json") }
            val body = JSONObject().apply { put("context", JSONObject().apply { put("client", JSONObject().apply { put("clientName", "WEB"); put("clientVersion", "2.20250101.00.00") }) }); put("query", "$q song") }
            c.outputStream.use { it.write(body.toString().toByteArray()) }
            if (c.responseCode == 200) {
                val json = c.inputStream.bufferedReader().readText()
                val out = ArrayList<TrackItem>(); val rx = Regex("\"videoRenderer\":\\{\"videoId\":\"([a-zA-Z0-9_-]{11})\".*?\"title\":\\{\"runs\":\\[\\{\"text\":\"(.*?)\"\\}\\].*?\"longBylineText\":\\{\"runs\":\\[\\{\"text\":\"(.*?)\"")
                for (m in rx.findAll(json)) { out.add(TrackItem(m.groupValues[1], m.groupValues[2], m.groupValues[3], "https://i.ytimg.com/vi/${m.groupValues[1]}/hqdefault.jpg", "https://www.youtube.com/watch?v=${m.groupValues[1]}")); if(out.size>=20) break }
                return out
            }
        } catch (_: Exception) {}
        return emptyList()
    }
}
