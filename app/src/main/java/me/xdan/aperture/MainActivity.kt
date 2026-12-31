package me.xdan.aperture

import android.content.Intent
import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import me.xdan.aperture.companion.CompanionHub
import me.xdan.aperture.companion.LanPreferencesSyncer
import me.xdan.aperture.ui.ApertureApp
import me.xdan.aperture.ui.ApertureAppState
import org.koin.android.ext.android.get
import org.koin.android.ext.android.inject

class MainActivity : ComponentActivity() {
    private val companionHub: CompanionHub by inject()
    private val lanPrefSyncer: LanPreferencesSyncer by inject()
    private lateinit var appState: ApertureAppState

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        appState = ApertureAppState(get())
        handleWatchIntent(intent)

        enableEdgeToEdge()
        setContent {
            ApertureApp(appState = appState, onExit = ::finish)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleWatchIntent(intent)
    }

    private fun handleWatchIntent(intent: Intent?) {
        val data = intent?.data ?: return
        if (data.scheme == "aperture" && data.host == "watch") {
            val key = data.getQueryParameter("key")?.let(me.xdan.aperture.domain.model.MediaKey::parse)
                ?: data.getQueryParameter("mediaId")?.toLongOrNull()?.let(me.xdan.aperture.domain.model.MediaKey::Local)
            if (key != null) {
                appState.pendingWatchKey = key
            }
        }
    }

    override fun onStart() {
        super.onStart()
        companionHub.start()
        lanPrefSyncer.start()
    }

    override fun onStop() {
        lanPrefSyncer.stop()
        companionHub.stop()
        super.onStop()
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        if (appState.onKeyDown(keyCode.toLong(), isBack = keyCode == KeyEvent.KEYCODE_BACK)) return true
        return super.onKeyDown(keyCode, event)
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent): Boolean {
        if (appState.onKeyUp(keyCode.toLong())) return true
        return super.onKeyUp(keyCode, event)
    }
}

