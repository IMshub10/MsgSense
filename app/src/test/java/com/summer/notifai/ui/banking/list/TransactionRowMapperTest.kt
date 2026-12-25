package com.summer.notifai.ui.banking.list

import android.app.Application
import android.text.format.DateFormat
import com.summer.notifai.R
import com.summer.notifai.ui.screenshot.ScreenshotFixtures
import java.util.Date
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [35])
class TransactionRowMapperTest {
    private val context = RuntimeEnvironment.getApplication()
    private val mapper = TransactionRowMapper(context)

    @Test
    fun formatsExpenseAndPreservesClickTarget() {
        val item = ScreenshotFixtures.expense
        val row = mapper.map(item)
        assertSame(item, row.transaction)
        assertEquals(item.signedAmount, row.amount)
        assertTrue(row.needsReview)
        assertEquals(R.drawable.ic_category_coffee, row.icon)
        assertTrue(row.metadata.endsWith(" • Example Bank • ••••1234"))
    }

    @Test
    fun omitsMissingFieldsAndResetsReviewStateBetweenRows() {
        val item = ScreenshotFixtures.missing
        val date = Date(item.timestamp)
        val row = mapper.map(item)
        assertEquals(
            DateFormat.getMediumDateFormat(context).format(date) + " • " + DateFormat.getTimeFormat(context).format(date),
            row.metadata,
        )
        assertEquals(R.drawable.ic_category_other, row.icon)
        assertFalse(mapper.map(ScreenshotFixtures.income).needsReview)
    }
}
