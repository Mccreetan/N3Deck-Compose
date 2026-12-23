package io.github.mccreetan.n3deck.protocol

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Protocol layout checks derived from the recovered vendor transport:
 * PREFIX + tag + tail, zero padded to a 1024-byte output report.
 */
class N3ProtocolTest {

    private fun ByteArray.hex(offset: Int, length: Int): String =
        (offset until offset + length).joinToString(" ") { "%02X".format(this[it]) }

    private fun report(tag: String, vararg tail: Int): ByteArray =
        N3Protocol.command(tag, ByteArray(tail.size) { tail[it].toByte() })

    @Test
    fun `command frames are 1024 bytes with vendor prefix and zero padding`() {
        val frame = N3Protocol.refresh()
        assertEquals(N3Protocol.REPORT_OUT, frame.size)
        // CRT\0\0STP
        assertEquals("43 52 54 00 00 53 54 50", frame.hex(0, 8))
        assertTrue(frame.drop(8).all { it == 0.toByte() })
    }

    @Test
    fun `multi-byte vendor tags are not rejected as too long`() {
        // CONNECT (7 bytes) and QUCMD (5 bytes) are sent during every handshake.
        assertEquals("43 52 54 00 00 43 4F 4E 4E 45 43 54", N3Protocol.heartbeat().hex(0, 12))
        val config = N3Protocol.deviceConfig()
        assertEquals(N3Protocol.REPORT_OUT, config.size)
        assertEquals("43 52 54 00 00 51 55 43 4D 44 1F 11 00 11 00 11 00", config.hex(0, 17))
        assertTrue(config.drop(17).all { it == 0.toByte() })
    }

    @Test
    fun `brightness uses offset 10 and clamps to 0 to 100`() {
        assertEquals("43 52 54 00 00 4C 49 47 00 00 52", N3Protocol.brightness(82).hex(0, 11))
        assertEquals(100, N3Protocol.brightness(255)[10].toInt() and 0xFF)
        assertEquals(0, N3Protocol.brightness(-5)[10].toInt() and 0xFF)
    }

    @Test
    fun `key lcd header is BAT plus big-endian length plus key`() {
        val header = N3Protocol.keyImageHeader(6, 0x01020304)
        assertEquals(N3Protocol.REPORT_OUT, header.size)
        assertEquals("43 52 54 00 00 42 41 54 01 02 03 04 06", header.hex(0, 13))
    }

    @Test
    fun `image chunks are padded and cover the whole jpeg`() {
        val jpeg = ByteArray(2050) { (it % 251).toByte() }
        assertEquals(3, N3Protocol.chunkCount(jpeg))
        val joined = ByteArray(3 * N3Protocol.REPORT_OUT)
        for (index in 0 until 3) {
            val chunk = N3Protocol.imageChunk(jpeg, index * N3Protocol.REPORT_OUT)
            assertEquals(N3Protocol.REPORT_OUT, chunk.size)
            chunk.copyInto(joined, index * N3Protocol.REPORT_OUT)
        }
        assertArrayEquals(jpeg, joined.copyOfRange(0, jpeg.size))
        assertTrue(joined.copyOfRange(jpeg.size, joined.size).all { it == 0.toByte() })
    }

    @Test
    fun `physical key and knob events decode to stable control ids`() {
        fun ack(code: Int, state: Int) = ByteArray(512).also {
            "ACK".toByteArray().copyInto(it, 0)
            "OK".toByteArray().copyInto(it, 5)
            it[9] = code.toByte()
            it[10] = state.toByte()
        }
        val lcd = N3Protocol.decodeInput(ack(1, 1)) as N3Event.KeyPressed
        assertEquals(1, lcd.key)
        assertEquals(7, (N3Protocol.decodeInput(ack(0x25, 1)) as N3Event.KeyPressed).key)
        assertEquals(9, (N3Protocol.decodeInput(ack(0x31, 0)) as N3Event.KeyReleased).key)
        assertEquals(1, (N3Protocol.decodeInput(ack(0x33, 1)) as N3Event.KnobPressed).knob)
        val clockwise = N3Protocol.decodeInput(ack(0x61, 1)) as N3Event.KnobRotated
        assertEquals(2, clockwise.knob)
        assertTrue(clockwise.clockwise)
        assertFalse((N3Protocol.decodeInput(ack(0x50, 2)) as N3Event.KnobRotated).clockwise)
    }

    @Test
    fun `malformed or unknown input reports yield null or unknown`() {
        val garbage = ByteArray(512) { 0x55 }
        assertNull(N3Protocol.decodeInput(garbage))
        assertNull(N3Protocol.decodeInput(ByteArray(4)))
        val unknown = N3Protocol.decodeInput(ByteArray(512).also {
            "ACK".toByteArray().copyInto(it, 0)
            "OK".toByteArray().copyInto(it, 5)
            it[9] = 0x77
            it[10] = 1
        })
        assertTrue(unknown is N3Event.Unknown)
        assertEquals(0x77, (unknown as N3Event.Unknown).code)
    }
}
