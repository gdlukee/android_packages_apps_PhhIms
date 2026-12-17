//SPDX-License-Identifier: GPL-2.0
package me.phh.sip

import android.telephony.Rlog
import kotlin.math.abs
import kotlin.math.sqrt

/** Logs the RMS and the peak of a mono PCM16 stream every few seconds. */
internal class SipPcmLevelLogger(
    private val logTag: String,
    private val label: String,
    sampleRate: Int,
) {
    companion object {
        private const val INTERVAL_SECONDS = 2
    }

    private val intervalSamples = sampleRate * INTERVAL_SECONDS
    private var samples = 0
    private var squares = 0.0
    private var peak = 0

    fun add(pcm: ByteArray, sizeBytes: Int) {
        for (i in 0 until sizeBytes - 1 step 2) {
            val sample = (pcm[i].toInt() and 0xff) or (pcm[i + 1].toInt() shl 8)
            squares += sample.toDouble() * sample
            peak = maxOf(peak, abs(sample))
        }
        samples += sizeBytes / 2
        if (samples < intervalSamples) return

        Rlog.d(logTag, "$label level rms=${sqrt(squares / samples).toInt()} peak=$peak")
        samples = 0
        squares = 0.0
        peak = 0
    }
}
