package com.example.pianobot

import android.content.Context
import java.io.File

class Group(val timeMs: Long, val keys: List<Int>)

object Song {
    var groups: List<Group> = emptyList()
    var noteCount = 0

    fun save(ctx: Context, bytes: ByteArray) {
        File(ctx.filesDir, "song.mid").writeBytes(bytes)
    }

    /** Trả về số nốt đọc được, hoặc ném lỗi nếu file hỏng. */
    fun load(ctx: Context): Int {
        val f = File(ctx.filesDir, "song.mid")
        if (!f.exists()) return 0
        val notes = MidiParser.parse(f.readBytes())
        val shift = Mapper.bestShift(notes)
        val out = ArrayList<Group>()
        var curTime = -1000L
        var cur = LinkedHashSet<Int>()
        for (n in notes) {
            val k = Mapper.key(n.midi + shift)
            if (n.timeMs - curTime > 40) {
                if (cur.isNotEmpty()) out.add(Group(curTime, cur.toList()))
                curTime = n.timeMs
                cur = LinkedHashSet()
            }
            cur.add(k)
        }
        if (cur.isNotEmpty()) out.add(Group(curTime, cur.toList()))
        groups = out
        noteCount = notes.size
        return noteCount
    }
}
