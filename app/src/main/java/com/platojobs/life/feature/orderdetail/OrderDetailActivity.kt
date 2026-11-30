package com.platojobs.life.feature.orderdetail

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.imageview.ShapeableImageView
import com.google.android.material.shape.ShapeAppearanceModel
import com.platojobs.life.R
import com.platojobs.life.core.di.appContainer
import com.platojobs.life.core.model.Order
import com.platojobs.life.core.model.OrderStatus
import com.platojobs.life.core.model.Review
import com.platojobs.life.core.ui.applySystemBarPadding
import com.platojobs.life.core.ui.loadCover
import com.platojobs.life.core.ui.orderStatusColor
import com.platojobs.life.core.ui.orderStatusText
import com.platojobs.life.core.ui.toast
import com.platojobs.life.core.ui.view.OrderTimelineView
import com.platojobs.life.core.ui.viewModelFactory
import com.platojobs.life.core.util.Formatters
import com.platojobs.life.feature.merchant.MerchantDetailActivity
import com.platojobs.life.feature.payment.PaymentMethod
import com.platojobs.life.feature.payment.PaymentMethodDialog
import com.platojobs.life.feature.review.ReviewDialog
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

/**
 * 订单详情页：整个界面完全使用 Kotlin 代码构建，不使用 XML 布局。
 * 用于演示动态 UI 构建、自定义 View（OrderTimelineView）与状态驱动渲染。
 */
class OrderDetailActivity : AppCompatActivity() {

    private val orderId: String by lazy {
        intent.getStringExtra(EXTRA_ORDER_ID).orEmpty()
    }

    private val viewModel: OrderDetailViewModel by viewModels {
        val container = appContainer
        viewModelFactory {
            OrderDetailViewModel(
                orderId,
                container.orderRepository,
                container.messageRepository,
                container.notificationHelper,
                container.reviewRepository
            )
        }
    }

    private lateinit var root: LinearLayout
    private lateinit var scrollView: ScrollView
    private lateinit var content: LinearLayout
    private lateinit var bottomBar: LinearLayout
    private var renderedStatus: String? = null
    private var renderedReview: Review? = null

