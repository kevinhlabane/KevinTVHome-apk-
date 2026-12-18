package com.kevin.tvhome

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Outline
import android.graphics.drawable.Drawable
import android.view.View
import android.view.ViewOutlineProvider
import java.net.HttpURLConnection
import java.net.URL

data class Headline(val title: String, val link: String?, val image: String?)

object Util {
    fun launch(ctx: Context, pkg: String): Boolean {
        val pm = ctx.packageManager
        val i = pm.getLeanbackLaunchIntentForPackage(pkg)
            ?: pm.getLaunchIntentForPackage(pkg)
            ?: return false
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        ctx.startActivity(i)
        ctx.getSharedPreferences("home", Context.MODE_PRIVATE).edit().putString("last_pkg", pkg).apply()
        return true
    }

    fun installed(pm: PackageManager, pkg: String): Boolean =
        try { pm.getApplicationInfo(pkg, 0); true } catch (e: Exception) { false }

    fun banner(pm: PackageManager, pkg: String): Drawable? =
        try { pm.getApplicationBanner(pkg) ?: pm.getApplicationIcon(pkg) } catch (e: Exception) { null }

    fun icon(pm: PackageManager, pkg: String): Drawable? =
        try { pm.getApplicationIcon(pkg) } catch (e: Exception) { null }

    fun label(pm: PackageManager, pkg: String): String =
        try { pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString() } catch (e: Exception) { pkg }

    fun httpGet(url: String): String {
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = 8000; c.readTimeout = 8000
        c.setRequestProperty("User-Agent", "KevinTVHome/1.0")
        return c.inputStream.bufferedReader().use { it.readText() }
    }

    fun httpBitmap(url: String): Bitmap? = try {
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = 8000; c.readTimeout = 8000
        c.inputStream.use { BitmapFactory.decodeStream(it) }
    } catch (e: Exception) { null }

    fun focusScale(v: View, s: Float = 1.06f) {
        v.isFocusable = true
        v.setOnFocusChangeListener { view, has ->
            val t = if (has) s else 1f
            view.animate().scaleX(t).scaleY(t).setDuration(120).start()
        }
    }

    fun round(v: View, dp: Int) {
        val r = dp * v.resources.displayMetrics.density
        v.outlineProvider = object : ViewOutlineProvider() {
            override fun getOutline(view: View, o: Outline) {
                o.setRoundRect(0, 0, view.width, view.height, r)
            }
        }
        v.clipToOutline = true
    }

    fun weatherText(code: Int): String = when (code) {
        0 -> "Clear"
        1, 2 -> "Partly cloudy"
        3 -> "Cloudy"
        45, 48 -> "Fog"
        in 51..67 -> "Rain"
        in 71..77 -> "Snow"
        in 80..82 -> "Showers"
        in 95..99 -> "Storm"
        else -> ""
    }
}
