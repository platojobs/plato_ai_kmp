package com.platojobs.life.feature.merchant

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.platojobs.life.core.data.AddressRepository
import com.platojobs.life.core.data.CouponRepository
import com.platojobs.life.core.data.MerchantRepository
import com.platojobs.life.core.data.OrderRepository
import com.platojobs.life.core.data.ReviewRepository
import com.platojobs.life.core.model.Address
import com.platojobs.life.core.model.Coupon
import com.platojobs.life.core.model.Merchant
import com.platojobs.life.core.model.Order
import com.platojobs.life.core.model.OrderItem
import com.platojobs.life.core.model.Review
import com.platojobs.life.core.model.UserCoupon
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class MerchantDetailUiState(
    val merchant: Merchant? = null,
    val cart: Map<String, Int> = emptyMap(),
    val claimedCouponIds: Set<String> = emptySet(),
    val coupons: List<UserCoupon> = emptyList(),
    val addresses: List<Address> = emptyList(),
    val selectedAddressId: Long? = null,
    val reviews: List<Review> = emptyList()
) {
    /** 结算时使用的联系地址：手动选择优先，否则默认地址，再否则第一条。 */
    val selectedAddress: Address?
        get() = addresses.firstOrNull { it.id == selectedAddressId }
            ?: addresses.firstOrNull { it.isDefault }
            ?: addresses.firstOrNull()

    val itemCount: Int get() = cart.values.sum()

    /** 购物车小计，未扣除优惠券。 */
    val totalYuan: Int
        get() = merchant?.services?.sumOf { service ->
            (cart[service.id] ?: 0) * service.priceYuan
        } ?: 0

    /** 当前购物车可用的已领取优惠券。 */
    fun usableCoupons(now: Long = System.currentTimeMillis()): List<UserCoupon> {
        val merchantId = merchant?.id ?: return emptyList()
        return coupons.filter { it.isUsableFor(merchantId, totalYuan, now) }
    }
}

/** 「再来一单」回填结果：成功加入的商品件数，以及因服务下架被跳过的项数。 */
data class AgainResult(val addedCount: Int, val skippedCount: Int)

class MerchantDetailViewModel(
    private val merchantId: String,
    private val againOrderId: String? = null,
    private val merchantRepository: MerchantRepository,
    private val couponRepository: CouponRepository,
    private val orderRepository: OrderRepository,
    private val addressRepository: AddressRepository,
    private val reviewRepository: ReviewRepository
) : ViewModel() {

    private val cart = MutableStateFlow<Map<String, Int>>(emptyMap())
    private val selectedAddressId = MutableStateFlow<Long?>(null)

    private val _againResult = MutableStateFlow<AgainResult?>(null)
    val againResult: StateFlow<AgainResult?> = _againResult

    private val addressState = combine(
        addressRepository.observeAddresses(),
        selectedAddressId
    ) { addresses, selectedId -> addresses to selectedId }

    private val baseState = combine(
        merchantRepository.observeMerchant(merchantId),
        cart,
        couponRepository.observeClaimedIds(),
        couponRepository.observeCoupons(),
        addressState
    ) { merchant, currentCart, claimed, coupons, (addresses, selectedId) ->
        MerchantDetailUiState(
            merchant = merchant,
            cart = currentCart,
            claimedCouponIds = claimed.toSet(),
            coupons = coupons,
            addresses = addresses,
            selectedAddressId = selectedId
        )
    }

    val state: StateFlow<MerchantDetailUiState> = combine(
        baseState,
        reviewRepository.observeMerchantReviews(merchantId)
    ) { base, reviews ->
        base.copy(reviews = reviews)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), MerchantDetailUiState())

    init {
        if (againOrderId != null) {
            viewModelScope.launch { prefillFromOrder(againOrderId) }
        }
    }

    /** 「再来一单」：把原订单中的服务按当前价格与数量回填到购物车。 */
    private suspend fun prefillFromOrder(orderId: String) {
        val order = orderRepository.getOrder(orderId) ?: return
        if (order.merchantId != merchantId) return
        val merchant = merchantRepository.getMerchant(merchantId) ?: return
        val available = merchant.services.associateBy { it.id }
        val quantities = order.items.mapNotNull { item ->
            val service = available[item.serviceId] ?: return@mapNotNull null
            service.id to item.quantity.coerceIn(1, MAX_QUANTITY)
        }.toMap()
        val skipped = order.items.count { it.serviceId !in available }
        if (quantities.isNotEmpty() && cart.value.isEmpty()) {
            cart.value = quantities
        }
        _againResult.value = AgainResult(
            addedCount = quantities.values.sum(),
            skippedCount = skipped
        )
    }

    fun consumeAgainResult() {
        _againResult.value = null
    }

    fun changeQuantity(serviceId: String, delta: Int) {
        val current = cart.value.toMutableMap()
        val next = ((current[serviceId] ?: 0) + delta).coerceIn(0, MAX_QUANTITY)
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

    fun selectAddress(id: Long) {
        selectedAddressId.value = id
    }

    /** 在结算弹窗内新增地址，首条地址自动设为默认，并返回可直接下单使用的模型。 */
    suspend fun addAddress(
        name: String,
        phone: String,
        region: String,
        detail: String,
        isDefault: Boolean
    ): Address {
        val draft = Address(
            id = 0L,
            name = name,
            phone = phone,
            region = region,
            detail = detail,
            // 第一条地址始终设为默认，避免出现没有默认地址的情况
            isDefault = isDefault || state.value.addresses.isEmpty()
        )
        val newId = addressRepository.save(draft)
        val saved = draft.copy(id = newId)
        if (newId > 0L) selectAddress(newId)
        return saved
    }

    suspend fun createOrder(
        contactName: String,
        contactPhone: String,
        contactAddress: String,
        appointmentAt: Long,
        note: String,
        coupon: UserCoupon? = null
    ): Order? {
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
            contactAddress = contactAddress,
            appointmentAt = appointmentAt,
            note = note,
            coupon = coupon
        )
        cart.value = emptyMap()
        return order
    }

    companion object {
        private const val MAX_QUANTITY = 9
    }
}
