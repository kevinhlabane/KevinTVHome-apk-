package com.kevin.tvhome

/** Edit these to personalise the dashboard. */
object Config {
    const val USER_NAME = "Kevin"
    const val CITY = "Mankweng"
    const val LAT = -23.8833
    const val LON = 29.7167

    /** Any RSS feed with <item><title>/<link> (and optionally media:thumbnail). */
    const val NEWS_URL = "https://feeds.bbci.co.uk/news/world/africa/rss.xml"

    const val MUSIC_PKG = "com.spotify.tv.android"

    /** Apps shown in "Your Apps", in order. Not-installed ones are skipped. */
    val APPS = listOf(
        "com.netflix.ninja",
        "com.google.android.youtube.tv",
        "com.showmax.showmax.google",
        "com.disney.disneyplus",
        "com.amazon.amazonvideo.livingroom",
        "com.dstvmobile.android",
        "com.spotify.tv.android"
    )
}
