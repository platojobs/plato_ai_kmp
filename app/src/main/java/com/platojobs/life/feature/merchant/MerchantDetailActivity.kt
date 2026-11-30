package com.platojobs.life.feature.merchant

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.isVisible
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.platojobs.life.R
import com.platojobs.life.core.di.appContainer
import com.platojobs.life.core.model.Merchant
import com.platojobs.life.core.ui.applySystemBarPadding
import com.platojobs.life.core.ui.loadCover
import com.platojobs.life.core.ui.toast
import com.platojobs.life.core.ui.viewModelFactory
import com.platojobs.life.core.util.Formatters
import com.platojobs.life.databinding.ActivityMerchantDetailBinding
import com.platojobs.life.databinding.ItemTagBinding
import com.platojobs.life.feature.orderdetail.OrderDetailActivity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class MerchantDetailActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMerchantDetailBinding

    private val merchantId: String by lazy {
        intent.getStringExtra(EXTRA_MERCHANT_ID).orEmpty()
    }

    private val viewModel: MerchantDetailViewModel by viewModels {
        val container = appContainer
        viewModelFactory {
            MerchantDetailViewModel(
                merchantId,
                container.merchantRepository,
                container.couponRepository,
                container.orderRepository
            )
        }
    }

    private lateinit var servicesAdapter: ServiceAdapter
    private lateinit var couponsAdapter: MerchantCouponAdapter
    private var currentMerchant: Merchant? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        binding = ActivityMerchantDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)
        WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightStatusBars = false
        binding.topBar.applySystemBarPadding(top = true)
        binding.bottomBar.applySystemBarPadding(bottom = true)

        binding.btnBack.setOnClickListener { finish() }
        binding.btnFavorite.setOnClickListener { viewModel.toggleFavorite() }
        binding.rowPhone.setOnClickListener { dialMerchant() }
        binding.btnCheckout.setOnClickListener { checkout() }

        setupLists()
        collectState()
    }

    private fun setupLists() {
        servicesAdapter = ServiceAdapter { service, delta ->
            viewModel.changeQuantity(service.id, delta)
        }
        binding.rvServices.apply {
            layoutManager = LinearLayoutManager(this@MerchantDetailActivity)
            adapter = servicesAdapter
            isNestedScrollingEnabled = false
        }

        couponsAdapter = MerchantCouponAdapter { coupon ->
            viewModel.claimCoupon(coupon)
            toast(getString(R.string.merchant_coupon_claimed_toast))
        }
        binding.rvCoupons.apply {
            layoutManager = LinearLayoutManager(this@MerchantDetailActivity)
            adapter = couponsAdapter
            isNestedScrollingEnabled = false
        }
    }

    private fun collectState() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.state.collect { state ->
                    val merchant = state.merchant ?: return@collect
                    currentMerchant = merchant
                    bindMerchant(merchant)
                    servicesAdapter.submit(merchant.services, state.cart)
                    couponsAdapter.submitList(
                        merchant.coupons.map { CouponRow(it, it.id in state.claimedCouponIds) }
                    )
                    binding.rvCoupons.isVisible = merchant.coupons.isNotEmpty()
                    binding.tvCouponsTitle.isVisible = merchant.coupons.isNotEmpty()
                    binding.tvSelectedCount.text = getString(
                        R.string.merchant_selected,
                        state.itemCount
                    )
                    binding.tvTotal.text = Formatters.money(state.totalYuan)
                    binding.btnCheckout.isEnabled = state.itemCount > 0
                    binding.btnCheckout.alpha = if (state.itemCount > 0) 1f else 0.5f
                }
            }
        }
    }

    private fun bindMerchant(merchant: Merchant) {
        binding.ivCover.loadCover(merchant.coverKey)
        binding.tvName.text = merchant.name
        binding.tvRating.text = getString(R.string.merchant_rating, merchant.ratingText)
        binding.tvRatingCount.text = "(${merchant.ratingCount})"
        binding.tvPerCapita.text = getString(R.string.merchant_per_capita, merchant.perCapita)
        binding.tvDistance.text = merchant.distanceText
        binding.tvHours.text = merchant.businessHours
        binding.tvAddress.text = merchant.address
        binding.tvPhone.text = merchant.phone

        binding.radialScore.setScoreValue(merchant.rating.toFloat())
        binding.tvTasteScore.text = String.format("%.1f", merchant.tasteScore)
        binding.tvServiceScore.text = String.format("%.1f", merchant.serviceScore)
        binding.tvEnvScore.text = String.format("%.1f", merchant.envScore)
        binding.progressTaste.progress = (merchant.tasteScore * 10).toInt()
        binding.progressService.progress = (merchant.serviceScore * 10).toInt()
        binding.progressEnv.progress = (merchant.envScore * 10).toInt()

        binding.flowTags.removeAllViews()
        merchant.tags.forEach { tag ->
            val tagView = ItemTagBinding.inflate(
                LayoutInflater.from(this), binding.flowTags, false
            ).root
            tagView.text = tag
            binding.flowTags.addView(tagView)
        }

        binding.btnFavorite.setImageResource(
            if (merchant.favorite) R.drawable.ic_heart else R.drawable.ic_heart_outline
        )
        binding.btnFavorite.contentDescription = getString(
            if (merchant.favorite) R.string.merchant_favorite_on else R.string.merchant_favorite_off
        )
        binding.btnFavorite.setColorFilter(
            ContextCompat.getColor(
                this,
                if (merchant.favorite) R.color.primary else R.color.on_surface_variant
            )
        )
    }

    private fun dialMerchant() {
        val merchant = currentMerchant ?: return
        val phone = merchant.phone.filter { it.isDigit() || it == '-' }
        runCatching {
            startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone")))
        }.onFailure {
            toast(getString(R.string.merchant_contact_permission))
        }
    }

    private fun checkout() {
        val state = viewModel.state.value
        val merchant = state.merchant ?: return
        if (state.itemCount == 0) {
            toast(getString(R.string.merchant_select_hint))
            return
        }
        val summary = merchant.services
            .filter { (state.cart[it.id] ?: 0) > 0 }
            .joinToString("\n") { service ->
                "${service.name} ×${state.cart[service.id]}    ${Formatters.money(service.priceYuan * (state.cart[service.id] ?: 0))}"
            }
        MaterialAlertDialogBuilder(this)
            .setTitle(merchant.name)
            .setMessage("$summary\n\n合计 ${Formatters.money(state.totalYuan)}\n到店出示订单编号即可核销")
            .setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.merchant_checkout) { _, _ -> submitOrder() }
            .show()
    }

    private fun submitOrder() {
        lifecycleScope.launch {
            val nickname = appContainer.profileRepository.nickname.first()
            val order = viewModel.createOrder(
                contactName = nickname,
                contactPhone = "",
                note = getString(R.string.order_detail_remark_value)
            )
            if (order == null) {
                toast(getString(R.string.merchant_select_hint))
                return@launch
            }
            toast("下单成功，请完成支付")
            OrderDetailActivity.start(this@MerchantDetailActivity, order.id)
            finish()
        }
    }

    companion object {
        const val EXTRA_MERCHANT_ID = "extra_merchant_id"

        fun start(context: Context, merchantId: String) {
            context.startActivity(
                Intent(context, MerchantDetailActivity::class.java).putExtra(
                    EXTRA_MERCHANT_ID, merchantId
                )
            )
        }
    }
}
