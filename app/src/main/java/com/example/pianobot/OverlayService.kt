package com.example.pianobot

import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class OverlayService : Service() {
    private lateinit var wm: WindowManager
    private var bar: LinearLayout? = null
    private var calView: View? = null
    private lateinit var playBtn: Button
    private val ui = Handler(Looper.getMainLooper())

    override fun onBind(i: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        val lp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL }

        playBtn = Button(this).apply { text = "▶"; setOnClickListener { Player.toggle(this@OverlayService) } }
        val calBtn = Button(this).apply { text = "Căn phím"; setOnClickListener { startCalibration() } }
        val closeBtn = Button(this).apply { text = "✕"; setOnClickListener { Player.stop(); stopSelf() } }

        bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundColor(Color.argb(160, 0, 0, 0))
            addView(playBtn); addView(calBtn); addView(closeBtn)
        }
        wm.addView(bar, lp)
        Player.onChange = { ui.post { playBtn.text = if (Player.playing) "■" else "▶" } }
    }

    private fun startCalibration() {
        if (calView != null) return
        val prompt = TextView(this).apply {
            textSize = 20f; setTextColor(Color.WHITE); gravity = Gravity.CENTER
            text = "Chạm vào phím DO (hàng TRÊN CÙNG)"
        }
        val v = FrameLikeView(prompt)
        calView = v
        val lp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        )
        wm.addView(v, lp)
        var step = 0
        var x0 = 0f; var y0 = 0f
        v.setOnTouchListener { _, e ->
            if (e.action == MotionEvent.ACTION_DOWN) {
                if (step == 0) {
                    x0 = e.rawX; y0 = e.rawY; step = 1
                    prompt.text = "Giờ chạm vào phím XI (hàng DƯỚI CÙNG)"
                } else {
                    Mapper.saveCalibration(this, x0, e.rawX, y0, e.rawY)
                    wm.removeView(v); calView = null
                }
            }
            true
        }
    }

    private fun FrameLikeView(child: View): LinearLayout = LinearLayout(this).apply {
        setBackgroundColor(Color.argb(120, 0, 0, 0))
        gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
        addView(child)
    }

    override fun onDestroy() {
        Player.onChange = null
        bar?.let { wm.removeView(it) }
        calView?.let { wm.removeView(it) }
        super.onDestroy()
    }
}
