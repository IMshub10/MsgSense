package com.summer.notifai.ui.banking.list

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.paging.PagingDataAdapter
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.summer.core.data.model.BankingTransaction
import com.summer.notifai.databinding.ItemTransactionBinding

class TransactionAdapter(
    private val onClick: (BankingTransaction) -> Unit,
    private val onLongClick: ((BankingTransaction) -> Unit)? = null,
) : ListAdapter<TransactionRow, TransactionViewHolder>(TransactionDiff) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TransactionViewHolder =
        TransactionViewHolder(parent, onClick, onLongClick)

    override fun onBindViewHolder(holder: TransactionViewHolder, position: Int) = holder.bind(getItem(position))
}

class PagedTransactionAdapter(
    private val onClick: (BankingTransaction) -> Unit,
    private val onLongClick: ((BankingTransaction) -> Unit)? = null,
) : PagingDataAdapter<TransactionRow, TransactionViewHolder>(TransactionDiff) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TransactionViewHolder =
        TransactionViewHolder(parent, onClick, onLongClick)

    override fun onBindViewHolder(holder: TransactionViewHolder, position: Int) {
        getItem(position)?.let(holder::bind)
    }
}

class TransactionViewHolder(
    parent: ViewGroup,
    private val onClick: (BankingTransaction) -> Unit,
    private val onLongClick: ((BankingTransaction) -> Unit)?,
    private val binding: ItemTransactionBinding =
        ItemTransactionBinding.inflate(LayoutInflater.from(parent.context), parent, false),
) : RecyclerView.ViewHolder(binding.root) {
    fun bind(row: TransactionRow) = with(binding) {
        merchant.text = row.transaction.merchant
        amount.text = row.amount
        meta.text = row.metadata
        review.visibility = if (row.needsReview) View.VISIBLE else View.GONE
        icon.setImageResource(row.icon)
        root.setOnClickListener { onClick(row.transaction) }
        root.setOnLongClickListener {
            onLongClick?.invoke(row.transaction)
            onLongClick != null
        }
    }
}

private object TransactionDiff : DiffUtil.ItemCallback<TransactionRow>() {
    override fun areItemsTheSame(oldItem: TransactionRow, newItem: TransactionRow) =
        oldItem.transaction.extractionId == newItem.transaction.extractionId

    override fun areContentsTheSame(oldItem: TransactionRow, newItem: TransactionRow) =
        oldItem == newItem
}