    private val surface: Int get() = ContextCompat.getColor(this, R.color.surface)
    private val bg: Int get() = ContextCompat.getColor(this, R.color.background)
    private val onSurface: Int get() = ContextCompat.getColor(this, R.color.on_surface)
    private val muted: Int get() = ContextCompat.getColor(this, R.color.on_surface_variant)
    private val outline: Int get() = ContextCompat.getColor(this, R.color.outline)
    private val primary: Int get() = ContextCompat.getColor(this, R.color.primary)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        buildScaffold()
        setContentView(root)
        collectOrder()
    }

    private fun buildScaffold() {
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(bg)
        }
        root.applySystemBarPadding(top = true)

        val topBar = FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(56)
            )
            setBackgroundColor(surface)
        }
        val backButton = ImageButton(this).apply {
            setImageResource(R.drawable.ic_arrow_back)
            setColorFilter(onSurface)
            background = ContextCompat.getDrawable(this@OrderDetailActivity, R.drawable.bg_circle_white)
            setPadding(dp(8), dp(8), dp(8), dp(8))
            contentDescription = getString(R.string.common_back)
            setOnClickListener { finish() }
            val lp = FrameLayout.LayoutParams(dp(40), dp(40)).apply {
                gravity = Gravity.START or Gravity.CENTER_VERTICAL
                marginStart = dp(12)
            }
            layoutParams = lp
        }
        val title = TextView(this).apply {
            text = getString(R.string.order_detail_title)
            setTextColor(onSurface)
            textSize = 17f
            setTypeface(typeface, Typeface.BOLD)
            gravity = Gravity.CENTER
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { gravity = Gravity.CENTER }
        }
        topBar.addView(backButton)
        topBar.addView(title)
        root.addView(topBar)

        scrollView = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f
            )
            isFillViewport = true
            overScrollMode = View.OVER_SCROLL_NEVER
        }
        content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(8), dp(16), dp(24))
        }
        scrollView.addView(
            content,
            ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        )
        root.addView(scrollView)

        bottomBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(16), dp(10), dp(16), dp(10))
            setBackgroundResource(R.drawable.bg_checkout_bar)
            elevation = dp(12).toFloat()
            visibility = View.GONE
        }
        root.addView(bottomBar)
        bottomBar.applySystemBarPadding(bottom = true)
    }

    private fun collectOrder() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                combine(viewModel.order, viewModel.review) { order, review -> order to review }
                    .collect { (order, review) ->
                        if (order == null) return@collect
                        render(order, review)
                    }
            }
        }
    }

    private fun render(order: Order, review: Review?) {
        if (renderedStatus == order.status && renderedReview == review) return
        renderedStatus = order.status
        renderedReview = review
        buildContent(order, review)
        buildBottomBar(order, review)
    }

    private fun buildContent(order: Order, review: Review?) {
        content.removeAllViews()
        content.addView(statusCard(order))
        if (order.status == OrderStatus.ONGOING) {
            content.addView(spacer(12))
            content.addView(verificationCard(order))
        }
        content.addView(spacer(12))
        content.addView(itemsCard(order))
        content.addView(spacer(12))
        content.addView(infoCard(order))
        if (order.status == OrderStatus.DONE && review != null) {
            content.addView(spacer(12))
            content.addView(reviewCard(review))
        }
        content.addView(spacer(12))
        content.addView(timelineCard(order))
    }

    private fun statusCard(order: Order): View {
        val card = card()
        val inner = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(18), dp(18), dp(18))
        }
        val status = TextView(this).apply {
            setText(orderStatusText(order.status))
            setTextColor(ContextCompat.getColor(this@OrderDetailActivity, orderStatusColor(order.status)))
            textSize = 20f
            setTypeface(typeface, Typeface.BOLD)
        }
        val hint = TextView(this).apply {
            text = when (order.status) {
                OrderStatus.PENDING -> getString(R.string.orders_status_pending)
                OrderStatus.ONGOING -> if (order.appointmentAt > 0L) {
                    getString(
                        R.string.order_detail_appointment_hint,
                        Formatters.appointment(order.appointmentAt)
                    )
                } else {
                    getString(R.string.order_detail_remark_value)
                }
                OrderStatus.DONE -> getString(R.string.orders_use_success)
                OrderStatus.REFUNDED -> getString(R.string.order_detail_refund_hint)
                else -> getString(R.string.orders_cancel_success)
            }
            setTextColor(muted)
            textSize = 12f
            setPadding(0, dp(6), 0, 0)
        }
        val amount = TextView(this).apply {
            text = getString(R.string.order_detail_amount) + "  " + Formatters.money(order.totalYuan)
            setTextColor(
                if (order.status == OrderStatus.CANCELED || order.status == OrderStatus.REFUNDED) {
                    muted
                } else {
                    primary
                }
            )
            textSize = 22f
            setTypeface(typeface, Typeface.BOLD)
            setPadding(0, dp(16), 0, 0)
        }
        inner.addView(status)
        inner.addView(hint)
        inner.addView(amount)
        card.addView(inner)
        return card
    }

    private fun verificationCard(order: Order): View {
        val card = card()
        val inner = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(18), dp(18), dp(18), dp(18))
        }
        inner.addView(
            TextView(this).apply {
                text = getString(R.string.order_detail_verify_title)
                setTextColor(onSurface)
                textSize = 16f
                setTypeface(typeface, Typeface.BOLD)
            }
        )
        inner.addView(
            TextView(this).apply {
                text = getString(R.string.order_detail_verify_hint)
                setTextColor(muted)
                textSize = 12f
                setPadding(0, dp(4), 0, 0)
            }
        )
        val qrSize = dp(168)
        inner.addView(
            ImageView(this).apply {
                setImageBitmap(OrderCode.qrBitmap(order.id, qrSize))
                contentDescription = getString(R.string.order_detail_verify_title)
                scaleType = ImageView.ScaleType.FIT_CENTER
                layoutParams = LinearLayout.LayoutParams(qrSize, qrSize).apply {
                    topMargin = dp(14)
                }
            }
        )
        inner.addView(
            TextView(this).apply {
                text = OrderCode.sixDigits(order.id).chunked(3).joinToString(" ")
                setTextColor(primary)
                textSize = 26f
                setTypeface(typeface, Typeface.BOLD)
                letterSpacing = 0.12f
                setPadding(0, dp(10), 0, 0)
            }
        )
        card.addView(inner)
        return card
    }

    private fun itemsCard(order: Order): View {
        val card = card()
        val inner = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(16), dp(16), dp(16))
        }

        val merchantRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setOnClickListener {
                MerchantDetailActivity.start(this@OrderDetailActivity, order.merchantId)
            }
        }
        val cover = ShapeableImageView(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(48), dp(48))
            scaleType = ImageView.ScaleType.CENTER_CROP
            shapeAppearanceModel = ShapeAppearanceModel.builder()
                .setAllCornerSizes(dp(12).toFloat())
                .build()
            loadCover(order.coverKey)
        }
        val merchantName = TextView(this).apply {
            text = order.merchantName
            setTextColor(onSurface)
            textSize = 15f
            setTypeface(typeface, Typeface.BOLD)
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginStart = dp(10)
            }
        }
        merchantRow.addView(cover)
        merchantRow.addView(merchantName)
        inner.addView(merchantRow)

        inner.addView(divider(dp(14), dp(14)))

        order.items.forEach { item ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                setPadding(0, dp(10), 0, dp(10))
            }
            val name = TextView(this).apply {
                text = "${item.name}  ×${item.quantity}"
                setTextColor(onSurface)
                textSize = 14f
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            }
            val price = TextView(this).apply {
                text = Formatters.money(item.priceYuan * item.quantity)
                setTextColor(muted)
                textSize = 14f
            }
            row.addView(name)
            row.addView(price)
            inner.addView(row)
        }

        inner.addView(divider(dp(12), dp(12)))

        if (order.discountYuan > 0) {
            inner.addView(
                amountRow(
                    getString(R.string.order_detail_subtotal),
                    Formatters.money(order.subtotalYuan),
                    muted,
                    emphasize = false
                )
            )
            inner.addView(
                amountRow(
                    getString(R.string.order_detail_discount),
                    "-" + Formatters.money(order.discountYuan),
                    primary,
                    emphasize = false
                )
            )
        }
        inner.addView(
            amountRow(
                getString(R.string.order_detail_amount),
                Formatters.money(order.totalYuan),
                primary,
                emphasize = true
            )
        )

        card.addView(inner)
        return card
    }

    private fun amountRow(
        label: String,
        value: String,
        valueColor: Int,
        emphasize: Boolean
    ): View {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(6), 0, dp(6))
        }
        val labelView = TextView(this).apply {
            text = label
            setTextColor(muted)
            textSize = 13f
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        val valueView = TextView(this).apply {
            text = value
            setTextColor(valueColor)
            textSize = if (emphasize) 18f else 14f
            if (emphasize) setTypeface(typeface, Typeface.BOLD)
        }
        row.addView(labelView)
        row.addView(valueView)
        return row
    }

    private fun infoCard(order: Order): View {
        val card = card()
        val inner = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(8), dp(16), dp(8))
        }
        inner.addView(infoRow(getString(R.string.order_detail_number), order.id, showCopy = true))
        inner.addView(infoRow(getString(R.string.order_detail_time), Formatters.dateTime(order.createdAt)))
        inner.addView(
            infoRow(
                getString(R.string.order_detail_appointment),
                Formatters.appointment(order.appointmentAt)
            )
        )
        inner.addView(
            infoRow(
                getString(R.string.order_detail_contact),
                listOf(order.contactName, order.contactPhone).filter { it.isNotBlank() }.joinToString(" ")
            )
        )
        if (order.contactAddress.isNotBlank()) {
            inner.addView(infoRow(getString(R.string.order_detail_address), order.contactAddress))
        }
        inner.addView(
            infoRow(
                getString(R.string.order_detail_pay_method),
                getString(PaymentMethod.labelResOf(order.payMethod))
            )
        )
        if (order.discountYuan > 0) {
            inner.addView(infoRow(getString(R.string.order_detail_coupon), order.couponTitle))
        }
        inner.addView(infoRow(getString(R.string.order_detail_remark), order.note.ifBlank { "-" }))
        card.addView(inner)
        return card
    }

    private fun reviewCard(review: Review): View {
        val card = card()
        val inner = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(16), dp(16), dp(16))
        }
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val title = TextView(this).apply {
            text = getString(R.string.order_detail_my_review)
            setTextColor(onSurface)
            textSize = 15f
            setTypeface(typeface, Typeface.BOLD)
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        val time = TextView(this).apply {
            text = Formatters.dateTime(review.createdAt)
            setTextColor(muted)
            textSize = 12f
        }
        header.addView(title)
        header.addView(time)
        inner.addView(header)

        val stars = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, dp(8), 0, 0)
        }
        repeat(5) { index ->
            stars.addView(
                TextView(this).apply {
                    text = "★"
                    textSize = 18f
                    setTextColor(
                        ContextCompat.getColor(
                            this@OrderDetailActivity,
                            if (index < review.rating) R.color.star else R.color.outline
                        )
                    )
                }
            )
        }
        inner.addView(stars)

        inner.addView(
            TextView(this).apply {
                text = review.content.ifBlank { getString(R.string.review_only_rating) }
                setTextColor(onSurface)
                textSize = 14f
                setLineSpacing(dp(3).toFloat(), 1f)
                setPadding(0, dp(8), 0, 0)
            }
        )
        card.addView(inner)
        return card
    }

    private fun timelineCard(order: Order): View {
        val card = card()
        val inner = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(16), dp(16), dp(8))
        }
        val title = TextView(this).apply {
            text = getString(R.string.order_detail_timeline)
            setTextColor(onSurface)
            textSize = 15f
            setTypeface(typeface, Typeface.BOLD)
        }
        val steps = listOf(
            getString(R.string.order_detail_step_created),
            getString(R.string.order_detail_step_paid),
            getString(R.string.order_detail_step_used),
            getString(R.string.order_detail_step_done)
        )
        val current = when (order.status) {
            OrderStatus.PENDING -> 0
            OrderStatus.ONGOING -> 1
            OrderStatus.DONE -> 3
            OrderStatus.REFUNDED -> 1
            else -> 0
        }
        val timeline = OrderTimelineView(this).apply {
            setSteps(steps, current)
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(10) }
        }
        inner.addView(title)
        inner.addView(timeline)
        card.addView(inner)
        return card
    }

    private fun infoRow(label: String, value: String, showCopy: Boolean = false): View {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(11), 0, dp(11))
        }
        val labelView = TextView(this).apply {
            text = label
            setTextColor(muted)
            textSize = 13f
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        val valueView = TextView(this).apply {
            text = value
            setTextColor(onSurface)
            textSize = 13f
            gravity = Gravity.END
        }
        row.addView(labelView)
        row.addView(valueView)
        if (showCopy) {
            val copy = TextView(this).apply {
                text = getString(R.string.order_detail_copy)
                setTextColor(primary)
                textSize = 12f
                setPadding(dp(10), dp(4), 0, dp(4))
                setOnClickListener {
                    val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    clipboard.setPrimaryClip(ClipData.newPlainText("order", value))
                    toast(getString(R.string.order_detail_copied))
                }
            }
            row.addView(copy)
        }
        return row
    }

    private fun buildBottomBar(order: Order, review: Review?) {
        bottomBar.removeAllViews()
        val actions = when (order.status) {
            OrderStatus.PENDING -> listOf(
                getString(R.string.orders_cancel) to false,
                getString(R.string.orders_pay) to true
            )
            OrderStatus.ONGOING -> listOf(
                getString(R.string.orders_refund) to false,
                getString(R.string.orders_confirm_use) to true
            )
            OrderStatus.DONE -> buildList {
                add(getString(R.string.orders_again) to false)
                if (review == null) add(getString(R.string.orders_review) to true)
            }
            else -> listOf(getString(R.string.orders_again) to false)
        }
        bottomBar.isVisible = actions.isNotEmpty()
        actions.forEach { (label, isPrimary) ->
            val button = MaterialButton(
                this,
                null,
                com.google.android.material.R.attr.materialButtonStyle
            ).apply {
                text = label
                cornerRadius = dp(24)
                textSize = 14f
                setTypeface(typeface, Typeface.BOLD)
                isAllCaps = false
                minHeight = dp(44)
                val lp = LinearLayout.LayoutParams(0, dp(46), 1f).apply {
                    marginStart = dp(8)
                }
                layoutParams = lp
                if (isPrimary) {
                    backgroundTintList = ColorStateList.valueOf(primary)
                    setTextColor(ContextCompat.getColor(this@OrderDetailActivity, R.color.white))
                } else {
                    backgroundTintList = ColorStateList.valueOf(
                        ContextCompat.getColor(this@OrderDetailActivity, R.color.surface)
                    )
                    setTextColor(onSurface)
                    strokeWidth = dp(1)
                    strokeColor = ContextCompat.getColorStateList(
                        this@OrderDetailActivity, R.color.outline
                    )
                }
                setOnClickListener { handleAction(order, label) }
            }
            bottomBar.addView(button)
        }
    }

    private fun handleAction(order: Order, label: String) {
        when (order.status) {
            OrderStatus.PENDING -> {
                if (label == getString(R.string.orders_pay)) {
                    PaymentMethodDialog.show(
                        this,
                        order.merchantName,
                        order.totalYuan,
                        order.appointmentAt
                    ) { method ->
                        viewModel.pay(method.name, getString(method.labelRes))
                        toast(getString(R.string.orders_pay_success))
                    }
                } else {
                    MaterialAlertDialogBuilder(this)
                        .setTitle(R.string.orders_cancel)
                        .setMessage(R.string.orders_cancel_confirm)
                        .setNegativeButton(R.string.common_cancel, null)
                        .setPositiveButton(R.string.common_confirm) { _, _ ->
                            viewModel.cancel()
                            toast(getString(R.string.orders_cancel_success))
                        }
                        .show()
                }
            }
            OrderStatus.ONGOING -> {
                if (label == getString(R.string.orders_refund)) {
                    MaterialAlertDialogBuilder(this)
                        .setTitle(R.string.orders_refund)
                        .setMessage(R.string.orders_refund_confirm)
                        .setNegativeButton(R.string.common_cancel, null)
                        .setPositiveButton(R.string.common_confirm) { _, _ ->
                            viewModel.refund()
                            toast(getString(R.string.orders_refund_success))
                        }
                        .show()
                } else {
                    viewModel.complete()
                    toast(getString(R.string.orders_use_success))
                }
            }
            OrderStatus.DONE -> {
                if (label == getString(R.string.orders_review)) {
                    ReviewDialog.show(this, order.merchantName) { rating, content ->
                        viewModel.submitReview(rating, content)
                        toast(getString(R.string.review_submitted))
                    }
                } else {
                    MerchantDetailActivity.startAgain(this, order.merchantId, order.id)
                }
            }
            else -> {
                MerchantDetailActivity.startAgain(this, order.merchantId, order.id)
            }
        }
    }

    private fun card(): MaterialCardView = MaterialCardView(this).apply {
        layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
        radius = dp(18).toFloat()
        cardElevation = 0f
        strokeWidth = dp(1)
        strokeColor = ContextCompat.getColor(this@OrderDetailActivity, R.color.outline)
        setCardBackgroundColor(surface)
    }

    private fun divider(top: Int = 0, bottom: Int = 0): View = View(this).apply {
        setBackgroundColor(ContextCompat.getColor(this@OrderDetailActivity, R.color.divider))
        layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, dp(1)
        ).apply {
            topMargin = top
            bottomMargin = bottom
        }
    }

    private fun spacer(height: Int): View = View(this).apply {
        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(height))
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    companion object {
        const val EXTRA_ORDER_ID = "extra_order_id"

        fun start(context: Context, orderId: String) {
            context.startActivity(
                Intent(context, OrderDetailActivity::class.java).putExtra(EXTRA_ORDER_ID, orderId)
            )
        }
    }
}
