package com.platojobs.life.feature.home

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import androidx.core.view.isVisible
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.viewpager2.widget.ViewPager2
import com.google.android.material.snackbar.Snackbar
import com.platojobs.life.MainActivity
import com.platojobs.life.R
import com.platojobs.life.core.di.appContainer
import com.platojobs.life.core.ui.BaseFragment
import com.platojobs.life.core.ui.adapter.MerchantAdapter
import com.platojobs.life.core.ui.dp
import com.platojobs.life.core.ui.viewModelFactory
import com.platojobs.life.databinding.FragmentHomeBinding
import com.platojobs.life.feature.merchant.MerchantDetailActivity
import com.platojobs.life.feature.search.SearchActivity
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class HomeFragment : BaseFragment<FragmentHomeBinding>() {

    private val container by lazy { requireContext().appContainer }

    private val viewModel: HomeViewModel by viewModels {
        viewModelFactory {
            HomeViewModel(container.seedRepository, container.merchantRepository)
        }
    }

    private lateinit var bannerAdapter: BannerAdapter
    private lateinit var categoryAdapter: CategoryAdapter
    private lateinit var flashAdapter: FlashDealAdapter
    private lateinit var merchantAdapter: MerchantAdapter

    private val dots = mutableListOf<View>()
    private var currentBanner = 0
    private var lastOffline = false

    private val pageCallback = object : ViewPager2.OnPageChangeCallback() {
        override fun onPageSelected(position: Int) {
            currentBanner = position
            updateDots()
        }
    }

    override fun inflateBinding(inflater: LayoutInflater, container: ViewGroup?): FragmentHomeBinding =
        FragmentHomeBinding.inflate(inflater, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupLists()
        setupClicks()
        binding.swipeRefresh.setOnRefreshListener { viewModel.refresh() }
        binding.tvFooter.setOnClickListener {
            if (viewModel.state.value.hasMore) viewModel.loadMore()
        }
        binding.homeHeader.bannerPager.registerOnPageChangeCallback(pageCallback)
        collectState()
        collectUnread()
        startBannerAutoScroll()
    }

    private fun setupLists() {
        val context = requireContext()

        bannerAdapter = BannerAdapter { banner ->
            when {
                banner.merchantId.isNotBlank() ->
                    MerchantDetailActivity.start(context, banner.merchantId)
                banner.keyword.isNotBlank() ->
                    SearchActivity.start(context, banner.keyword)
                else -> SearchActivity.start(context, banner.title)
            }
        }
        binding.homeHeader.bannerPager.adapter = bannerAdapter

        categoryAdapter = CategoryAdapter { category ->
            SearchActivity.start(context, category.name)
        }
        binding.homeHeader.rvCategories.apply {
            layoutManager = GridLayoutManager(context, 4)
            adapter = categoryAdapter
            isNestedScrollingEnabled = false
        }

        flashAdapter = FlashDealAdapter { card ->
            MerchantDetailActivity.start(context, card.merchant.id)
        }
        binding.homeHeader.rvFlash.apply {
            layoutManager = LinearLayoutManager(context, LinearLayoutManager.HORIZONTAL, false)
            adapter = flashAdapter
            isNestedScrollingEnabled = false
        }

        merchantAdapter = MerchantAdapter(
            onClick = { merchant -> MerchantDetailActivity.start(context, merchant.id) },
            onFavoriteClick = { merchant ->
                viewLifecycleOwner.lifecycleScope.launch {
                    container.merchantRepository.toggleFavorite(merchant.id, !merchant.favorite)
                }
            }
        )
        binding.rvMerchants.apply {
            layoutManager = LinearLayoutManager(context)
            adapter = merchantAdapter
            isNestedScrollingEnabled = false
        }
    }

    private fun setupClicks() {
        binding.homeHeader.searchBar.setOnClickListener {
            SearchActivity.start(requireContext(), null)
        }
        binding.homeHeader.btnMessages.setOnClickListener {
            (activity as? MainActivity)?.switchTab(R.id.tab_messages)
        }
        binding.homeHeader.tvFlashMore.setOnClickListener {
            SearchActivity.start(requireContext(), null)
        }
        binding.homeHeader.tvCity.setOnClickListener {
            SearchActivity.start(requireContext(), null)
        }
    }

    private fun collectState() {
        viewLifecycleOwner.lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.state.collect { state ->
                    bannerAdapter.submitList(state.banners) {
                        if (currentBanner >= state.banners.size) currentBanner = 0
                        rebuildDots(state.banners.size)
                    }
                    categoryAdapter.submitList(state.categories)
                    flashAdapter.submitList(state.flashDeals)
                    merchantAdapter.submitList(state.merchants)
                    binding.swipeRefresh.isRefreshing = state.refreshing

                    binding.tvFooter.text = when {
                        state.loading -> getString(R.string.common_loading)
                        state.hasMore -> getString(R.string.common_more)
                        else -> getString(R.string.home_load_end)
                    }
                    binding.tvFooter.isClickable = state.hasMore && !state.loading

                    if (state.offline && !lastOffline) {
                        Snackbar.make(binding.root, R.string.home_offline_banner, Snackbar.LENGTH_LONG)
                            .show()
                    }
                    lastOffline = state.offline
                }
            }
        }
    }

    private fun collectUnread() {
        viewLifecycleOwner.lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                container.messageRepository.observeUnreadCount().collect { count ->
                    binding.homeHeader.viewMessageDot.isVisible = count > 0
                }
            }
        }
    }

    private fun rebuildDots(count: Int) {
        val containerView = binding.homeHeader.dotsContainer
        containerView.removeAllViews()
        dots.clear()
        if (count <= 1) return
        repeat(count) { index ->
            val dot = View(requireContext()).apply {
                layoutParams = LinearLayout.LayoutParams(
                    requireContext().dp(6f),
                    requireContext().dp(6f)
                ).apply {
                    leftMargin = requireContext().dp(3f)
                    rightMargin = requireContext().dp(3f)
                }
                setBackgroundResource(
                    if (index == currentBanner) R.drawable.bg_dot_selected else R.drawable.bg_dot_normal
                )
            }
            dots.add(dot)
            containerView.addView(dot)
        }
    }

    private fun updateDots() {
        dots.forEachIndexed { index, dot ->
            dot.setBackgroundResource(
                if (index == currentBanner) R.drawable.bg_dot_selected else R.drawable.bg_dot_normal
            )
        }
    }

    private fun startBannerAutoScroll() {
        viewLifecycleOwner.lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                while (true) {
                    delay(4_000)
                    val count = bannerAdapter.itemCount
                    if (count > 1) {
                        currentBanner = (currentBanner + 1) % count
                        binding.homeHeader.bannerPager.setCurrentItem(currentBanner, true)
                    }
                }
            }
        }
    }

    override fun onDestroyView() {
        binding.homeHeader.bannerPager.unregisterOnPageChangeCallback(pageCallback)
        super.onDestroyView()
    }
}
