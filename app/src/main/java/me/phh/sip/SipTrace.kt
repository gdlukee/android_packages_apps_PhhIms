//SPDX-License-Identifier: GPL-2.0
package me.phh.sip

import android.telephony.Rlog
import android.util.Log

/**
 * Logs whole SIP messages, with phone numbers and SMS contents. Off by default:
 * setprop log.tag.PhhSipTrace VERBOSE
 */
internal object SipTrace {
    private const val TAG = "PhhSipTrace"

    fun log(direction: String, message: ByteArray) {
        if (!Log.isLoggable(TAG, Log.VERBOSE)) return
        val lines = message.toString(Charsets.US_ASCII).lines()
        // Has the registration credentials.
        if (lines.any { it.startsWith("CSeq:", ignoreCase = true) && it.endsWith("REGISTER") }) return
        lines.forEach { Rlog.v(TAG, "$direction $it") }
    }
}
