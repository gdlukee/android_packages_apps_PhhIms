//SPDX-License-Identifier: GPL-2.0
package me.phh.sip

import android.media.AudioRecord
import android.media.MediaCodec
import android.telephony.Rlog

data class SipUplinkAudioCapture(
    val audioRecord: AudioRecord,
    val bufferSize: Int,
)

object SipUplinkAudioCaptureStarter {
    fun start(
        logTag: String,
        audioCodec: NegotiatedAudioCodec,
        encoder: MediaCodec,
    ): SipUplinkAudioCapture? {
        // DANGER: Don't open the mic before the user acknowledged opening the call!

        val minBufferSize = SipAudioRecordFactory.minBufferSize(audioCodec)
        if (minBufferSize <= 0) {
            Rlog.e(logTag, "AudioRecord.getMinBufferSize failed: $minBufferSize")
            try {
                encoder.stop()
            } catch (_: Throwable) {
            }
            try {
                encoder.release()
            } catch (_: Throwable) {
            }
            return null
        }

        val audioRecord = try {
            SipAudioRecordFactory.createVoiceCommunicationRecord(
                bufferSize = minBufferSize,
                audioCodec = audioCodec,
            )
        } catch (t: Throwable) {
            Rlog.e(logTag, "AudioRecord creation failed with bufferSize=$minBufferSize", t)
            try {
                encoder.stop()
            } catch (_: Throwable) {
            }
            try {
                encoder.release()
            } catch (_: Throwable) {
            }
            return null
        }
        Rlog.d(logTag, "AudioRecord created with minBufferSize=$minBufferSize, state=${audioRecord.state}")

        val started = SipAudioRecordStarter.startForImsUplink(
            logTag = logTag,
            audioRecord = audioRecord,
            encoder = encoder,
        )
        if (!started) return null

        return SipUplinkAudioCapture(
            audioRecord = audioRecord,
            bufferSize = minBufferSize,
        )
    }
}
