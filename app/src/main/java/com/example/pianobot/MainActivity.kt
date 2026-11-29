package com.example.pianobot

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {
    private lateinit var status: TextView

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        val pad = (16 * resources.displayMetrics.density).toInt()
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad * 2, pad, pad)
        }
        fun btn(t: String, f: () -> Unit) = Button(this).apply {
            text = t; setOnClickListener { f() }
        }.also { root.addView(it) }

        status = TextView(this).apply { textSize = 16f }
        root.addView(TextView(this).apply { text = "PianoBot"; textSize = 26f })
        btn("1. Bật Trợ năng (tìm PianoBot → Bật)") {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }
        btn("2. Cấp quyền hiện trên ứng dụng khác") {
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
        }
        btn("3. Chọn file MIDI (.mid)") {
            startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE); type = "*/*"
            }, 1)
        }
        btn("4. Hiện nút nổi (rồi mở game)") {
            if (!Settings.canDrawOverlays(this)) {
                Toast.makeText(this, "Làm bước 2 trước", Toast.LENGTH_SHORT).show()
            } else startService(Intent(this, OverlayService::class.java))
        }
        root.addView(status)
        root.addView(TextView(this).apply {
            text = "\nTrong game: bấm \"Căn phím\" trên nút nổi, chạm DO hàng trên cùng rồi XI hàng dưới cùng. Sau đó bấm ▶."
        })
        setContentView(root)
        refresh()
    }

    private fun refresh() {
        status.text = "Trợ năng: " + (if (PianoService.instance != null) "đã bật" else "chưa bật") +
            "\nBài hát: " + (if (Song.noteCount > 0) "${Song.noteCount} nốt" else "chưa chọn")
    }

    override fun onResume() { super.onResume(); refresh() }

    override fun onActivityResult(req: Int, res: Int, data: Intent?) {
        super.onActivityResult(req, res, data)
        val uri = data?.data ?: return
        if (req == 1 && res == RESULT_OK) {
            try {
                val bytes = contentResolver.openInputStream(uri)!!.use { it.readBytes() }
                Song.save(this, bytes)
                val n = Song.load(this)
                Toast.makeText(this, "Đọc được $n nốt", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Toast.makeText(this, "Lỗi: ${e.message}", Toast.LENGTH_LONG).show()
            }
            refresh()
        }
    }
}
