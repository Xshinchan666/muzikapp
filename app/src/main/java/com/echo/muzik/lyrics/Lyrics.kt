package com.echo.muzik.lyrics
import com.echo.muzik.core.LyricLine
import org.json.JSONArray
import java.net.URLEncoder
class Lyrics {
    fun fetch(t: String, a: String): List<LyricLine> {
        try {
            val arr = JSONArray(java.net.URL("https://lrclib.net/api/search?q=${URLEncoder.encode("$t $a", "UTF-8")}").readText())
            for (i in 0 until arr.length()) { val s = arr.getJSONObject(i).optString("syncedLyrics", ""); if (s.isNotBlank()) return parse(s) }
        } catch (_: Exception) {}
        return emptyList()
    }
    private fun parse(lrc: String): List<LyricLine> {
        val out = ArrayList<LyricLine>(); val rx = Regex("\\[(\\d{1,2}):(\\d{2})(?:\\.(\\d{1,3}))?](.*)")
        for (l in lrc.lines()) { val m = rx.find(l.trim()); if (m != null) { val txt = m.groupValues[4].trim(); if (txt.isNotEmpty()) out.add(LyricLine(m.groupValues[1].toInt()*60000 + m.groupValues[2].toInt()*1000 + m.groupValues[3].padEnd(3,'0').toInt(), txt)) } }
        return out.sortedBy { it.timeMs }
    }
}
