package ru.project.pokupki

import android.os.Handler
import android.os.Looper
import android.view.Window
import android.view.WindowManager

object ScreenStay {
    const val DURATION_MS = 10L * 60L * 1000L

    fun holdsAt(heldAt: Long, now: Long, durationMs: Long = DURATION_MS): Boolean =
        now - heldAt < durationMs
}

class ScreenStayAwake(
    private val window: Window,
    private val handler: Handler = Handler(Looper.getMainLooper()),
    private val durationMs: Long = ScreenStay.DURATION_MS,
) {
    private val release = Runnable {
        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }

    fun hold() {
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        handler.removeCallbacks(release)
        handler.postDelayed(release, durationMs)
    }

    fun release() {
        handler.removeCallbacks(release)
        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }
}
