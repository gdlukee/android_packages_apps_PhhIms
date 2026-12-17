//SPDX-License-Identifier: GPL-2.0
package me.phh.sip

import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.SystemProperties

object SipAudioRecordFactory {
    // MediaRecorder.AudioSource to try other microphone paths of the HAL
    private const val SOURCE_PROPERTY = "persist.phh.ims.mic_source"

    fun createVoiceCommunicationRecord(
        bufferSize: Int,
        audioCodec: NegotiatedAudioCodec = SipAudioCodecs.AMR_NB,
    ): AudioRecord =
        AudioRecord(
            SystemProperties.getInt(SOURCE_PROPERTY, MediaRecorder.AudioSource.VOICE_COMMUNICATION),
            audioCodec.sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
            bufferSize,
        )

    fun minBufferSize(
        audioCodec: NegotiatedAudioCodec = SipAudioCodecs.AMR_NB,
    ): Int =
        AudioRecord.getMinBufferSize(
            audioCodec.sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
        )
}
