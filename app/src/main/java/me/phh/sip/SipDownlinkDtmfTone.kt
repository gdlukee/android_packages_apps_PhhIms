//SPDX-License-Identifier: GPL-2.0
package me.phh.sip

import android.os.SystemClock
import kotlin.math.PI
import kotlin.math.sin

/**
 * Plays the keypad tones of the remote side. They are received as RFC 4733
 * telephone-event packets, not as part of the AMR audio.
 */
class SipDownlinkDtmfTone(private val sampleRate: Int) {
    companion object {
        private const val RTP_FIXED_HEADER_BYTES = 12
        private const val RTP_CSRC_BYTES = 4
        private const val RTP_CSRC_COUNT_MASK = 0x0f
        private const val RTP_EXTENSION_FLAG = 0x10
        private const val RTP_EXTENSION_HEADER_BYTES = 4
        private const val TELEPHONE_EVENT_BYTES = 4
        private const val TELEPHONE_EVENT_END_FLAG = 0x80

        // Stops the tone when the packets with the end flag are lost.
        private const val PACKET_TIMEOUT_MS = 200L

        // A shorter tone is hard to hear.
        private const val MIN_TONE_MS = 80

        // Of each of the two frequencies, about -18 dBFS.
        private const val AMPLITUDE = 4096.0

        private val LOW_HZ = intArrayOf(697, 770, 852, 941)
        private val HIGH_HZ = intArrayOf(1209, 1336, 1477, 1633)

        // Row and column of the events 0-9, *, #, A-D on the keypad.
        private val EVENT_KEYS = arrayOf(
            3 to 1, 0 to 0, 0 to 1, 0 to 2, 1 to 0, 1 to 1, 1 to 2, 2 to 0,
            2 to 1, 2 to 2, 3 to 0, 3 to 2, 0 to 3, 1 to 3, 2 to 3, 3 to 3,
        )
    }

    private var event = -1
    private var rtpTimestamp: Long? = null
    private var ended = true
    private var lastPacketMs = 0L
    private var playedSamples = 0

    @Synchronized
    fun onPacket(packet: ByteArray, length: Int) {
        val offset = payloadOffset(packet, length)
        if (offset == null || length < offset + TELEPHONE_EVENT_BYTES) return

        val newEvent = unsigned(packet, offset)
        if (newEvent !in EVENT_KEYS.indices) return

        // All packets of one key press have the same timestamp.
        val timestamp = (4..7).fold(0L) { value, i -> (value shl 8) or unsigned(packet, i).toLong() }
        if (timestamp != rtpTimestamp) {
            rtpTimestamp = timestamp
            event = newEvent
            ended = false
            playedSamples = 0
        }
        if (unsigned(packet, offset + 1) and TELEPHONE_EVENT_END_FLAG != 0) ended = true
        lastPacketMs = SystemClock.elapsedRealtime()
    }

    /** Returns the next mono PCM16 frame of the tone, or null if none is active. */
    @Synchronized
    fun nextFrame(frameBytes: Int): ByteArray? {
        if (event < 0) return null

        val stopped = ended || SystemClock.elapsedRealtime() - lastPacketMs > PACKET_TIMEOUT_MS
        if (stopped && playedSamples >= sampleRate * MIN_TONE_MS / 1000) {
            event = -1
            return null
        }

        val (row, column) = EVENT_KEYS[event]
        val lowStep = 2 * PI * LOW_HZ[row] / sampleRate
        val highStep = 2 * PI * HIGH_HZ[column] / sampleRate
        val frame = ByteArray(frameBytes)
        for (i in 0 until frameBytes / 2) {
            val sample = (AMPLITUDE * (sin(lowStep * playedSamples) + sin(highStep * playedSamples))).toInt()
            frame[2 * i] = sample.toByte()
            frame[2 * i + 1] = (sample shr 8).toByte()
            playedSamples++
        }
        return frame
    }

    private fun payloadOffset(packet: ByteArray, length: Int): Int? {
        if (length < RTP_FIXED_HEADER_BYTES) return null
        val flags = unsigned(packet, 0)
        val offset = RTP_FIXED_HEADER_BYTES + (flags and RTP_CSRC_COUNT_MASK) * RTP_CSRC_BYTES
        if (flags and RTP_EXTENSION_FLAG == 0) return offset
        if (length < offset + RTP_EXTENSION_HEADER_BYTES) return null
        val extensionWords = (unsigned(packet, offset + 2) shl 8) or unsigned(packet, offset + 3)
        return offset + RTP_EXTENSION_HEADER_BYTES + extensionWords * 4
    }

    private fun unsigned(packet: ByteArray, index: Int) = packet[index].toInt() and 0xff
}
