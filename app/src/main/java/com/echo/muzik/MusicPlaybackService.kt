package com.echo.muzik
import android.app.*
import android.content.Intent
import android.graphics.Bitmap
import android.os.Binder
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import com.echo.muzik.core.ResolvedAudioSource

class MusicPlaybackService : Service() {
    inner class Binder : android.os.Binder() { fun get() = this@MusicPlaybackService }
    var player: ExoPlayer? = null
    var currentTitle = "Muzik"; var currentArtist = "Echo"; var currentCover: Bitmap? = null
    var onStateChanged: (() -> Unit)? = null
    var onError: (() -> Unit)? = null

    override fun onBind(intent: Intent?): IBinder = Binder()
    override fun onCreate() {
        super.onCreate()
        getSystemService(NotificationManager::class.java).createNotificationChannel(NotificationChannel("muzik", "Muzik", NotificationManager.IMPORTANCE_LOW))
        player = ExoPlayer.Builder(this).build().apply {
            addListener(object : Player.Listener {
                override fun onIsPlayingChanged(isPlaying: Boolean) { notifyState() }
                override fun onPlaybackStateChanged(state: Int) { if (state == Player.STATE_READY || state == Player.STATE_ENDED) notifyState() }
                override fun onPlayerError(error: androidx.media3.common.PlaybackException) { onError?.invoke() }
            })
        }
    }
    fun play(res: ResolvedAudioSource, title: String, artist: String, cover: Bitmap?) {
        currentTitle = title; currentArtist = artist; currentCover = cover
        val src = ProgressiveMediaSource.Factory(DefaultHttpDataSource.Factory().setUserAgent(res.userAgent).setDefaultRequestProperties(res.headers).setAllowCrossProtocolRedirects(true)).createMediaSource(MediaItem.fromUri(res.streamUrl))
        player?.apply { stop(); setMediaSource(src); prepare(); playWhenReady = true }
        notifyState()
    }
    fun toggle() { player?.let { if (it.isPlaying) it.pause() else it.play() }; notifyState() }
    fun isPlaying() = player?.isPlaying == true
    fun seekTo(ms: Long) { player?.seekTo(ms) }
    fun getPos() = player?.currentPosition ?: 0L
    fun getDur() = player?.duration ?: 0L
    private fun notifyState() {
        onStateChanged?.invoke()
        startForeground(1, NotificationCompat.Builder(this, "muzik").setContentTitle(currentTitle).setContentText(currentArtist).setSmallIcon(android.R.drawable.ic_media_play).setLargeIcon(currentCover).setOngoing(isPlaying()).build())
    }
    override fun onDestroy() { super.onDestroy(); player?.release(); player = null }
}
