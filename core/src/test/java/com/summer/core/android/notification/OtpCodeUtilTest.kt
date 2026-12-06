package com.summer.core.android.notification

import com.summer.core.data.local.entities.SmsEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class OtpCodeUtilTest {
    @Test
    fun `extracts code from standard OTP message`() {
        assertEquals("482913", extract("Your OTP is 482913. Do not share it.", 20))
    }

    @Test
    fun `extracts code from verification code message`() {
        assertEquals("7314", extract("Your verification code: 7314", 21))
    }

    @Test
    fun `extracts code from one time password message`() {
        assertEquals("905182", extract("Your one-time password is 905182", 41))
    }

    @Test
    fun `extracts code when OTP label follows the code`() {
        assertEquals("144293", extract("Hello, 144293 is the OTP for Zomato App login using your phone number. Do not share it to anyone. AlOe4TVDpqm -ZOMATO", 20))
    }

    @Test
    fun `does not extract trailing digits from masked Aadhaar reference`() {
        assertEquals(
            "676623",
            extract("676623 is OTP for Aadhaar (XX9126) (valid for 10 mins) at NIC. Lock biometrics using Aadhaar app/SMS Service/myaadhaar.uidai.gov.in -UIDAI", 20),
        )
    }

    @Test
    fun `does not extract when classification is not OTP`() {
        assertNull(extract("Your OTP is 482913", 22))
    }

    @Test
    fun `does not extract an unlabeled number`() {
        assertNull(extract("Use 482913 to sign in", 20))
    }

    private fun extract(body: String, classificationId: Int): String? =
        OtpCodeUtil.extractFrom(
            SmsEntity(
                androidSmsId = 1,
                senderAddressId = 1,
                rawAddress = "BANK",
                body = body,
                date = 0,
                dateSent = null,
                type = 1,
                threadId = null,
                read = 0,
                status = null,
                serviceCenter = null,
                subscriptionId = null,
                smsClassificationTypeId = classificationId,
                importanceScore = 5,
                confidenceScore = 1f,
                createdAtApp = 0,
                updatedAtApp = 0,
            ),
        )
}
