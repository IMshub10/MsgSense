package com.summer.notifai.ui.banking.home

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.summer.notifai.databinding.ItemBankAccountBinding

class AccountAdapter(private val onClick: (Long) -> Unit) :
    ListAdapter<AccountRow, AccountAdapter.ViewHolder>(Diff) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        ViewHolder(ItemBankAccountBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: ViewHolder, position: Int) = holder.bind(getItem(position))

    inner class ViewHolder(private val binding: ItemBankAccountBinding) :
        RecyclerView.ViewHolder(binding.root) {
        fun bind(row: AccountRow) = with(binding) {
            name.text = row.name
            identifier.text = row.identifier
            identifier.isVisible = row.identifier != null
            reportedBalance.text = row.reportedBalance
            balanceAge.text = row.balanceAge
            balanceAge.isVisible = row.balanceAge != null
            monthlyTotals.text = row.monthlyTotals
            logo.setImageResource(row.logo)
            root.setOnClickListener { onClick(row.id) }
        }
    }

    private object Diff : DiffUtil.ItemCallback<AccountRow>() {
        override fun areItemsTheSame(oldItem: AccountRow, newItem: AccountRow) = oldItem.id == newItem.id
        override fun areContentsTheSame(oldItem: AccountRow, newItem: AccountRow) = oldItem == newItem
    }
}
