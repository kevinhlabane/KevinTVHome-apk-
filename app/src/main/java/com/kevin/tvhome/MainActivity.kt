package com.kevin.tvhome

import android.app.Activity
import android.content.ComponentName
import android.content.Intent
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.StringReader

class MainActivity : Activity() {

    private val h = Handler(Looper.getMainLooper())
    private var headlines: List<Headline> = emptyList()
    private var newsIdx = 0
    private var ticks = 0
    private var controller: MediaController? = null

    private val tick = object : Runnable {
        override fun run() {
            updateMusic()
            ticks++
            if (ticks % 3 == 0) rotateNews()
            if (ticks % 400 == 0) { loadWeather(); loadNews() }
            h.postDelayed(this, 3000)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        findViewById<TextView>(R.id.user_name).text = Config.USER_NAME
        findViewById<TextView>(R.id.avatar).text = Config.USER_NAME.take(1).uppercase()
        wireStatic()
        buildApps()
        loadWeather()
        loadNews()
    }

    override fun onResume() {
        super.onResume()
        buildApps()
        refreshRecent()
        h.removeCallbacks(tick)
        h.post(tick)
    }

    override fun onPause() {
        super.onPause()
        h.removeCallbacks(tick)
    }

    @Deprecated("Home screen: ignore Back")
    override fun onBackPressed() { /* stay on home */ }

    // ---------- wiring ----------

    private fun wireStatic() {
        findViewById<View>(R.id.search).setOnClickListener { openSearch() }
        findViewById<View>(R.id.see_all).setOnClickListener { openAll() }
        findViewById<View>(R.id.side_apps).setOnClickListener { openAll() }
        findViewById<View>(R.id.side_home).setOnClickListener { findViewById<View>(R.id.card_recent).requestFocus() }
        findViewById<View>(R.id.side_media).setOnClickListener {
            if (!Util.launch(this, Config.MUSIC_PKG)) toast("Music app not installed")
        }
        findViewById<View>(R.id.side_settings).setOnClickListener {
            try { startActivity(Intent(Settings.ACTION_SETTINGS)) } catch (e: Exception) { toast("Settings unavailable") }
        }

        findViewById<View>(R.id.card_news).setOnClickListener {
            val link = headlines.getOrNull(newsIdx)?.link
            if (link != null) {
                try { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(link))) } catch (e: Exception) { toast("No browser found") }
            }
        }

