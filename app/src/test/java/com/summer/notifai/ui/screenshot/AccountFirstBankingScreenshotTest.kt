package com.summer.notifai.ui.screenshot

import android.view.View
import androidx.paging.PagingData
import androidx.recyclerview.widget.ConcatAdapter
import androidx.recyclerview.widget.LinearLayoutManager
import com.github.takahirom.roborazzi.captureRoboImage
import com.summer.core.data.model.BankAccount
import com.summer.core.data.model.CategoryTotal
import com.summer.core.data.model.MonthlyCashFlow
import com.summer.notifai.R
import com.summer.notifai.databinding.FragAccountDetailBinding
import com.summer.notifai.databinding.FragBankingHomeBinding
import com.summer.notifai.ui.banking.account.AccountHeaderAdapter
import com.summer.notifai.ui.banking.home.AccountAdapter
import com.summer.notifai.ui.banking.home.AccountRowMapper
import com.summer.notifai.ui.banking.list.PagedTransactionAdapter
import com.summer.notifai.ui.banking.list.TransactionAdapter
import com.summer.notifai.ui.banking.list.TransactionRowMapper
import java.math.BigDecimal
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w360dp-h780dp-xxhdpi")
class AccountFirstBankingScreenshotTest {
    private val account = BankAccount(
        id = 1,
        canonicalBank = "hdfc",
        instrumentType = "ACCOUNT",
        name = "Daily spending",
        maskedIdentifier = "••••1234",
        logoKey = "hdfc",
        isHidden = false,
        lastReportedBalance = "24500.25",
        balanceCurrency = "INR",
        balanceObservedAt = 1_781_002_800_000L,
        transactions = listOf(ScreenshotFixtures.expense, ScreenshotFixtures.income),
    )

    @Test
    fun dashboardAccounts() {
        val activity = ScreenshotTestHost.activity()
        val binding = FragBankingHomeBinding.bind(ScreenshotTestHost.inflate(activity, R.layout.frag_banking_home))
        val adapter = TransactionAdapter(onClick = {})
        binding.recentList.layoutManager = LinearLayoutManager(activity)
        binding.recentList.adapter = adapter
        adapter.submitList(account.transactions.map(TransactionRowMapper(activity)::map))
        binding.cashFlow.submit(
            listOf(MonthlyCashFlow(1, "INR", BigDecimal("1000"), BigDecimal("2500")))
        )
        binding.root.captureRoboImage()
    }

    @Test
    fun accountsTab() {
        val activity = ScreenshotTestHost.activity()
        val binding = FragBankingHomeBinding.bind(ScreenshotTestHost.inflate(activity, R.layout.frag_banking_home))
        binding.dashboard.visibility = View.GONE
        binding.accounts.visibility = View.VISIBLE
        binding.title.setText(R.string.accounts)
        val adapter = AccountAdapter {}
        binding.accountsList.layoutManager = LinearLayoutManager(activity)
        binding.accountsList.adapter = adapter
        val unassigned = account.copy(
            id = 2,
            name = "Unassigned HDFC Bank",
            instrumentType = "UNASSIGNED",
            maskedIdentifier = null,
            lastReportedBalance = null,
        )
        adapter.submitList(listOf(account, unassigned).map(AccountRowMapper(activity)::map))
        binding.empty.visibility = View.GONE
        binding.root.captureRoboImage()
    }

    @Test
    fun insightsTab() {
        val activity = ScreenshotTestHost.activity()
        val binding = FragBankingHomeBinding.bind(ScreenshotTestHost.inflate(activity, R.layout.frag_banking_home))
        binding.dashboard.visibility = View.GONE
        binding.insights.visibility = View.VISIBLE
        binding.title.setText(R.string.insights)
        binding.categoryDonut.submit(
            listOf(
                CategoryTotal("Food", "INR", BigDecimal("600")),
                CategoryTotal("Shopping", "INR", BigDecimal("400")),
            )
        )
        binding.root.captureRoboImage()
    }

    @Test
    fun accountDetail() {
        val activity = ScreenshotTestHost.activity()
        val binding = FragAccountDetailBinding.bind(ScreenshotTestHost.inflate(activity, R.layout.frag_account_detail))
        val header = AccountHeaderAdapter { row, value, _ ->
            row.name.text = value.name
            row.identity.text = "Account • ${value.maskedIdentifier}"
            row.balance.text = "INR ${value.lastReportedBalance}"
            row.balanceAge.text = activity.getString(R.string.balance_may_be_outdated)
        }
        header.update(account, emptyList())
        val adapter = TransactionAdapter(onClick = {})
        binding.transactions.layoutManager = LinearLayoutManager(activity)
        binding.transactions.adapter = ConcatAdapter(header, adapter)
        adapter.submitList(account.transactions.map(TransactionRowMapper(activity)::map))
        binding.root.captureRoboImage()
    }

    @Test
    @OptIn(ExperimentalCoroutinesApi::class)
    fun largeAccountHistoryOnlyLaysOutVisibleRows() = runTest {
        val activity = ScreenshotTestHost.activity()
        val binding = FragAccountDetailBinding.bind(ScreenshotTestHost.inflate(activity, R.layout.frag_account_detail))
        val adapter = PagedTransactionAdapter(onClick = {})
        binding.transactions.layoutManager = LinearLayoutManager(activity)
        binding.transactions.adapter = adapter
        val rows = List(1_000) { ScreenshotFixtures.expense.copy(extractionId = it.toLong()) }
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        try {
            adapter.submitData(PagingData.from(rows.map(TransactionRowMapper(activity)::map)))
        } finally {
            Dispatchers.resetMain()
        }
        val width = activity.resources.displayMetrics.widthPixels
        val height = activity.resources.displayMetrics.heightPixels
        binding.root.measure(
            View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY),
        )
        binding.root.layout(0, 0, width, height)
        assertTrue(binding.transactions.childCount in 1..30)
        assertTrue(binding.transactions.canScrollVertically(1))
    }
}
