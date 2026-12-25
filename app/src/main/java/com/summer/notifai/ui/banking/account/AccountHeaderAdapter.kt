package com.summer.notifai.ui.banking.account

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.summer.core.data.model.BankAccount
import com.summer.core.data.model.CurrencyTotals
import com.summer.notifai.databinding.ItemAccountHeaderBinding

internal class AccountHeaderAdapter(
    private val bind: (ItemAccountHeaderBinding, BankAccount, List<CurrencyTotals>) -> Unit,
) : RecyclerView.Adapter<AccountHeaderAdapter.Holder>() {
    class Holder(val binding: ItemAccountHeaderBinding) : RecyclerView.ViewHolder(binding.root)

    private var account: BankAccount? = null
    private var totals = emptyList<CurrencyTotals>()

    fun update(value: BankAccount, amounts: List<CurrencyTotals>) {
        val first = account == null
        account = value
        totals = amounts
        if (first) notifyItemInserted(0) else notifyItemChanged(0, Unit)
    }

    override fun getItemCount() = if (account == null) 0 else 1

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        Holder(ItemAccountHeaderBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: Holder, position: Int) {
        bind(holder.binding, checkNotNull(account), totals)
    }
}
