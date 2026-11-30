package com.platojobs.life.feature.coupons

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.platojobs.life.core.data.CouponRepository
import com.platojobs.life.core.model.UserCoupon
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

class CouponsViewModel(
    couponRepository: CouponRepository
) : ViewModel() {

    val coupons: StateFlow<List<UserCoupon>> = couponRepository.observeCoupons()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
}
