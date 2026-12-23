package io.github.mccreetan.n3deck.protocol

import io.github.mccreetan.n3deck.model.ControlId

/**
 * Wire protocol for the MiraBox / HotSpot Stream Dock N3 (USB 6603:1002).
 *
 * Every frame is a 1024-byte vendor HID output report. Android sends it to the
 * interrupt OUT endpoint directly (no report-ID prefix). Packets read back
 * from the interrupt IN endpoint are 512 bytes.
 */
object N3Protocol {
    const val VENDOR_ID = 0x6603
    const val PRODUCT_ID = 0x1002
    const val REPORT_OUT = 1024
    const val REPORT_IN = 512
    const val KEY_SIZE = 64
    val IMAGE_KEYS = 1..6
    private val PREFIX = byteArrayOf('C'.code.toByte(), 'R'.code.toByte(), 'T'.code.toByte(), 0, 0)

    fun command(tag: String, tail: ByteArray = ByteArray(0)): ByteArray {
        val out = ByteArray(REPORT_OUT)
        PREFIX.copyInto(out, 0)
        val tagBytes = tag.toByteArray(Charsets.US_ASCII)
        require(tagBytes.isNotEmpty())
        // Vendor tags are variable length (STP = 3 bytes, QUCMD = 5, CONNECT = 7).
        // The command is just PREFIX + tag + tail, zero-padded to the 1024-byte report.
        require(PREFIX.size + tagBytes.size + tail.size <= REPORT_OUT)
        tagBytes.copyInto(out, PREFIX.size)
        tail.copyInto(out, PREFIX.size + tagBytes.size)
        return out
    }

    /** Wake display. */
    fun wake(): ByteArray = command("DIS")
    /** Sleep display. */
    fun sleep(): ByteArray = command("HAN")
    /** Show all frames queued by BAT/LOG commands. */
    fun refresh(): ByteArray = command("STP")
    fun heartbeat(): ByteArray = command("CONNECT")
    fun disconnectNotice(): ByteArray = command("CLE", byteArrayOf(0, 0, 'D'.code.toByte(), 'C'.code.toByte()))

    fun brightness(percent: Int): ByteArray =
        command("LIG", byteArrayOf(0, 0, percent.coerceIn(0, 100).toByte()))

    fun deviceConfig(): ByteArray =
        command("QUCMD", byteArrayOf(0x1f, 0x11, 0x00, 0x11, 0x00, 0x11, 0x00))

    fun clearKey(key: Int): ByteArray {
        require(key in 1..255)
        return command("CLE", byteArrayOf(0, 0, 0, 0, key.toByte()))
    }

    fun clearAll(): ByteArray = command("CLE", byteArrayOf(0, 0, 0, 0, 0xff.toByte()))

    /** First packet of a key LCD JPEG stream. [key] is 1..6. */
    fun keyImageHeader(key: Int, byteLength: Int): ByteArray {
        require(key in IMAGE_KEYS)
        require(byteLength > 0)
        val tail = byteArrayOf(
            (byteLength ushr 24).toByte(), (byteLength ushr 16).toByte(),
            (byteLength ushr 8).toByte(), byteLength.toByte(), key.toByte()
        )
        return command("BAT", tail)
    }

    /** Pad one JPEG chunk to the exact 1024-byte report size. */
    fun imageChunk(jpeg: ByteArray, offset: Int): ByteArray {
        val out = ByteArray(REPORT_OUT)
        val remaining = jpeg.size - offset
        if (remaining > 0) jpeg.copyInto(out, 0, offset, offset + minOf(remaining, REPORT_OUT))
        return out
    }

    fun chunkCount(jpeg: ByteArray): Int = if (jpeg.isEmpty()) 0 else (jpeg.size + REPORT_OUT - 1) / REPORT_OUT

    /** Decode one 512-byte event packet into a physical event, if it is valid. */
    fun decodeInput(packet: ByteArray): N3Event? {
        if (packet.size < 11) return null
        if (packet[0] != 'A'.code.toByte() || packet[1] != 'C'.code.toByte() || packet[2] != 'K'.code.toByte()) return null
        if (packet[5] != 'O'.code.toByte() || packet[6] != 'K'.code.toByte()) return null
        val code = packet[9].toInt() and 0xff
        val state = packet[10].toInt() and 0xff
        if (code == 0xff) return null
        val key = when (code) {
            1, 2, 3, 4, 5, 6 -> code
            0x25 -> 7
            0x30 -> 8
            0x31 -> 9
            else -> null
        }
        if (key != null) {
            return if (state == 1) N3Event.KeyPressed(key) else N3Event.KeyReleased(key)
        }
        val knobPress = when (code) {
            0x33 -> 1
            0x34 -> 2
            0x35 -> 3
            else -> null
        }
        if (knobPress != null) {
            return if (state == 1) N3Event.KnobPressed(knobPress) else N3Event.KnobReleased(knobPress)
        }
        val rotation = when (code) {
            0x90 -> 1 to false
            0x91 -> 1 to true
            0x60 -> 2 to false
            0x61 -> 2 to true
            0x50 -> 3 to false
            0x51 -> 3 to true
            else -> null
        }
        if (rotation != null) return N3Event.KnobRotated(rotation.first, rotation.second, state)
        return N3Event.Unknown(code, state)
    }
}

sealed interface N3Event {
    data class KeyPressed(val key: Int) : N3Event
    data class KeyReleased(val key: Int) : N3Event
    data class KnobPressed(val knob: Int) : N3Event
    data class KnobReleased(val knob: Int) : N3Event
    /** [clockwise] is true for right / CW, false for left / CCW detents. */
    data class KnobRotated(val knob: Int, val clockwise: Boolean, val state: Int) : N3Event
    data class Unknown(val code: Int, val state: Int) : N3Event
}

fun N3Event.toControl(): ControlId? = when (this) {
    is N3Event.KeyPressed -> if (key <= 6) ControlId.forLcdKey(key) else ControlId.forButton(key)
    is N3Event.KnobPressed -> ControlId.forKnob(knob).third
    is N3Event.KnobRotated -> ControlId.forKnob(knob).let { if (clockwise) it.second else it.first }
    else -> null
}
