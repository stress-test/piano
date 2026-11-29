package com.example.pianobot

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.OpenableColumns
import android.provider.Settings
import android.view.Gravity
import android.view.WindowManager
import android.widget.Button
import android.widget.CheckBox
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import kotlin.concurrent.thread

class MainActivity : Activity() {
    private lateinit var status: TextView
    private lateinit var progressText: TextView
    private lateinit var progressBar: ProgressBar
    private lateinit var listBox: LinearLayout
    private lateinit var settingsBox: LinearLayout
    private val ui = Handler(Looper.getMainLooper())

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun btn(t: String, f: () -> Unit) = Button(this).apply { text = t; setOnClickListener { f() } }

    private fun label(t: String, size: Float = 16f) = TextView(this).apply { text = t; textSize = size }

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        val pad = dp(16)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad * 2, pad, pad)
        }
        status = label("")
        progressText = label("", 14f)
        progressBar = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply { max = 100; visibility = android.view.View.GONE }
        listBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        settingsBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

        root.addView(label("PianoBot", 26f))
        root.addView(label("1. Cài đặt (làm 1 lần)", 18f))
        root.addView(btn("Bật Trợ năng (tìm PianoBot → Bật)") {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        })
        root.addView(btn("Cấp quyền hiện trên ứng dụng khác") {
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
        })
        root.addView(status)
        root.addView(label("\n2. Thư viện bài hát", 18f))
        root.addView(btn("➕ Thêm bài (MIDI hoặc MP3/âm thanh)") {
            startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE); type = "*/*"
                putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
            }, 1)
        })
        root.addView(progressText)
        root.addView(progressBar)
        root.addView(listBox)
        root.addView(settingsBox)
        root.addView(label("\n3. Chơi", 18f))
        root.addView(btn("Hiện bảng điều khiển nổi (rồi mở game)") {
            if (!Settings.canDrawOverlays(this)) {
                Toast.makeText(this, "Cấp quyền hiện trên ứng dụng khác trước", Toast.LENGTH_SHORT).show()
            } else if (!Session.ensureLoaded(this)) {
                Toast.makeText(this, "Hãy thêm và chọn một bài trước", Toast.LENGTH_SHORT).show()
            } else startForegroundService(Intent(this, OverlayService::class.java))
        })
        root.addView(label(
            "\nTrong game: mở bàn phím đàn, bấm \"Căn phím\" trên bảng nổi, chạm GIỮA phím DO hàng trên cùng rồi GIỮA phím XI hàng dưới cùng. " +
                "Kéo bảng bằng nút ≡ sang vùng trống bên trái. Bấm ▶ để đánh.", 14f))
        setContentView(ScrollView(this).apply { addView(root) })

        if (Build.VERSION.SDK_INT >= 33) requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 0)
        Player.endMode = getSharedPreferences("app", 0).getInt("endMode", 0)
        Session.ensureLoaded(this)
        refreshAll()
    }

    override fun onResume() { super.onResume(); refreshStatus() }

    private fun refreshAll() { refreshStatus(); refreshList(); buildSettings() }

    private fun refreshStatus() {
        status.text = "Trợ năng: " + (if (PianoService.instance != null) "đã bật ✓" else "chưa bật") +
            "\nHiện trên ứng dụng khác: " + (if (Settings.canDrawOverlays(this)) "đã cấp ✓" else "chưa cấp")
    }

    private fun refreshList() {
        listBox.removeAllViews()
        val songs = Library.list(this)
        if (songs.isEmpty()) { listBox.addView(label("Chưa có bài nào. Bấm ➕ để thêm.", 14f)); return }
        for (s in songs) {
            val cur = Session.meta?.id == s.id
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
            row.addView(TextView(this).apply {
                text = (if (cur) "● " else "○ ") + s.title + if (s.source == "audio") "  (từ mp3)" else ""
                textSize = 16f
                setPadding(0, dp(10), 0, dp(10))
                setOnClickListener { Session.open(this@MainActivity, s.id); refreshList(); buildSettings() }
            }, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
            row.addView(btn("Xóa") {
                AlertDialog.Builder(this).setMessage("Xóa \"${s.title}\"?")
                    .setPositiveButton("Xóa") { _, _ ->
                        if (Session.meta?.id == s.id) { Player.stop(); Session.forget() }
                        Library.delete(this, s.id); refreshList(); buildSettings()
                    }.setNegativeButton("Hủy", null).show()
            })
            listBox.addView(row)
        }
    }

    private fun buildSettings() {
        settingsBox.removeAllViews()
        val m = Session.meta ?: return
        val c = m.cfg
        settingsBox.addView(label("\nCài đặt riêng cho: ${m.title}", 17f))

        val presets = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        fun preset(t: String, f: () -> Unit) =
            presets.addView(btn(t) { f(); buildSettings() }, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        preset("Nguyên bản") { Session.update(this) { it.copy(exact = true) } }
        preset("Giai điệu") { Session.update(this) { it.copy(maxNotes = 1, minGap = 100, exact = false) } }
        preset("Cân bằng") { Session.update(this) { it.copy(maxNotes = 3, minGap = 70, exact = false) } }
        preset("Đầy đủ") { Session.update(this) { it.copy(maxNotes = 5, minGap = 50, exact = false) } }
        preset("Tự tối ưu") { Session.autoTune(this) }
        settingsBox.addView(presets)

        if (Session.infos.size > 1) {
            settingsBox.addView(label("Track nhạc cụ (nên chọn track giai điệu):", 14f))
            Session.infos.forEach { t ->
                settingsBox.addView(CheckBox(this).apply {
                    text = "Track ${t.index} ${t.name}: ${t.count} nốt, cao độ TB ${t.avgPitch}"
                    isChecked = t.index in c.tracks
                    setOnCheckedChangeListener { _, on ->
                        Session.update(this@MainActivity) { cfg -> cfg.copy(tracks = if (on) cfg.tracks + t.index else cfg.tracks - t.index) }
                        buildSettings()
                    }
                })
            }
        }

        if (c.exact) {
            val r = Arranger.exactReport(Session.all, c)
            settingsBox.addView(label("Chế độ NGUYÊN BẢN: đánh mọi nốt trong file, không lọc, không bỏ nốt.\n" +
                "${r.exactOctave}/${r.total} nốt đúng quãng tám gốc" +
                (if (r.folded > 0) ", ${r.folded} nốt nằm ngoài dải 3 quãng tám của đàn nên bị gập quãng tám" else "") +
                (if (r.accidental > 0) ", ${r.accidental} nốt thăng/giáng không có phím nên bị hạ nửa cung" else "") + ".", 14f))
            settingsBox.addView(btn("Tự đổi giọng cho vừa 21 phím trắng: " + if (c.autoKey) "BẬT" else "TẮT") {
                Session.update(this) { it.copy(autoKey = !it.autoKey) }; buildSettings()
            })
            settingsBox.addView(btn("Đàn có phím đen: " + if (c.black) "CÓ" else "KHÔNG (đàn của bạn)") {
                Session.update(this) { it.copy(black = !it.black) }; buildSettings()
            })
            addTranspose(c)
            addFooter()
            return
        }

        fun cycle(name: String, cur: Int, opts: IntArray, unit: String, set: (ArrangeConfig, Int) -> ArrangeConfig) {
            settingsBox.addView(btn("$name: $cur$unit") {
                val next = opts[(opts.indexOf(cur) + 1) % opts.size]
                Session.update(this) { set(it, next) }; buildSettings()
            })
        }
        cycle("Số nốt tối đa cùng lúc", c.maxNotes, intArrayOf(1, 2, 3, 4, 5), "") { cfg, v -> cfg.copy(maxNotes = v) }
        cycle("Bỏ nốt nhẹ hơn (velocity)", c.minVel, intArrayOf(0, 40, 50, 60, 70), "") { cfg, v -> cfg.copy(minVel = v) }
        cycle("Khoảng cách tối thiểu giữa 2 lần bấm", c.minGap, intArrayOf(50, 70, 100, 150, 200, 300), " ms") { cfg, v -> cfg.copy(minGap = v) }

        fun toggle(name: String, on: Boolean, offText: String, set: (ArrangeConfig, Boolean) -> ArrangeConfig) {
            settingsBox.addView(btn("$name: " + if (on) "BẬT" else offText) {
                Session.update(this) { set(it, !on) }; buildSettings()
            })
        }
        toggle("Tự động làm sạch nốt", c.auto, "TẮT") { cfg, v -> cfg.copy(auto = v) }
        toggle("Tự đổi giọng cho vừa 21 phím trắng", c.autoKey, "TẮT") { cfg, v -> cfg.copy(autoKey = v) }
        toggle("Gập nốt ngoài dải vào đàn", c.fold, "TẮT (bỏ nốt)") { cfg, v -> cfg.copy(fold = v) }

        addTranspose(c)
        addFooter()
    }

    private fun addTranspose(c: ArrangeConfig) {
        val tr = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        tr.addView(btn("−") { Session.update(this) { it.copy(transpose = (it.transpose - 1).coerceIn(-12, 12)) }; buildSettings() })
        tr.addView(TextView(this).apply { text = "  Dịch giọng: ${if (c.transpose > 0) "+" else ""}${c.transpose} nửa cung  "; textSize = 15f })
        tr.addView(btn("+") { Session.update(this) { it.copy(transpose = (it.transpose + 1).coerceIn(-12, 12)) }; buildSettings() })
        settingsBox.addView(tr)

    }

    private fun addFooter() {
        val modes = arrayOf("Hết bài thì dừng", "Hết bài thì lặp lại bài", "Hết bài thì sang bài kế")
        settingsBox.addView(btn(modes[Player.endMode]) {
            Player.endMode = (Player.endMode + 1) % 3
            getSharedPreferences("app", 0).edit().putInt("endMode", Player.endMode).apply()
            buildSettings()
        })

        val g = Session.groups
        val dens = Arranger.density(g)
        val sec = Session.durationMs / 1000
        settingsBox.addView(label(
            "→ ${g.size} lần bấm, dài ${sec / 60}:${"%02d".format(sec % 60)}, tối đa khoảng $dens lần bấm/giây" +
                if (dens > 9) "\n⚠ Hơi dày, có thể bị sót nốt: hãy bấm \"Tự tối ưu\" hoặc \"Giai điệu\"." else "", 14f))
    }

    private fun progress(text: String, pct: Int = -1) = ui.post {
        progressText.text = text
        progressBar.visibility = if (pct >= 0) android.view.View.VISIBLE else android.view.View.GONE
        if (pct >= 0) progressBar.progress = pct
    }

    private fun displayName(uri: Uri): String {
        var n: String? = null
        contentResolver.query(uri, null, null, null, null)?.use {
            if (it.moveToFirst()) { val i = it.getColumnIndex(OpenableColumns.DISPLAY_NAME); if (i >= 0) n = it.getString(i) }
        }
        return (n ?: "Bài mới").substringBeforeLast('.')
    }

    private fun isMidi(uri: Uri): Boolean =
        contentResolver.openInputStream(uri)?.use { s ->
            val h = ByteArray(4); s.read(h) == 4 && String(h, Charsets.ISO_8859_1) == "MThd"
        } ?: false

    override fun onActivityResult(req: Int, res: Int, data: Intent?) {
        super.onActivityResult(req, res, data)
        if (req != 1 || res != RESULT_OK || data == null) return
        val uris = ArrayList<Uri>()
        data.data?.let { uris.add(it) }
        data.clipData?.let { cd -> for (i in 0 until cd.itemCount) uris.add(cd.getItemAt(i).uri) }
        if (uris.isEmpty()) return
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        thread {
            var lastId: String? = null
            for ((i, uri) in uris.withIndex()) {
                val name = displayName(uri)
                val tag = "(${i + 1}/${uris.size}) $name"
                try {
                    lastId = if (isMidi(uri)) {
                        progress("$tag: đang đọc MIDI...", 0)
                        val bytes = contentResolver.openInputStream(uri)!!.use { it.readBytes() }
                        Library.addMidi(this, name, bytes, "mid").id
                    } else {
                        progress("$tag: đang giải mã âm thanh...", 0)
                        val audio = AudioDecoder.decode(this, uri) { p -> progress("$tag: giải mã ${(p * 100).toInt()}%", (p * 100).toInt()) }
                        if (audio.size < BasicPitch.SR) throw IllegalArgumentException("Âm thanh quá ngắn")
                        val runner = OrtRunner(this)
                        val raw = try {
                            BasicPitch.transcribe(audio, runner::infer) { d, n -> progress("$tag: nhận diện nốt $d/$n", d * 100 / n) }
                        } finally { runner.close() }
                        Library.addNotes(this, name, MidiWriter.fromRaw(raw), "audio").id
                    }
                } catch (e: Throwable) {
                    ui.post { Toast.makeText(this, "Lỗi \"$name\": ${e.message ?: e.javaClass.simpleName}", Toast.LENGTH_LONG).show() }
                }
            }
            ui.post {
                window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                progress("Xong.")
                lastId?.let { Session.open(this, it) }
                refreshAll()
            }
        }
    }
}
