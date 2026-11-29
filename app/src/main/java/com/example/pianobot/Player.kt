package com.example.pianobot

import android.content.Context
import android.os.SystemClock
import android.widget.Toast

object Player {
    @Volatile var playing = false
    private var thread: Thread? = null
    var onChange: (() -> Unit)? = null

    fun toggle(ctx: Context) {
        if (playing) { stop(); return }
        if (PianoService.instance == null) {
            Toast.makeText(ctx, "Chưa bật Trợ năng cho PianoBot", Toast.LENGTH_LONG).show(); return
        }
        if (Song.groups.isEmpty()) {
            try { Song.load(ctx) } catch (_: Exception) {}
        }
        val groups = Song.groups
        if (groups.isEmpty()) {
            Toast.makeText(ctx, "Chưa chọn file MIDI", Toast.LENGTH_LONG).show(); return
        }
        val app = ctx.applicationContext
        playing = true
        onChange?.invoke()
        thread = Thread {
            try {
                val t0 = SystemClock.uptimeMillis() + 1000
                for (g in groups) {
                    if (!playing) break
                    val wait = t0 + g.timeMs - SystemClock.uptimeMillis()
                    if (wait > 0) Thread.sleep(wait)
                    if (!playing) break
                    PianoService.instance?.tap(g.keys.map { Mapper.point(app, it) })
                }
            } catch (_: InterruptedException) {
            }
            playing = false
            onChange?.invoke()
        }.also { it.start() }
    }

    fun stop() {
        playing = false
        thread?.interrupt()
    }
}
