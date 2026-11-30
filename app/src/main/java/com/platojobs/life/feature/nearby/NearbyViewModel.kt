package com.platojobs.life.feature.nearby

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.platojobs.life.core.data.AppResult
import com.platojobs.life.core.data.MerchantRepository
import com.platojobs.life.core.data.SeedRepository
import com.platojobs.life.core.location.AppLocation
import com.platojobs.life.core.location.LocationProvider
import com.platojobs.life.core.model.Category
import com.platojobs.life.core.model.Merchant
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class NearbySort { DEFAULT, DISTANCE, RATING, SALES }

enum class NearbyLocationStatus { NO_PERMISSION, PERMISSION_DENIED, LOCATING, ACTIVE, UNAVAILABLE }

data class NearbyUiState(
    val categories: List<Category> = emptyList(),
    val merchants: List<Merchant> = emptyList(),
    val selectedCategory: String? = null,
    val sort: NearbySort = NearbySort.DEFAULT,
    val locationStatus: NearbyLocationStatus = NearbyLocationStatus.NO_PERMISSION,
    val refreshing: Boolean = false
)

private data class NearbyFilters(
    val categoryLabel: String?,
    val sort: NearbySort
)

class NearbyViewModel(
    private val seedRepository: SeedRepository,
    private val merchantRepository: MerchantRepository,
    private val locationProvider: LocationProvider
) : ViewModel() {

    private val selectedCategory = MutableStateFlow<String?>(null)
    private val sort = MutableStateFlow(NearbySort.DEFAULT)
    private val location = MutableStateFlow<AppLocation?>(null)
    private val locationStatus = MutableStateFlow(NearbyLocationStatus.NO_PERMISSION)
    private val refreshing = MutableStateFlow(false)

    private val filters = combine(selectedCategory, sort) { category, sortBy ->
        NearbyFilters(category, sortBy)
    }

    private val locationState = combine(location, locationStatus) { loc, status ->
        loc to status
    }

    val state: StateFlow<NearbyUiState> = combine(
        seedRepository.observeCategories(),
        merchantRepository.observeAll(),
        filters,
        locationState,
        refreshing
    ) { categories, merchants, filter, locPair, isRefreshing ->
        val withDistance = locPair.first?.let { current ->
            merchants.map { merchant ->
                merchant.copy(
                    distanceMeters = LocationProvider.distanceMeters(
                        current, merchant.latitude, merchant.longitude
                    )
                )
            }
        } ?: merchants

        val filtered = withDistance.filter {
            filter.categoryLabel == null || it.categoryLabel == filter.categoryLabel
        }
        val sorted = when (filter.sort) {
            NearbySort.DISTANCE -> filtered.sortedBy { it.distanceMeters }
            NearbySort.RATING -> filtered.sortedByDescending { it.rating }
            NearbySort.SALES -> filtered.sortedByDescending { it.monthlySales }
            NearbySort.DEFAULT -> filtered.sortedWith(
                compareByDescending<Merchant> { it.rating }.thenByDescending { it.monthlySales }
            )
        }
        NearbyUiState(
            categories = categories,
            merchants = sorted,
            selectedCategory = filter.categoryLabel,
            sort = filter.sort,
            locationStatus = locPair.second,
            refreshing = isRefreshing
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), NearbyUiState())

    fun selectCategory(label: String?) {
        selectedCategory.value = label
    }

    fun selectSort(value: NearbySort) {
        sort.value = value
    }

    fun onPermissionGranted() {
        requestLocation()
    }

    fun onPermissionDenied() {
        locationStatus.value = NearbyLocationStatus.PERMISSION_DENIED
    }

    fun updatePermission(hasPermission: Boolean) {
        if (!hasPermission && locationStatus.value != NearbyLocationStatus.LOCATING) {
            locationStatus.value = NearbyLocationStatus.NO_PERMISSION
        }
    }

    fun requestLocation() {
        if (locationStatus.value == NearbyLocationStatus.LOCATING) return
        viewModelScope.launch {
            locationStatus.value = NearbyLocationStatus.LOCATING
            val result = locationProvider.requestCurrentLocation()
            if (result == null) {
                locationStatus.value = NearbyLocationStatus.UNAVAILABLE
            } else {
                location.value = result
                locationStatus.value = NearbyLocationStatus.ACTIVE
            }
        }
    }

    fun refresh() {
        if (refreshing.value) return
        viewModelScope.launch {
            refreshing.value = true
            val result = seedRepository.ensureSeeded(forceRefresh = true)
            refreshing.value = false
            if (result is AppResult.Failure && locationStatus.value == NearbyLocationStatus.ACTIVE) {
                // 网络失败时继续使用本地缓存与已获取的定位
            }
        }
    }
}
