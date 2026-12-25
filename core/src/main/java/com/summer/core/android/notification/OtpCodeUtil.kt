package com.summer.core.android.notification

import com.summer.core.data.local.entities.SmsEntity

object OtpCodeUtil {
    private val otpClassificationIds = setOf(20, 21, 41)
    private val otpContextRegex = Regex(
        "(?:otp|one[ -]time password|verification code|security code|authentication code)\\D{0,30}(?<![A-Za-z0-9])(\\d{4,8})(?![A-Za-z0-9])",
        RegexOption.IGNORE_CASE,
    )
    private val otpAfterCodeRegex = Regex(
        "(?<![A-Za-z0-9])(\\d{4,8})(?![A-Za-z0-9])\\D{0,30}(?:is\\s+the\\s+)?(?:otp|one[ -]time password|verification code|security code|authentication code)",
        RegexOption.IGNORE_CASE,
    )

    fun extractFrom(sms: SmsEntity): String? {
        if (sms.smsClassificationTypeId !in otpClassificationIds) return null
        return otpContextRegex.find(sms.body)?.groupValues?.get(1)
            ?: otpAfterCodeRegex.find(sms.body)?.groupValues?.get(1)
    }
}
