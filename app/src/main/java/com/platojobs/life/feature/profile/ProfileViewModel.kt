package com.platojobs.life.feature.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.platojobs.life.core.data.AddressRepository
import com.platojobs.life.core.data.CouponRepository
import com.platojobs.life.core.data.MerchantRepository
import com.platojobs.life.core.data.OrderRepository
import com.platojobs.life.core.data.ProfileRepository
import com.platojobs.life.core.model.OrderStatus
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ProfileUiState(
    val nickname: String = ProfileRepository.DEFAULT_NICKNAME,
    val favoriteCount: Int = 0,
    val couponCount: Int = 0,
    val addressCount: Int = 0,
    val doneOrderCount: Int = 0
)

class ProfileViewModel(
    private val profileRepository: ProfileRepository,
    private val merchantRepository: MerchantRepository,
    private val couponRepository: CouponRepository,
    private val addressRepository: AddressRepository,
    private val orderRepository: OrderRepository
) : ViewModel() {

    val state: StateFlow<ProfileUiState> = combine(
        profileRepository.nickname,
        merchantRepository.observeFavorites(),
        couponRepository.observeCount(),
        addressRepository.observeCount(),
        orderRepository.observeOrders()
    ) { nickname, favorites, coupons, addresses, orders ->
        ProfileUiState(
            nickname = nickname,
            favoriteCount = favorites.size,
            couponCount = coupons,
            addressCount = addresses,
            doneOrderCount = orders.count { it.status == OrderStatus.DONE }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ProfileUiState())

    fun updateNickname(value: String) {
        if (value.isBlank()) return
        viewModelScope.launch { profileRepository.setNickname(value) }
    }
}
