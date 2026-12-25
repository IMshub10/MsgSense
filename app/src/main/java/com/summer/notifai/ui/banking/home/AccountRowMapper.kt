package com.summer.notifai.ui.banking.home

import android.content.Context
import android.text.format.DateUtils
import androidx.annotation.DrawableRes
import com.summer.core.data.model.BankAccount
import com.summer.notifai.R
import java.math.BigDecimal
import java.util.Calendar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class AccountRow(
    val id: Long,
    val name: String,
    val identifier: String?,
    val reportedBalance: String,
    val balanceAge: String?,
    val monthlyTotals: String,
    @DrawableRes val logo: Int,
    val isHidden: Boolean,
)

class AccountRowMapper(
    private val context: Context,
    private val now: Long = System.currentTimeMillis(),
) {
    private val monthStart = Calendar.getInstance().apply {
        timeInMillis = now
        set(Calendar.DAY_OF_MONTH, 1)
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    fun map(account: BankAccount): AccountRow {
        val identifier = listOfNotNull(
            account.instrumentType.lowercase().replaceFirstChar(Char::uppercase),
            account.maskedIdentifier,
        ).joinToString(" • ")
        val logo = context.resources.getIdentifier("bank_${account.logoKey}", "drawable", context.packageName)
        return AccountRow(
            id = account.id,
            name = account.name,
            identifier = identifier.takeIf { it.isNotBlank() },
            reportedBalance = account.lastReportedBalance?.let {
                symbol(account.balanceCurrency) + (it.toBigDecimalOrNull()?.toPlainString() ?: it)
            } ?: context.getString(R.string.balance_not_reported),
            balanceAge = account.balanceObservedAt?.let {
                context.getString(
                    if (now - it > DateUtils.DAY_IN_MILLIS) R.string.balance_may_be_outdated
                    else R.string.balance_reported_recently
                )
            },
            monthlyTotals = monthlyTotals(account),
            logo = if (logo == 0) R.drawable.ic_wallet_24x24 else logo,
            isHidden = account.isHidden,
        )
    }

    private fun monthlyTotals(account: BankAccount): String {
        var debit = BigDecimal.ZERO
        var credit = BigDecimal.ZERO
        for (transaction in account.transactions) {
            if (transaction.timestamp < monthStart) continue
            if (transaction.currency.isNotEmpty() && transaction.currency != "INR") continue
            val amount = transaction.amount?.toBigDecimalOrNull() ?: continue
            when (transaction.direction) {
                "DEBIT" -> debit += amount
                "CREDIT" -> credit += amount
            }
        }
        return context.getString(R.string.account_monthly_totals, debit, credit)
    }

    private fun symbol(currency: String?) = when (currency) {
        "INR" -> "₹"
        "USD" -> "$"
        "EUR" -> "€"
        "GBP" -> "£"
        else -> currency?.plus(" ").orEmpty()
    }
}

suspend fun List<BankAccount>.toAccountRows(context: Context): List<AccountRow> =
    withContext(Dispatchers.Default) {
        map(AccountRowMapper(context)::map)
    }
