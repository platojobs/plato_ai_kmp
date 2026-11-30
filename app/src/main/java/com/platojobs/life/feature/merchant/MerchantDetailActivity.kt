package com.platojobs.life.feature.merchant

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.text.InputFilter
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.ScrollView
import android.widget.TextView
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
import com.platojobs.life.core.model.Address
import com.platojobs.life.core.model.Merchant
import com.platojobs.life.core.model.UserCoupon
import com.platojobs.life.core.ui.applySystemBarPadding
import com.platojobs.life.core.ui.loadCover
import com.platojobs.life.core.ui.toast
import com.platojobs.life.core.ui.viewModelFactory
import com.platojobs.life.core.util.Formatters
import com.platojobs.life.databinding.ActivityMerchantDetailBinding
import com.platojobs.life.databinding.DialogAddressBinding
import com.platojobs.life.databinding.ItemTagBinding
import com.platojobs.life.feature.orderdetail.OrderDetailActivity
import kotlinx.coroutines.launch

class MerchantDetailActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMerchantDetailBinding

    private val merchantId: String by lazy {
        intent.getStringExtra(EXTRA_MERCHANT_ID).orEmpty()
    }

    private val againOrderId: String? by lazy {
        intent.getStringExtra(EXTRA_AGAIN_ORDER_ID)
    }

    private val viewModel: MerchantDetailViewModel by viewModels {
        val container = appContainer
        viewModelFactory {
            MerchantDetailViewModel(
                merchantId,
                againOrderId,
                container.merchantRepository,
                container.couponRepository,
                container.orderRepository,
                container.addressRepository,
                container.reviewRepository
            )
        }
    }

    private lateinit var servicesAdapter: ServiceAdapter
    private lateinit var couponsAdapter: MerchantCouponAdapter
    private lateinit var reviewAdapter: ReviewAdapter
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
        collectAgainResult()
    }

    private fun collectAgainResult() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.againResult.collect { result ->
                    if (result == null) return@collect
                    viewModel.consumeAgainResult()
                    when {
                        result.addedCount > 0 -> toast(
                            getString(R.string.merchant_again_added, result.addedCount)
                        )
                        result.skippedCount > 0 -> toast(
                            getString(R.string.merchant_again_unavailable)
                        )
                    }
                }
            }
        }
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

        reviewAdapter = ReviewAdapter()
        binding.rvReviews.apply {
            layoutManager = LinearLayoutManager(this@MerchantDetailActivity)
            adapter = reviewAdapter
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
                    reviewAdapter.submitList(state.reviews)
                    binding.tvReviewsTitle.isVisible = state.reviews.isNotEmpty()
                    binding.rvReviews.isVisible = state.reviews.isNotEmpty()
                    binding.tvReviewsTitle.text = getString(
                        R.string.merchant_reviews_count,
                        state.reviews.size
                    )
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
        val subtotal = state.totalYuan
        val usableCoupons = state.usableCoupons()
        var selectedCoupon: UserCoupon? = null
        var selectedAddress: Address? = state.selectedAddress

        val onSurface = ContextCompat.getColor(this, R.color.on_surface)
        val muted = ContextCompat.getColor(this, R.color.on_surface_variant)
        val dialogContent = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(4), dp(20), 0)
        }

        // 联系信息：默认使用默认地址，支持切换或当场新增
        val addressName = TextView(this).apply {
            setTextColor(onSurface)
            textSize = 15f
            setTypeface(typeface, android.graphics.Typeface.BOLD)
        }
        val addressDetail = TextView(this).apply {
            setTextColor(muted)
            textSize = 12f
            setPadding(0, dp(3), 0, 0)
        }
        val addressAction = TextView(this).apply {
            setTextColor(ContextCompat.getColor(this@MerchantDetailActivity, R.color.primary))
            textSize = 13f
            setPadding(dp(10), dp(4), 0, dp(4))
        }
        val addressRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = android.view.Gravity.CENTER_VERTICAL
            setPadding(dp(14), dp(12), dp(14), dp(12))
            background = ContextCompat.getDrawable(
                this@MerchantDetailActivity, R.drawable.bg_edit_text
            )
            addView(
                LinearLayout(this@MerchantDetailActivity).apply {
                    orientation = LinearLayout.VERTICAL
                    addView(addressName)
                    addView(addressDetail)
                },
                LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            )
            addView(addressAction)
        }

        fun refreshAddress() {
            val address = selectedAddress
            if (address == null) {
                addressName.text = getString(R.string.merchant_contact_empty)
                addressDetail.text = getString(R.string.merchant_contact_empty_hint)
                addressAction.text = getString(R.string.common_add)
            } else {
                addressName.text = getString(
                    R.string.merchant_contact_summary,
                    address.name,
                    address.phone
                )
                addressDetail.text = "${address.region} ${address.detail}"
                addressAction.text = getString(R.string.merchant_contact_change)
            }
        }

        fun applyAddress(address: Address) {
            selectedAddress = address
            viewModel.selectAddress(address.id)
            refreshAddress()
        }

        fun showAddressEditor() {
            val dialogBinding = DialogAddressBinding.inflate(layoutInflater)
            dialogBinding.switchDefault.isChecked = viewModel.state.value.addresses.isEmpty()
            MaterialAlertDialogBuilder(this@MerchantDetailActivity)
                .setTitle(R.string.address_add)
                .setView(dialogBinding.root)
                .setNegativeButton(R.string.common_cancel, null)
                .setPositiveButton(R.string.common_save, null)
                .create()
                .also { dialog ->
                    dialog.setOnShowListener {
                        dialog.getButton(android.app.AlertDialog.BUTTON_POSITIVE)
                            .setOnClickListener {
                                val name = dialogBinding.etName.text?.toString()?.trim().orEmpty()
                                val phone = dialogBinding.etPhone.text?.toString()?.trim().orEmpty()
                                val region = dialogBinding.etRegion.text?.toString()?.trim().orEmpty()
                                val detail = dialogBinding.etDetail.text?.toString()?.trim().orEmpty()
                                if (name.isEmpty() || phone.length < 7 ||
                                    region.isEmpty() || detail.isEmpty()
                                ) {
                                    toast(getString(R.string.address_incomplete))
                                    return@setOnClickListener
                                }
                                lifecycleScope.launch {
                                    val saved = viewModel.addAddress(
                                        name = name,
                                        phone = phone,
                                        region = region,
                                        detail = detail,
                                        isDefault = dialogBinding.switchDefault.isChecked
                                    )
                                    dialog.dismiss()
                                    applyAddress(saved)
                                }
                            }
                    }
                    dialog.show()
                }
        }

        fun showAddressChooser() {
            val addresses = viewModel.state.value.addresses
            if (addresses.isEmpty()) {
                showAddressEditor()
                return
            }
            val labels = addresses.map { address ->
                getString(
                    R.string.merchant_contact_option,
                    address.name,
                    address.phone,
                    address.region,
                    address.detail
                )
            }.toTypedArray()
            MaterialAlertDialogBuilder(this@MerchantDetailActivity)
                .setTitle(R.string.merchant_contact_select)
                .setItems(labels) { _, which -> applyAddress(addresses[which]) }
                .setNeutralButton(R.string.address_add) { _, _ -> showAddressEditor() }
                .setNegativeButton(R.string.common_cancel, null)
                .show()
        }

        addressRow.setOnClickListener { showAddressChooser() }
        refreshAddress()

        dialogContent.addView(
            TextView(this).apply {
                text = getString(R.string.merchant_contact_title)
                setTextColor(onSurface)
                textSize = 13f
                setTypeface(typeface, android.graphics.Typeface.BOLD)
                setPadding(0, dp(2), 0, dp(8))
            }
        )
        dialogContent.addView(addressRow)

        // 到店时间：默认尽快到店，也可按营业时间预约具体时段
        var selectedAppointmentAt = 0L
        val appointmentValue = TextView(this).apply {
            setTextColor(muted)
            textSize = 12f
            setPadding(0, dp(3), 0, 0)
        }
        val appointmentAction = TextView(this).apply {
            setTextColor(ContextCompat.getColor(this@MerchantDetailActivity, R.color.primary))
            textSize = 13f
            setPadding(dp(10), dp(4), 0, dp(4))
            text = getString(R.string.merchant_appointment_select)
        }
        val appointmentRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = android.view.Gravity.CENTER_VERTICAL
            setPadding(dp(14), dp(12), dp(14), dp(12))
            background = ContextCompat.getDrawable(
                this@MerchantDetailActivity, R.drawable.bg_edit_text
            )
            addView(
                LinearLayout(this@MerchantDetailActivity).apply {
                    orientation = LinearLayout.VERTICAL
                    addView(
                        TextView(this@MerchantDetailActivity).apply {
                            text = getString(R.string.merchant_appointment_title)
                            setTextColor(onSurface)
                            textSize = 15f
                            setTypeface(typeface, android.graphics.Typeface.BOLD)
                        }
                    )
                    addView(appointmentValue)
                },
                LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            )
            addView(appointmentAction)
        }
        fun refreshAppointment() {
            appointmentValue.text = Formatters.appointment(selectedAppointmentAt)
        }
        refreshAppointment()
        appointmentRow.setOnClickListener {
            AppointmentPicker.show(this, merchant.businessHours, selectedAppointmentAt) { at ->
                selectedAppointmentAt = at
                refreshAppointment()
            }
        }
        dialogContent.addView(
            appointmentRow,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(8) }
        )

        // 备注：选填，随订单保存并展示在订单详情
        val remarkInput = EditText(this).apply {
            hint = getString(R.string.merchant_remark_hint)
            setTextColor(onSurface)
            setHintTextColor(muted)
            textSize = 14f
            filters = arrayOf(InputFilter.LengthFilter(50))
            setSingleLine(true)
            setPadding(dp(14), dp(12), dp(14), dp(12))
            background = ContextCompat.getDrawable(
                this@MerchantDetailActivity, R.drawable.bg_edit_text
            )
        }
        dialogContent.addView(
            TextView(this).apply {
                text = getString(R.string.merchant_remark_title)
                setTextColor(onSurface)
                textSize = 13f
                setTypeface(typeface, android.graphics.Typeface.BOLD)
                setPadding(0, dp(12), 0, dp(8))
            }
        )
        dialogContent.addView(remarkInput)

        dialogContent.addView(dialogDivider())

        val summary = merchant.services
            .filter { (state.cart[it.id] ?: 0) > 0 }
            .joinToString("\n") { service ->
                val quantity = state.cart[service.id] ?: 0
                "${service.name} ×$quantity    ${Formatters.money(service.priceYuan * quantity)}"
            }
        dialogContent.addView(
            TextView(this).apply {
                text = summary
                setTextColor(onSurface)
                textSize = 14f
                setLineSpacing(dp(4).toFloat(), 1f)
            }
        )

        val discountValue = TextView(this).apply {
            setTextColor(ContextCompat.getColor(this@MerchantDetailActivity, R.color.primary))
            textSize = 14f
            setTypeface(typeface, android.graphics.Typeface.BOLD)
        }
        val discountRow = amountRow(getString(R.string.merchant_discount), discountValue)
        val payableValue = TextView(this).apply {
            setTextColor(ContextCompat.getColor(this@MerchantDetailActivity, R.color.primary))
            textSize = 20f
            setTypeface(typeface, android.graphics.Typeface.BOLD)
        }
        val payableRow = amountRow(getString(R.string.merchant_payable), payableValue)

        fun refreshTotals() {
            val discount = selectedCoupon?.discountFor(subtotal) ?: 0
            discountValue.text = "-" + Formatters.money(discount)
            discountRow.visibility = if (discount > 0) View.VISIBLE else View.GONE
            payableValue.text = Formatters.money(subtotal - discount)
        }

        if (usableCoupons.isNotEmpty()) {
            dialogContent.addView(dialogDivider())
            dialogContent.addView(
                TextView(this).apply {
                    text = getString(R.string.merchant_coupon_select)
                    setTextColor(onSurface)
                    textSize = 14f
                    setTypeface(typeface, android.graphics.Typeface.BOLD)
                    setPadding(0, dp(12), 0, dp(2))
                }
            )
            val group = RadioGroup(this).apply {
                orientation = LinearLayout.VERTICAL
            }
            val none = RadioButton(this).apply {
                id = View.generateViewId()
                text = getString(R.string.merchant_coupon_none)
                setTextColor(muted)
                isChecked = true
            }
            group.addView(none)
            usableCoupons.forEach { coupon ->
                group.addView(
                    RadioButton(this).apply {
                        id = View.generateViewId()
                        text = getString(
                            R.string.merchant_coupon_option,
                            coupon.title,
                            coupon.amountYuan
                        )
                        setTextColor(onSurface)
                        tag = coupon
                    }
                )
            }
            group.setOnCheckedChangeListener { radioGroup, checkedId ->
                selectedCoupon = radioGroup.findViewById<RadioButton>(checkedId)?.tag as? UserCoupon
                refreshTotals()
            }
            dialogContent.addView(group)
        }

        dialogContent.addView(dialogDivider())
        dialogContent.addView(
            amountRow(getString(R.string.merchant_subtotal), moneyText(Formatters.money(subtotal), muted))
        )
        dialogContent.addView(discountRow)
        dialogContent.addView(payableRow)
        dialogContent.addView(
            TextView(this).apply {
                text = getString(R.string.merchant_checkout_hint)
                setTextColor(muted)
                textSize = 12f
                setPadding(0, dp(10), 0, dp(4))
            }
        )
        refreshTotals()

        val scroll = ScrollView(this).apply { addView(dialogContent) }

        val dialog = MaterialAlertDialogBuilder(this)
            .setTitle(merchant.name)
            .setView(scroll)
            .setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.merchant_checkout, null)
            .create()
        dialog.setOnShowListener {
            dialog.getButton(android.app.AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val address = selectedAddress
                if (address == null) {
                    toast(getString(R.string.merchant_contact_required))
                    showAddressEditor()
                    return@setOnClickListener
                }
                dialog.dismiss()
                submitOrder(
                    selectedCoupon,
                    address,
                    selectedAppointmentAt,
                    remarkInput.text?.toString().orEmpty().trim()
                )
            }
        }
        dialog.show()
    }

    private fun amountRow(label: String, valueView: TextView): LinearLayout =
        LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = android.view.Gravity.CENTER_VERTICAL
            setPadding(0, dp(10), 0, dp(10))
            addView(
                TextView(this@MerchantDetailActivity).apply {
                    text = label
                    setTextColor(ContextCompat.getColor(this@MerchantDetailActivity, R.color.on_surface_variant))
                    textSize = 14f
                    layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                }
            )
            addView(valueView)
        }

    private fun moneyText(text: String, color: Int): TextView = TextView(this).apply {
        this.text = text
        setTextColor(color)
        textSize = 14f
    }

    private fun dialogDivider(): View = View(this).apply {
        setBackgroundColor(ContextCompat.getColor(this@MerchantDetailActivity, R.color.divider))
        layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, dp(1)
        ).apply { topMargin = dp(12) }
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun submitOrder(
        coupon: UserCoupon?,
        address: Address,
        appointmentAt: Long,
        remark: String
    ) {
        lifecycleScope.launch {
            val order = try {
                viewModel.createOrder(
                    contactName = address.name,
                    contactPhone = address.phone,
                    contactAddress = "${address.region} ${address.detail}".trim(),
                    appointmentAt = appointmentAt,
                    note = remark.ifBlank { getString(R.string.order_detail_remark_value) },
                    coupon = coupon
                )
            } catch (e: IllegalStateException) {
                toast(getString(R.string.merchant_coupon_unavailable))
                return@launch
            }
            if (order == null) {
                toast(getString(R.string.merchant_select_hint))
                return@launch
            }
            toast(getString(R.string.merchant_order_submitted))
            OrderDetailActivity.start(this@MerchantDetailActivity, order.id)
            finish()
        }
    }

    companion object {
        const val EXTRA_MERCHANT_ID = "extra_merchant_id"
        const val EXTRA_AGAIN_ORDER_ID = "extra_again_order_id"

        fun start(context: Context, merchantId: String) {
            context.startActivity(
                Intent(context, MerchantDetailActivity::class.java).putExtra(
                    EXTRA_MERCHANT_ID, merchantId
                )
            )
        }

        /** 「再来一单」：进入商家详情并把原订单中的商品回填到购物车。 */
        fun startAgain(context: Context, merchantId: String, orderId: String) {
            context.startActivity(
                Intent(context, MerchantDetailActivity::class.java).apply {
                    putExtra(EXTRA_MERCHANT_ID, merchantId)
                    putExtra(EXTRA_AGAIN_ORDER_ID, orderId)
                }
            )
        }
    }
}
