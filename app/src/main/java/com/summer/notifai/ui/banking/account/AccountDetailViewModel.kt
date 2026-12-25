package com.summer.notifai.ui.banking.account

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.cachedIn
import com.summer.core.data.model.BankAccount
import com.summer.ner.banking.BankingRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class AccountDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: BankingRepository,
) : ViewModel() {
    val accountId: Long = checkNotNull(savedStateHandle["accountId"])
    val account = repository.observeAccount(accountId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    val transactions = repository.accountTransactions(accountId).cachedIn(viewModelScope)
    val totals = repository.observeAccountTotals(accountId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val allAccounts = repository.observeAccountChoices()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    fun rename(name: String) = viewModelScope.launch { repository.renameAccount(accountId, name) }
    fun setHidden(hidden: Boolean) = viewModelScope.launch { repository.setAccountHidden(accountId, hidden) }
    fun assign(extractionId: Long, targetId: Long) =
        viewModelScope.launch { repository.assignTransaction(extractionId, targetId) }
    fun unassign(extractionId: Long) = viewModelScope.launch { repository.unassignTransaction(extractionId) }
    fun merge(target: BankAccount) = viewModelScope.launch { repository.mergeAccounts(accountId, target.id) }
}
