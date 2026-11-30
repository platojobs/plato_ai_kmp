package com.platojobs.life.feature.favorites

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.platojobs.life.core.data.MerchantRepository
import com.platojobs.life.core.model.Merchant
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

class FavoritesViewModel(
    merchantRepository: MerchantRepository
) : ViewModel() {

    val favorites: StateFlow<List<Merchant>> = merchantRepository.observeFavorites()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
}
