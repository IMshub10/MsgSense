package com.summer.notifai.ui.banking.list

import android.content.Context
import android.text.format.DateFormat
import androidx.annotation.DrawableRes
import com.summer.core.data.model.BankingTransaction
import com.summer.notifai.R
import java.util.Date
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class TransactionRow(
    val transaction: BankingTransaction,
    val amount: String,
    val metadata: String,
    val needsReview: Boolean,
    @DrawableRes val icon: Int,
)

// Each sequential list or paging generation owns its non-thread-safe formatters.
class TransactionRowMapper(context: Context) {
    private val dateFormat = DateFormat.getMediumDateFormat(context)
    private val timeFormat = DateFormat.getTimeFormat(context)

    fun map(item: BankingTransaction): TransactionRow {
        val date = Date(item.timestamp)
        return TransactionRow(
            transaction = item,
            amount = item.signedAmount,
            metadata = listOfNotNull(
                dateFormat.format(date), timeFormat.format(date), item.bank, item.maskedAccount,
            ).joinToString(" • "),
            needsReview = item.reviewState == "NEEDS_REVIEW",
            icon = when (item.category) {
                "Food" -> R.drawable.ic_category_food
                "Retail" -> R.drawable.ic_category_retail
                "Coffee" -> R.drawable.ic_category_coffee
                "Shopping" -> R.drawable.ic_category_shopping
                "Transport" -> R.drawable.ic_category_transport
                "Bills" -> R.drawable.ic_category_bills
                else -> R.drawable.ic_category_other
            },
        )
    }
}

suspend fun List<BankingTransaction>.toTransactionRows(context: Context): List<TransactionRow> =
    withContext(Dispatchers.Default) {
        map(TransactionRowMapper(context)::map)
    }
