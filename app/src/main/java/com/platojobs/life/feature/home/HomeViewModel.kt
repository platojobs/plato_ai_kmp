package com.platojobs.life.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.platojobs.life.core.data.AppResult
import com.platojobs.life.core.data.MerchantRepository
import com.platojobs.life.core.data.SeedRepository
import com.platojobs.life.core.model.Banner
import com.platojobs.life.core.model.Category
import com.platojobs.life.core.model.FlashDeal
import com.platojobs.life.core.model.Merchant
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class FlashDealCard(val deal: FlashDeal, val merchant: Merchant)

data class HomeUiState(
    val banners: List<Banner> = emptyList(),
    val categories: List<Category> = emptyList(),
    val flashDeals: List<FlashDealCard> = emptyList(),
    val merchants: List<Merchant> = emptyList(),
    val hasMore: Boolean = false,
    val loading: Boolean = true,
    val refreshing: Boolean = false,
    val offline: Boolean = false
)

private data class HomeContent(
    val banners: List<Banner>,
    val categories: List<Category>,
    val flashDeals: List<FlashDeal>
)

private data class HomeFlags(
    val loading: Boolean,
    val refreshing: Boolean,
    val offline: Boolean
)

class HomeViewModel(
    private val seedRepository: SeedRepository,
    private val merchantRepository: MerchantRepository
) : ViewModel() {

    private val visibleCount = MutableStateFlow(PAGE_SIZE)
    private val loading = MutableStateFlow(true)
    private val refreshing = MutableStateFlow(false)
    private val offline = MutableStateFlow(false)

    private val contentFlow = combine(
        seedRepository.observeBanners(),
        seedRepository.observeCategories(),
        seedRepository.observeFlashDeals()
    ) { banners, categories, deals -> HomeContent(banners, categories, deals) }

    private val flagsFlow = combine(loading, refreshing, offline) { l, r, o ->
        HomeFlags(l, r, o)
    }

    val state: StateFlow<HomeUiState> = combine(
        contentFlow,
        merchantRepository.observeAll(),
        visibleCount,
        flagsFlow
    ) { content, merchants, visible, flags ->
        val flashCards = content.flashDeals.mapNotNull { deal ->
            merchants.firstOrNull { it.id == deal.merchantId }?.let { FlashDealCard(deal, it) }
        }
        HomeUiState(
            banners = content.banners,
            categories = content.categories,
            flashDeals = flashCards,
            merchants = merchants.take(visible),
            hasMore = merchants.size > visible,
            loading = flags.loading,
            refreshing = flags.refreshing,
            offline = flags.offline
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    init {
        refresh(initial = true)
    }

    fun refresh(initial: Boolean = false) {
        if (refreshing.value) return
        viewModelScope.launch {
            refreshing.value = true
            if (initial) loading.value = true
            val result = seedRepository.ensureSeeded(forceRefresh = !initial)
            offline.value = result is AppResult.Failure
            loading.value = false
            refreshing.value = false
            visibleCount.value = PAGE_SIZE
        }
    }

    fun loadMore() {
        if (!state.value.hasMore) return
        visibleCount.value = visibleCount.value + PAGE_SIZE
    }

    companion object {
        private const val PAGE_SIZE = 6
    }
}
