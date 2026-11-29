package com.example.pianobot

data class Note(val timeMs: Long, val midi: Int)

object MidiParser {
    fun parse(data: ByteArray): List<Note> {
        var p = 0
        fun u8() = data[p++].toInt() and 0xFF
        fun u16() = (u8() shl 8) or u8()
        fun u32() = (u16() shl 16) or u16()
        fun vlq(): Int {
            var v = 0
            while (true) {
                val b = u8()
                v = (v shl 7) or (b and 0x7F)
                if (b and 0x80 == 0) return v
            }
        }
        require(data.size > 14 && String(data, 0, 4) == "MThd") { "Không phải file MIDI" }
        p = 4
        val headLen = u32(); u16()
        val nTracks = u16()
        var div = u16()
        if (div and 0x8000 != 0) div = 480
        p = 8 + headLen

        val tempos = ArrayList<Pair<Long, Int>>() // tick -> µs mỗi nốt đen
        val ons = ArrayList<Pair<Long, Int>>()    // tick -> midi

        for (t in 0 until nTracks) {
            if (p + 8 > data.size) break
            p += 4
            val len = u32()
            val end = minOf(p + len, data.size)
            var tick = 0L
            var status = 0
            while (p < end) {
                tick += vlq()
                val b = u8()
                if (b == 0xFF) {
                    val type = u8(); val l = vlq()
                    if (type == 0x51 && l == 3) {
                        val us = (u8() shl 16) or (u8() shl 8) or u8()
                        tempos.add(tick to us)
                        p += l - 3
                    } else p += l
                } else if (b == 0xF0 || b == 0xF7) {
                    p += vlq()
                } else {
                    if (b and 0x80 != 0) status = b else p--
                    val hi = status and 0xF0
                    val ch = status and 0x0F
                    val d1 = u8()
                    val d2 = if (hi == 0xC0 || hi == 0xD0) 0 else u8()
                    if (hi == 0x90 && d2 > 0 && ch != 9) ons.add(tick to d1)
                }
            }
            p = end
        }

        tempos.sortBy { it.first }
        if (tempos.isEmpty() || tempos[0].first > 0) tempos.add(0, 0L to 500000)

        fun tickToMs(tick: Long): Long {
            var ms = 0.0
            var lastTick = 0L
            var us = tempos[0].second
            for ((tt, tu) in tempos) {
                if (tt >= tick) break
                if (tt > lastTick) { ms += (tt - lastTick) * us / div / 1000.0; lastTick = tt }
                us = tu
            }
            ms += (tick - lastTick) * us / div / 1000.0
            return ms.toLong()
        }

        return ons.map { Note(tickToMs(it.first), it.second) }.sortedBy { it.timeMs }
    }
}
