package com.summer.notifai.android.receiver

import android.content.BroadcastReceiver
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast

class CopyOtpReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val otp = intent.getStringExtra(EXTRA_OTP) ?: return
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
        clipboard.setPrimaryClip(ClipData.newPlainText("One-time code", otp))
        Toast.makeText(context, "Code copied", Toast.LENGTH_SHORT).show()
    }

    companion object {
        const val EXTRA_OTP = "com.summer.notifai.extra.OTP"
    }
}
