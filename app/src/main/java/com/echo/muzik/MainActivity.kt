package com.echo.muzik
import android.content.*
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.*
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.echo.muzik.core.LyricLine
import com.echo.muzik.core.TrackItem
import com.echo.muzik.extensions.InnerTubeExt
import com.echo.muzik.innertube.InnerTube
import com.echo.muzik.lyrics.Lyrics
import com.echo.muzik.playback.Resolver
import com.yausername.youtubedl_android.YoutubeDL
import java.net.URL
import java.util.concurrent.Executors
import kotlin.concurrent.thread

class MainActivity : AppCompatActivity() {
    private var service: MusicPlaybackService? = null
    private var bound = false
    private val pool = Executors.newFixedThreadPool(4)
    private val ui = Handler(Looper.getMainLooper())
    private val tracks = ArrayList<TrackItem>()
    private var adapter: BaseAdapter? = null
    private var lyricsList: List<LyricLine> = emptyList()
    private lateinit var inner: InnerTube
    private lateinit var resolver: Resolver

    private val conn = object : ServiceConnection {
        override fun onServiceConnected(n: ComponentName?, s: IBinder?) {
            service = (s as MusicPlaybackService.Binder).get(); bound = true
            service?.onStateChanged = { ui.post { syncUI() } }
        }
        override fun onServiceDisconnected(n: ComponentName?) { bound = false; service = null }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        inner = InnerTube(); resolver = Resolver(inner, InnerTubeExt())
        bindService(Intent(this, MusicPlaybackService::class.java), conn, Context.BIND_AUTO_CREATE)
        thread { try { YoutubeDL.getInstance().init(application) } catch (_: Exception) {} }
        setupUI()
    }

    private fun setupUI() {
        val etSearch = findViewById<EditText>(R.id.etSearch)
        val btnSearch = findViewById<ImageButton>(R.id.btnSearch)
        val lvTracks = findViewById<ListView>(R.id.lvTracks)
        
        adapter = object : BaseAdapter() {
            override fun getCount() = tracks.size
            override fun getItem(p: Int) = tracks[p]
            override fun getItemId(p: Int) = p.toLong()
            override fun getView(p: Int, v: View?, parent: ViewGroup?): View {
                val view = v ?: LayoutInflater.from(this@MainActivity).inflate(R.layout.item_track, parent, false)
                val t = tracks[p]
                view.findViewById<TextView>(R.id.tvTitle).text = t.title
                view.findViewById<TextView>(R.id.tvArtist).text = t.artist
                val iv = view.findViewById<ImageView>(R.id.ivThumb)
                iv.setImageResource(android.R.color.darker_gray)
                if (!t.thumbUrl.isNullOrBlank()) pool.execute { try { val b = BitmapFactory.decodeStream(URL(t.thumbUrl).openStream()); ui.post { iv.setImageBitmap(b) } } catch (_: Exception) {} }
                return view
            }
        }
        lvTracks.adapter = adapter

        btnSearch.setOnClickListener {
            val q = etSearch.text.toString().trim()
            if (q.isNotEmpty()) {
                Toast.makeText(this, "Mencari...", Toast.LENGTH_SHORT).show()
                pool.execute { val res = inner.search(q); ui.post { tracks.clear(); tracks.addAll(res); adapter?.notifyDataSetChanged() } }
            }
        }

        lvTracks.setOnItemClickListener { _, _, p, _ -> playTrack(tracks[p]) }
        findViewById<LinearLayout>(R.id.miniPlayer).setOnClickListener { findViewById<LinearLayout>(R.id.fullPlayer).visibility = View.VISIBLE }
        findViewById<ImageButton>(R.id.btnClosePlayer).setOnClickListener { findViewById<LinearLayout>(R.id.fullPlayer).visibility = View.GONE }
        findViewById<ImageButton>(R.id.btnMiniPlay).setOnClickListener { service?.toggle() }
        findViewById<ImageButton>(R.id.btnPlay).setOnClickListener { service?.toggle() }
        
        val seek = findViewById<SeekBar>(R.id.seekBar)
        seek.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(s: SeekBar?, prog: Int, fromUser: Boolean) { if (fromUser) service?.seekTo(prog.toLong()) }
            override fun onStartTrackingTouch(s: SeekBar?) {}
            override fun onStopTrackingTouch(s: SeekBar?) {}
        })

        ui.post(object : Runnable {
            override fun run() {
                service?.let {
                    seek.max = it.getDur().toInt(); seek.progress = it.getPos().toInt()
                    findViewById<TextView>(R.id.tvCurrentTime).text = fmt(it.getPos())
                    findViewById<TextView>(R.id.tvTotalTime).text = fmt(it.getDur())
                    if (lyricsList.isNotEmpty()) findViewById<TextView>(R.id.tvLyrics).text = lyricsList.lastOrNull { l -> l.timeMs <= it.getPos() }?.text ?: ""
                }
                ui.postDelayed(this, 500)
            }
        })
    }

    private fun playTrack(t: TrackItem) {
        findViewById<LinearLayout>(R.id.miniPlayer).visibility = View.VISIBLE
        findViewById<TextView>(R.id.tvMiniTitle).text = t.title
        findViewById<TextView>(R.id.tvMiniArtist).text = t.artist
        findViewById<TextView>(R.id.tvFullTitle).text = t.title
        findViewById<TextView>(R.id.tvFullArtist).text = t.artist
        
        pool.execute {
            val res = resolver.resolve(t.watchUrl)
            if (res != null) {
                var bmp: Bitmap? = null
                try { bmp = BitmapFactory.decodeStream(URL(t.thumbUrl).openStream()) } catch (_: Exception) {}
                val finalBmp = bmp
                ui.post {
                    findViewById<ImageView>(R.id.ivMiniCover).setImageBitmap(finalBmp)
                    findViewById<ImageView>(R.id.ivFullCover).setImageBitmap(finalBmp)
                    service?.play(res, t.title, t.artist, finalBmp)
                }
            } else ui.post { Toast.makeText(this, "Gagal memuat audio", Toast.LENGTH_SHORT).show() }
            lyricsList = Lyrics().fetch(t.title, t.artist)
        }
    }

    private fun syncUI() {
        val icon = if (service?.isPlaying() == true) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play
        findViewById<ImageButton>(R.id.btnMiniPlay).setImageResource(icon)
        findViewById<ImageButton>(R.id.btnPlay).setImageResource(icon)
    }
    private fun fmt(ms: Long): String = "${ms/60000}:${String.format("%02d", (ms/1000)%60)}"
    override fun onDestroy() { super.onDestroy(); if(bound) unbindService(conn); pool.shutdown() }
}
