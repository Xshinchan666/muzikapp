package com.echo.muzik.core
data class TrackItem(val id: String, val title: String, val artist: String, val thumbUrl: String?, val watchUrl: String)
data class ResolvedAudioSource(val streamUrl: String, val userAgent: String, val headers: Map<String, String>)
data class LyricLine(val timeMs: Int, val text: String)
