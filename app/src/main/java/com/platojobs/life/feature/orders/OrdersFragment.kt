package com.platojobs.life.feature.orders

import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.tabs.TabLayout
import com.platojobs.life.R
import com.platojobs.life.core.di.appContainer
import com.platojobs.life.core.model.Order
import com.platojobs.life.core.ui.BaseFragment
import com.platojobs.life.core.ui.toast
import com.platojobs.life.core.ui.viewModelFactory
import com.platojobs.life.databinding.FragmentOrdersBinding
import com.platojobs.life.feature.merchant.MerchantDetailActivity
import com.platojobs.life.feature.orderdetail.OrderDetailActivity
import com.platojobs.life.feature.payment.PaymentMethodDialog
import com.platojobs.life.feature.review.ReviewDialog
import kotlinx.coroutines.launch

class OrdersFragment : BaseFragment<FragmentOrdersBinding>() {

    private val container by lazy { requireContext().appContainer }

    private val viewModel: OrdersViewModel by viewModels {
        viewModelFactory {
            OrdersViewModel(
                container.orderRepository,
                container.messageRepository,
                container.notificationHelper,
                container.seedRepository,
                container.reviewRepository
            )
        }
    }

    private lateinit var ordersAdapter: OrdersAdapter
    private var bindingTabs = false

    override fun inflateBinding(inflater: LayoutInflater, container: ViewGroup?): FragmentOrdersBinding =
        FragmentOrdersBinding.inflate(inflater, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupTabs()
        ordersAdapter = OrdersAdapter(
            onClick = { order -> OrderDetailActivity.start(requireContext(), order.id) },
            onAction = ::handleAction
        )
        binding.rvOrders.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = ordersAdapter
        }
        binding.swipeRefresh.setOnRefreshListener { viewModel.refresh() }
        setupSearch()
        binding.emptyState.emptyHint.isVisible = true
        collectState()
    }

    private fun setupSearch() {
        binding.etSearch.doAfterTextChanged { text ->
            binding.btnClearSearch.isVisible = !text.isNullOrBlank()
            viewModel.setQuery(text?.toString().orEmpty())
        }
        binding.btnClearSearch.setOnClickListener { binding.etSearch.setText("") }
        binding.etSearch.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                hideKeyboard()
                true
            } else {
                false
            }
        }
    }

    private fun hideKeyboard() {
        val manager = requireContext()
            .getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
        manager.hideSoftInputFromWindow(binding.etSearch.windowToken, 0)
    }

    private fun setupTabs() {
        val titles = listOf(
            R.string.orders_tab_all,
            R.string.orders_tab_pending,
            R.string.orders_tab_ongoing,
            R.string.orders_tab_done,
            R.string.orders_tab_canceled
        )
        titles.forEach { binding.tabs.addTab(binding.tabs.newTab().setText(it)) }
        binding.tabs.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab) {
                if (!bindingTabs) {
                    viewModel.selectFilter(OrderFilter.entries[tab.position])
                }
            }

            override fun onTabUnselected(tab: TabLayout.Tab) = Unit
            override fun onTabReselected(tab: TabLayout.Tab) = Unit
        })
    }

    private fun collectState() {
        viewLifecycleOwner.lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.state.collect { state ->
                    ordersAdapter.submitList(
                        state.orders.map { order ->
                            OrderRow(order, order.id in state.reviewedOrderIds)
                        }
                    )
                    binding.swipeRefresh.isRefreshing = state.refreshing
                    binding.emptyState.root.isVisible = state.orders.isEmpty()
                    val searching = state.query.isNotBlank()
                    binding.emptyState.emptyTitle.setText(
                        if (searching) R.string.orders_no_match else R.string.orders_empty
                    )
                    binding.emptyState.emptyHint.text = getString(
                        if (searching) R.string.orders_no_match_hint else R.string.orders_empty_hint
                    )
                    bindingTabs = true
                    val target = OrderFilter.entries.indexOf(state.filter)
                    if (binding.tabs.selectedTabPosition != target) {
                        binding.tabs.getTabAt(target)?.select()
                    }
                    bindingTabs = false
                }
            }
        }
    }

    private fun handleAction(order: Order, action: OrdersAdapter.Action) {
        when (action) {
            OrdersAdapter.Action.PAY -> confirmPay(order)
            OrdersAdapter.Action.CANCEL -> confirmCancel(order)
            OrdersAdapter.Action.COMPLETE -> confirmComplete(order)
            OrdersAdapter.Action.AGAIN -> MerchantDetailActivity.startAgain(
                requireContext(),
                order.merchantId,
                order.id
            )
            OrdersAdapter.Action.REVIEW -> showReviewDialog(order)
            OrdersAdapter.Action.REFUND -> confirmRefund(order)
        }
    }

    private fun showReviewDialog(order: Order) {
        ReviewDialog.show(requireContext(), order.merchantName) { rating, content ->
            viewModel.submitReview(order, rating, content)
            toast(getString(R.string.review_submitted))
        }
    }

    private fun confirmPay(order: Order) {
        PaymentMethodDialog.show(
            requireContext(),
            order.merchantName,
            order.totalYuan,
            order.appointmentAt
        ) { method ->
            viewModel.pay(order, method.name, getString(method.labelRes))
            toast(getString(R.string.orders_pay_success))
        }
    }

    private fun confirmCancel(order: Order) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.orders_cancel)
            .setMessage(R.string.orders_cancel_confirm)
            .setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.common_confirm) { _, _ ->
                viewModel.cancel(order)
                toast(getString(R.string.orders_cancel_success))
            }
            .show()
    }

    private fun confirmComplete(order: Order) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.orders_confirm_use)
            .setMessage("${order.merchantName}\n${order.items.joinToString("、") { it.name }}")
            .setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.common_confirm) { _, _ ->
                viewModel.complete(order)
                toast(getString(R.string.orders_use_success))
            }
            .show()
    }

    private fun confirmRefund(order: Order) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.orders_refund)
            .setMessage(R.string.orders_refund_confirm)
            .setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.common_confirm) { _, _ ->
                viewModel.refund(order)
                toast(getString(R.string.orders_refund_success))
            }
            .show()
    }
}
