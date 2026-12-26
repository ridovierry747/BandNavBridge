package com.bandnavbridge.app

import android.app.Application
import com.bandnavbridge.app.service.NotificationForwarder
import com.bandnavbridge.app.state.BridgeStateHolder

class BandNavBridgeApp : Application() {
    override fun onCreate() {
        super.onCreate()
        BridgeStateHolder.init(this)
        NotificationForwarder.ensureChannel(this)
    }
}
