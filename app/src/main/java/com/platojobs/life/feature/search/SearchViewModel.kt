package com.platojobs.life.feature.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.platojobs.life.core.data.MerchantRepository
import com.platojobs.life.core.data.ProfileRepository
import com.platojobs.life.core.data.SeedRepository
import com.platojobs.life.core.model.Merchant
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SearchUiState(
    val query: String = "",
    val results: List<Merchant> = emptyList(),
    val searching: Boolean = false,
    val history: List<String> = emptyList(),
    val hotKeywords: List<String> = emptyList()
)

class SearchViewModel(
    private val merchantRepository: MerchantRepository,
    private val profileRepository: ProfileRepository,
    private val seedRepository: SeedRepository
) : ViewModel() {

    private val query = MutableStateFlow("")
    private val results = MutableStateFlow<List<Merchant>>(emptyList())
    private val searching = MutableStateFlow(false)
    private var debounceJob: Job? = null

    val state: StateFlow<SearchUiState> = combine(
        query,
        results,
        searching,
        profileRepository.searchHistory,
        seedRepository.observeHotKeywords()
    ) { currentQuery, resultList, isSearching, history, hot ->
        SearchUiState(
            query = currentQuery,
            results = resultList,
            searching = isSearching,
            history = history,
            hotKeywords = hot
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SearchUiState())

    init {
        viewModelScope.launch { seedRepository.ensureSeeded() }
    }

    fun onQueryChanged(text: String) {
        query.value = text
        debounceJob?.cancel()
        if (text.isBlank()) {
            results.value = emptyList()
            searching.value = false
            return
        }
        debounceJob = viewModelScope.launch {
            delay(320)
            runSearch(text, saveHistory = false)
        }
    }

    fun submit(keyword: String) {
        val value = keyword.trim()
        if (value.isEmpty()) return
        query.value = value
        debounceJob?.cancel()
        viewModelScope.launch { runSearch(value, saveHistory = true) }
    }

    fun clearHistory() {
        viewModelScope.launch { profileRepository.clearSearchHistory() }
    }

    private suspend fun runSearch(keyword: String, saveHistory: Boolean) {
        searching.value = true
        results.value = merchantRepository.search(keyword)
        searching.value = false
        if (saveHistory) profileRepository.addSearchKeyword(keyword)
    }
}
