package com.platojobs.life.feature.merchant

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.platojobs.life.core.data.CouponRepository
import com.platojobs.life.core.data.MerchantRepository
import com.platojobs.life.core.data.OrderRepository
import com.platojobs.life.core.model.Coupon
import com.platojobs.life.core.model.Merchant
import com.platojobs.life.core.model.Order
import com.platojobs.life.core.model.OrderItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class MerchantDetailUiState(
    val merchant: Merchant? = null,
    val cart: Map<String, Int> = emptyMap(),
    val claimedCouponIds: Set<String> = emptySet()
) {
    val itemCount: Int get() = cart.values.sum()

    val totalYuan: Int
        get() = merchant?.services?.sumOf { service ->
            (cart[service.id] ?: 0) * service.priceYuan
        } ?: 0
}

class MerchantDetailViewModel(
    private val merchantId: String,
    private val merchantRepository: MerchantRepository,
    private val couponRepository: CouponRepository,
    private val orderRepository: OrderRepository
) : ViewModel() {

    private val cart = MutableStateFlow<Map<String, Int>>(emptyMap())

    val state: StateFlow<MerchantDetailUiState> = combine(
        merchantRepository.observeMerchant(merchantId),
        cart,
        couponRepository.observeClaimedIds()
    ) { merchant, currentCart, claimed ->
        MerchantDetailUiState(
            merchant = merchant,
            cart = currentCart,
            claimedCouponIds = claimed.toSet()
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), MerchantDetailUiState())

    fun changeQuantity(serviceId: String, delta: Int) {
        val current = cart.value.toMutableMap()
        val next = ((current[serviceId] ?: 0) + delta).coerceIn(0, 9)
        if (next == 0) current.remove(serviceId) else current[serviceId] = next
        cart.value = current
    }

    fun toggleFavorite() {
        val merchant = state.value.merchant ?: return
        viewModelScope.launch {
            merchantRepository.toggleFavorite(merchant.id, !merchant.favorite)
        }
    }

    fun claimCoupon(coupon: Coupon) {
        viewModelScope.launch {
            couponRepository.claim(coupon)
        }
    }

    suspend fun createOrder(contactName: String, contactPhone: String, note: String): Order? {
        val merchant = state.value.merchant ?: return null
        val items = merchant.services.mapNotNull { service ->
            val quantity = cart.value[service.id] ?: 0
            if (quantity > 0) {
                OrderItem(
                    serviceId = service.id,
                    name = service.name,
                    priceYuan = service.priceYuan,
                    quantity = quantity
                )
            } else {
                null
            }
        }
        if (items.isEmpty()) return null
        val order = orderRepository.createOrder(
            merchant = merchant,
            items = items,
            contactName = contactName,
            contactPhone = contactPhone,
            note = note
        )
        cart.value = emptyMap()
        return order
    }
}