        findViewById<View>(R.id.card_music).setOnClickListener {
            if (!hasListenerAccess()) {
                try { startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) } catch (e: Exception) { toast("Open Settings > Notification access") }
            } else if (controller == null) {
                Util.launch(this, Config.MUSIC_PKG)
            }
        }
        findViewById<View>(R.id.btn_prev).setOnClickListener { controller?.transportControls?.skipToPrevious() }
        findViewById<View>(R.id.btn_next).setOnClickListener { controller?.transportControls?.skipToNext() }
        findViewById<View>(R.id.btn_play).setOnClickListener {
            val c = controller ?: return@setOnClickListener
            if (c.playbackState?.state == PlaybackState.STATE_PLAYING) c.transportControls.pause() else c.transportControls.play()
        }

        listOf(R.id.card_recent, R.id.card_news, R.id.card_music, R.id.search)
            .forEach { Util.focusScale(findViewById(it), 1.03f) }
        listOf(R.id.btn_prev, R.id.btn_play, R.id.btn_next, R.id.side_home, R.id.side_apps, R.id.side_media, R.id.side_settings, R.id.see_all)
            .forEach { Util.focusScale(findViewById(it), 1.12f) }

        Util.round(findViewById(R.id.recent_img), 12)
        Util.round(findViewById(R.id.news_img), 12)
        Util.round(findViewById(R.id.music_art), 12)
    }

    private fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_SHORT).show()

    private fun openAll() = startActivity(Intent(this, AllAppsActivity::class.java))

    private fun openSearch() {
        try { startActivity(Intent(Intent.ACTION_ASSIST)) } catch (e: Exception) { toast("Search isn't available") }
    }

    // ---------- apps row + recently ----------

    private fun buildApps() {
        val row = findViewById<LinearLayout>(R.id.apps_row)
        row.removeAllViews()
        val pm = packageManager
        val d = resources.displayMetrics.density
        for (pkg in Config.APPS) {
            if (!Util.installed(pm, pkg)) continue
            val tile = FrameLayout(this)
            tile.setBackgroundResource(R.drawable.bg_card)
            val p = (3 * d).toInt()
            tile.setPadding(p, p, p, p)
            tile.isClickable = true
            val img = ImageView(this)
            img.scaleType = ImageView.ScaleType.CENTER_CROP
            img.setImageDrawable(Util.banner(pm, pkg))
            img.contentDescription = Util.label(pm, pkg)
            Util.round(img, 10)
            tile.addView(img, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
            tile.setOnClickListener { Util.launch(this, pkg) }
            Util.focusScale(tile, 1.08f)
            val lp = LinearLayout.LayoutParams((152 * d).toInt(), (86 * d).toInt())
            lp.marginEnd = (14 * d).toInt()
            row.addView(tile, lp)
        }
    }

    private fun refreshRecent() {
        val pm = packageManager
        val saved = getSharedPreferences("home", MODE_PRIVATE).getString("last_pkg", null)
        val pkg = saved?.takeIf { Util.installed(pm, it) } ?: Config.APPS.firstOrNull { Util.installed(pm, it) } ?: return
        findViewById<ImageView>(R.id.recent_img).setImageDrawable(Util.banner(pm, pkg))
        findViewById<TextView>(R.id.recent_sub).text = "Continue with ${Util.label(pm, pkg)}"
        findViewById<View>(R.id.card_recent).setOnClickListener { Util.launch(this, pkg) }
    }

    // ---------- weather ----------

    private fun loadWeather() {
        Thread {
            try {
                val url = "https://api.open-meteo.com/v1/forecast?latitude=${Config.LAT}&longitude=${Config.LON}&current=temperature_2m,weather_code"
                val cur = JSONObject(Util.httpGet(url)).getJSONObject("current")
                val t = Math.round(cur.getDouble("temperature_2m")).toInt()
                val label = Util.weatherText(cur.getInt("weather_code"))
                runOnUiThread {
                    findViewById<TextView>(R.id.weather_temp).text = "$t°"
                    findViewById<TextView>(R.id.weather_city).text =
                        if (label.isEmpty()) Config.CITY else "${Config.CITY} · $label"
                }
            } catch (e: Exception) { /* offline: keep old values */ }
        }.start()
    }

    // ---------- news ----------

    private fun loadNews() {
        Thread {
            try {
                val list = parseRss(Util.httpGet(Config.NEWS_URL))
                if (list.isNotEmpty()) runOnUiThread { headlines = list; newsIdx = 0; showNews() }
            } catch (e: Exception) { /* keep old */ }
        }.start()
    }

    private fun parseRss(xml: String): List<Headline> {
        val p = XmlPullParserFactory.newInstance().newPullParser()
        p.setInput(StringReader(xml))
        val out = ArrayList<Headline>()
        var inItem = false
        var title: String? = null
        var link: String? = null
        var img: String? = null
        var ev = p.eventType
        while (ev != XmlPullParser.END_DOCUMENT) {
            if (ev == XmlPullParser.START_TAG) {
                when (p.name) {
                    "item" -> { inItem = true; title = null; link = null; img = null }
                    "title" -> if (inItem) title = p.nextText()
                    "link" -> if (inItem) link = p.nextText()
                    "thumbnail", "enclosure" -> if (inItem) img = p.getAttributeValue(null, "url") ?: img
                }
            } else if (ev == XmlPullParser.END_TAG && p.name == "item") {
                inItem = false
                val t = title
                if (t != null) out.add(Headline(t.trim(), link?.trim(), img))
            }
            ev = p.next()
        }
        return out.take(10)
    }

    private fun rotateNews() {
        if (headlines.size < 2) return
        newsIdx = (newsIdx + 1) % headlines.size
        showNews()
    }

    private fun showNews() {
        val hl = headlines.getOrNull(newsIdx) ?: return
        findViewById<TextView>(R.id.news_title).text = hl.title
        val imgView = findViewById<ImageView>(R.id.news_img)
        val url = hl.image
        if (url == null) { imgView.setImageDrawable(null); return }
        val idx = newsIdx
        Thread {
            val big = Util.httpBitmap(url.replace("/240/", "/800/")) ?: Util.httpBitmap(url)
            runOnUiThread { if (idx == newsIdx && big != null) imgView.setImageBitmap(big) }
        }.start()
    }

    // ---------- music ----------

    private fun hasListenerAccess(): Boolean =
        Settings.Secure.getString(contentResolver, "enabled_notification_listeners")?.contains(packageName) == true

    private fun updateMusic() {
        val title = findViewById<TextView>(R.id.music_title)
        val artist = findViewById<TextView>(R.id.music_artist)
        val art = findViewById<ImageView>(R.id.music_art)
        val play = findViewById<ImageView>(R.id.btn_play)

        if (!hasListenerAccess()) {
            controller = null
            title.text = "Enable now playing"
            artist.text = "Select this card to allow"
            art.setImageDrawable(null)
            play.setImageResource(R.drawable.ic_play)
            return
        }

        val sessions = try {
            val msm = getSystemService(MEDIA_SESSION_SERVICE) as MediaSessionManager
            msm.getActiveSessions(ComponentName(this, NowPlayingListener::class.java))
        } catch (e: Exception) { emptyList<MediaController>() }

        controller = sessions.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING }
            ?: sessions.firstOrNull()

        val md = controller?.metadata
        if (md == null) {
            title.text = "Nothing playing"
            artist.text = "Select to open Spotify"
            art.setImageDrawable(null)
            play.setImageResource(R.drawable.ic_play)
            return
        }
        title.text = md.getString(MediaMetadata.METADATA_KEY_TITLE) ?: ""
        artist.text = md.getString(MediaMetadata.METADATA_KEY_ARTIST) ?: ""
        val bmp = md.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: md.getBitmap(MediaMetadata.METADATA_KEY_ART)
            ?: md.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
        if (bmp != null) art.setImageBitmap(bmp)
        val playing = controller?.playbackState?.state == PlaybackState.STATE_PLAYING
        play.setImageResource(if (playing) R.drawable.ic_pause else R.drawable.ic_play)
    }
}
