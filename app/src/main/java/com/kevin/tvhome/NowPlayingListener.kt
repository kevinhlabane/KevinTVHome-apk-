package com.kevin.tvhome

import android.service.notification.NotificationListenerService

/** Empty on purpose: having this enabled lets MainActivity read active media sessions (Spotify etc). */
class NowPlayingListener : NotificationListenerService()
