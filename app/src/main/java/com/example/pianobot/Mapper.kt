package com.example.pianobot

import android.content.Context
import android.graphics.PointF
import kotlin.math.max
import kotlin.math.min

object Mapper {
    const val BASE = 48 // C3. Dải đàn: 3 quãng tám = 36 nửa cung
    private val WHITE = intArrayOf(0, 2, 4, 5, 7, 9, 11)

    /** Chọn mức dịch quãng tám để nhiều nốt nằm trong dải đàn nhất. */
    fun bestShift(notes: List<Note>): Int {
        var best = 0
        var bestCount = -1
        for (s in -48..48 step 12) {
            val c = notes.count { it.midi + s in BASE until BASE + 36 }
            if (c > bestCount) { bestCount = c; best = s }
        }
        return best
    }

    /** midi -> chỉ số phím 0..20 (0 = DO hàng dưới, 20 = XI hàng trên). */
    fun key(midi: Int): Int {
        var m = midi
        while (m < BASE) m += 12
        while (m >= BASE + 36) m -= 12
        val oct = (m - BASE) / 12
        val semi = (m - BASE) % 12
        val deg = WHITE.indexOfLast { it <= semi }
        return oct * 7 + deg
    }

    private fun screen(ctx: Context): Pair<Float, Float> {
        val dm = ctx.resources.displayMetrics
        return max(dm.widthPixels, dm.heightPixels).toFloat() to min(dm.widthPixels, dm.heightPixels).toFloat()
    }

    fun saveCalibration(ctx: Context, x0: Float, x1: Float, y0: Float, y2: Float) {
        ctx.getSharedPreferences("cal", 0).edit()
            .putFloat("x0", x0).putFloat("x1", x1).putFloat("y0", y0).putFloat("y2", y2).apply()
    }

    fun point(ctx: Context, key: Int): PointF {
        val (w, h) = screen(ctx)
        val p = ctx.getSharedPreferences("cal", 0)
        val x0 = p.getFloat("x0", 0.233f * w)
        val x1 = p.getFloat("x1", 0.792f * w)
        val y0 = p.getFloat("y0", 0.252f * h)
        val y2 = p.getFloat("y2", 0.713f * h)
        val col = key % 7
        val row = key / 7 // 0 = hàng dưới
        val x = x0 + (x1 - x0) * col / 6f
        val y = y2 - (y2 - y0) * row / 2f
        return PointF(x, y)
    }
}
