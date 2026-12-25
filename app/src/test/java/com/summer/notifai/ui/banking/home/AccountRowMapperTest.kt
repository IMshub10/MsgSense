package com.summer.notifai.ui.banking.home

import android.text.format.DateUtils
import android.view.View
import android.widget.FrameLayout
import com.summer.core.data.model.BankAccount
import com.summer.notifai.R
import com.summer.notifai.ui.screenshot.ScreenshotFixtures
import com.summer.notifai.ui.screenshot.ScreenshotTestHost
import java.util.Calendar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class AccountRowMapperTest {
    private val start = Calendar.getInstance().apply {
        clear()
        set(2026, Calendar.JUNE, 1)
    }.timeInMillis
    private val now = start + 5 * DateUtils.DAY_IN_MILLIS
    private val account = BankAccount(
        id = 1,
        canonicalBank = "hdfc",
        instrumentType = "ACCOUNT",
        name = "Savings",
        maskedIdentifier = "••••1234",
        logoKey = "hdfc",
        isHidden = false,
        lastReportedBalance = "1.25E3",
        balanceCurrency = "INR",
        balanceObservedAt = now - DateUtils.DAY_IN_MILLIS,
        transactions = emptyList(),
    )

    @Test
    fun totalsRespectMonthCurrencyDirectionAndDecimalPrecision() {
        val activity = ScreenshotTestHost.activity()
        val expense = ScreenshotFixtures.expense.copy(timestamp = start, amount = "0.10")
        val rows = listOf(
            expense,
            expense.copy(amount = "0.20", currency = ""),
            expense.copy(amount = "3.45", direction = "CREDIT"),
            expense.copy(timestamp = start - 1),
            expense.copy(currency = "USD"),
            expense.copy(direction = "REVERSAL"),
            expense.copy(amount = "invalid"),
            expense.copy(amount = null),
        )
        val row = AccountRowMapper(activity, now).map(account.copy(transactions = rows))
        assertEquals(activity.getString(R.string.account_monthly_totals, "0.30", "3.45"), row.monthlyTotals)
        assertEquals("Account • ••••1234", row.identifier)
        assertEquals("₹1250", row.reportedBalance)
        assertEquals(activity.getString(R.string.balance_reported_recently), row.balanceAge)
        assertEquals(R.drawable.bank_hdfc, row.logo)
    }

    @Test
    fun recycledRowClearsMissingFieldsAndOpensTheNewAccount() {
        val activity = ScreenshotTestHost.activity()
        val mapper = AccountRowMapper(activity, now)
        val old = mapper.map(account.copy(balanceObservedAt = start))
        assertEquals(activity.getString(R.string.balance_may_be_outdated), old.balanceAge)
        val missing = mapper.map(account.copy(
            id = 2, instrumentType = "", maskedIdentifier = null, logoKey = null,
            balanceObservedAt = null, lastReportedBalance = null,
        ))
        assertNull(missing.identifier)
        assertNull(missing.balanceAge)
        assertEquals(activity.getString(R.string.balance_not_reported), missing.reportedBalance)
        assertEquals(R.drawable.ic_wallet_24x24, missing.logo)
        val clicks = mutableListOf<Long>()
        val adapter = AccountAdapter { clicks.add(it) }
        val holder = adapter.onCreateViewHolder(FrameLayout(activity), 0)
        holder.bind(old)
        holder.itemView.performClick()
        holder.bind(missing)
        holder.itemView.performClick()
        assertEquals(listOf(1L, 2L), clicks)
        assertEquals(View.GONE, holder.itemView.findViewById<View>(R.id.identifier).visibility)
        assertEquals(View.GONE, holder.itemView.findViewById<View>(R.id.balance_age).visibility)
    }
}
