package com.summer.notifai.ui.banking.account

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.text.format.DateFormat
import android.text.format.DateUtils
import android.view.View
import android.widget.EditText
import androidx.core.os.bundleOf
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import androidx.paging.map
import androidx.recyclerview.widget.ConcatAdapter
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import com.summer.core.data.model.BankAccount
import com.summer.core.data.model.BankingTransaction
import com.summer.core.data.model.CurrencyTotals
import com.summer.core.ui.BaseFragment
import com.summer.core.util.BalanceRefreshMethod
import com.summer.core.util.BankRegistry
import com.summer.notifai.R
import com.summer.notifai.databinding.FragAccountDetailBinding
import com.summer.notifai.databinding.ItemAccountHeaderBinding
import com.summer.notifai.ui.banking.list.PagedTransactionAdapter
import com.summer.notifai.ui.banking.list.TransactionRowMapper
import dagger.hilt.android.AndroidEntryPoint
import java.util.Date
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.asExecutor
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

@AndroidEntryPoint
class AccountDetailFrag : BaseFragment<FragAccountDetailBinding>() {
    override val layoutResId = R.layout.frag_account_detail
    private val viewModel: AccountDetailViewModel by viewModels()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val header = AccountHeaderAdapter(::bind)
        val transactions = PagedTransactionAdapter(::openTransaction, ::showAssignment)
        mBinding.transactions.layoutManager = LinearLayoutManager(requireContext())
        mBinding.transactions.adapter = ConcatAdapter(header, transactions)
        mBinding.back.setOnClickListener { findNavController().popBackStack() }
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    combine(viewModel.account, viewModel.totals, ::Pair).collect { (account, totals) ->
                        if (account != null) header.update(account, totals)
                    }
                }
                launch {
                    viewModel.transactions.collectLatest { page ->
                        val mapper = TransactionRowMapper(requireContext())
                        transactions.submitData(page.map(Dispatchers.Default.asExecutor(), mapper::map))
                    }
                }
                launch {
                    transactions.loadStateFlow.collect { state ->
                        if (state.hasError) {
                            Snackbar.make(view, R.string.account_history_error, Snackbar.LENGTH_INDEFINITE)
                                .setAction(R.string.retry) { transactions.retry() }.show()
                        }
                    }
                }
            }
        }
    }

    override fun onDestroyView() {
        mBinding.transactions.adapter = null
        super.onDestroyView()
    }

    private fun bind(
        binding: ItemAccountHeaderBinding,
        account: BankAccount,
        amounts: List<CurrencyTotals>,
    ) = with(binding) {
        name.text = account.name
        identity.text = listOfNotNull(account.instrumentType, account.maskedIdentifier).joinToString(" • ")
        balance.text = account.lastReportedBalance?.let { "${account.balanceCurrency.orEmpty()} $it" }
            ?: getString(R.string.balance_not_reported)
        balanceAge.text = account.balanceObservedAt?.let {
            val prefix = if (System.currentTimeMillis() - it > DateUtils.DAY_IN_MILLIS) {
                getString(R.string.balance_may_be_outdated)
            } else getString(R.string.last_reported_balance)
            "$prefix • ${DateFormat.getMediumDateFormat(requireContext()).format(Date(it))}"
        }.orEmpty()
        totals.text = amounts.joinToString("\n") {
            getString(R.string.account_total_summary, it.currency, it.debit, it.credit)
        }
        hide.setText(if (account.isHidden) R.string.show_account else R.string.hide_account)
        hide.setOnClickListener { viewModel.setHidden(!account.isHidden) }
        val service = BankRegistry.actionableByKey(account.canonicalBank)
        refresh.visibility = if (account.instrumentType == "ACCOUNT" && service?.refreshMethod != BalanceRefreshMethod.NONE) View.VISIBLE else View.GONE
        refresh.setOnClickListener { service?.let(::confirmRefresh) }
    }

    private fun confirmRefresh(service: com.summer.core.util.BankService) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.refresh_reported_balance)
            .setMessage("${service.displayName}\n\n${service.eligibilityNote}\n\nYou will confirm the request in the system dialer or SMS app. The balance updates only after a new bank SMS arrives.")
            .setNegativeButton(android.R.string.cancel, null)
            .setPositiveButton(R.string.continue_label) { _, _ ->
                val intent = when (service.refreshMethod) {
                    BalanceRefreshMethod.DIAL -> Intent(Intent.ACTION_DIAL, Uri.parse("tel:${service.destination}"))
                    BalanceRefreshMethod.SMS_COMPOSER -> Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${service.destination}"))
                        .putExtra("sms_body", service.smsTemplate)
                    BalanceRefreshMethod.NONE -> null
                }
                intent?.let(::startActivity)
            }.show()
    }

    private fun showRename() {
        val input = EditText(requireContext()).apply { setText(viewModel.account.value?.name) }
        MaterialAlertDialogBuilder(requireContext()).setTitle(R.string.rename_account)
            .setView(input).setNegativeButton(android.R.string.cancel, null)
            .setPositiveButton(android.R.string.ok) { _, _ -> viewModel.rename(input.text.toString()) }.show()
    }

    private fun showMerge() {
        val current = viewModel.account.value ?: return
        val candidates = viewModel.allAccounts.value.filter {
            it.id != current.id && it.canonicalBank == current.canonicalBank && it.instrumentType == current.instrumentType
        }
        if (candidates.isEmpty()) return
        MaterialAlertDialogBuilder(requireContext()).setTitle(R.string.merge_account)
            .setItems(candidates.map { it.name }.toTypedArray()) { _, index ->
                viewModel.merge(candidates[index])
                findNavController().popBackStack()
            }.show()
    }

    private fun showAssignment(transaction: BankingTransaction) {
        val accounts = viewModel.allAccounts.value.filterNot { it.isHidden || it.instrumentType == "UNASSIGNED" }
        val labels = accounts.map { it.name }.toMutableList().apply { add(getString(R.string.unassign_transaction)) }
        MaterialAlertDialogBuilder(requireContext()).setTitle(R.string.assign_transaction)
            .setItems(labels.toTypedArray()) { _, index ->
                if (index == accounts.size) viewModel.unassign(transaction.extractionId)
                else viewModel.assign(transaction.extractionId, accounts[index].id)
            }.show()
    }

    private fun openTransaction(transaction: BankingTransaction) {
        if (findNavController().currentDestination?.id != R.id.accountDetailFrag) return
        findNavController().navigate(
            R.id.action_accountDetail_to_transactionDetail,
            bundleOf("extractionId" to transaction.extractionId),
        )
    }
}
