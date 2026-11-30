package com.platojobs.life.feature.payment

import android.app.AlertDialog
import android.content.Context
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.TextView
import androidx.annotation.StringRes
import androidx.core.content.ContextCompat
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.platojobs.life.R
import com.platojobs.life.core.util.Formatters

/** 支付方式：本地模拟，仅记录用户选择，不发起真实扣款。 */
enum class PaymentMethod(@param:StringRes val labelRes: Int) {
    WECHAT(R.string.payment_method_wechat),
    ALIPAY(R.string.payment_method_alipay),
    BALANCE(R.string.payment_method_balance);

    companion object {
        fun fromCode(code: String?): PaymentMethod? = entries.firstOrNull { it.name == code }

        /** 历史订单可能没有支付方式，回退到「在线支付」。 */
        fun labelResOf(code: String): Int =
            fromCode(code)?.labelRes ?: R.string.order_detail_online_pay
    }
}

/** 支付方式选择弹窗，订单列表与订单详情共用。 */
object PaymentMethodDialog {

    fun show(
        context: Context,
        merchantName: String,
        amountYuan: Int,
        appointmentAt: Long,
        onConfirm: (PaymentMethod) -> Unit
    ) {
        val onSurface = ContextCompat.getColor(context, R.color.on_surface)
        val muted = ContextCompat.getColor(context, R.color.on_surface_variant)
        val primary = ContextCompat.getColor(context, R.color.primary)
        fun dp(value: Int): Int = (value * context.resources.displayMetrics.density).toInt()

        val content = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(4), dp(20), dp(4))
        }
        content.addView(
            TextView(context).apply {
                text = merchantName
                setTextColor(onSurface)
                textSize = 15f
                setTypeface(typeface, android.graphics.Typeface.BOLD)
            }
        )
        content.addView(
            TextView(context).apply {
                text = Formatters.money(amountYuan)
                setTextColor(primary)
                textSize = 22f
                setTypeface(typeface, android.graphics.Typeface.BOLD)
                setPadding(0, dp(4), 0, 0)
            }
        )
        if (appointmentAt > 0L) {
            content.addView(
                TextView(context).apply {
                    text = context.getString(R.string.order_detail_appointment) +
                        "：" + Formatters.appointment(appointmentAt)
                    setTextColor(muted)
                    textSize = 12f
                    setPadding(0, dp(6), 0, 0)
                }
            )
        }

        content.addView(
            View(context).apply {
                setBackgroundColor(ContextCompat.getColor(context, R.color.divider))
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, dp(1)
                ).apply {
                    topMargin = dp(14)
                    bottomMargin = dp(4)
                }
            }
        )

        val group = RadioGroup(context).apply {
            orientation = LinearLayout.VERTICAL
        }
        var selected = PaymentMethod.WECHAT
        PaymentMethod.entries.forEachIndexed { index, method ->
            val radio = RadioButton(context).apply {
                id = View.generateViewId()
                text = context.getString(method.labelRes)
                setTextColor(onSurface)
                textSize = 15f
                tag = method
                isChecked = index == 0
            }
            group.addView(radio)
        }
        group.setOnCheckedChangeListener { _, checkedId ->
            selected = group.findViewById<RadioButton>(checkedId)?.tag as? PaymentMethod
                ?: PaymentMethod.WECHAT
        }
        content.addView(group)

        content.addView(
            TextView(context).apply {
                text = context.getString(R.string.payment_simulated_hint)
                setTextColor(muted)
                textSize = 12f
                setPadding(0, dp(8), 0, 0)
            }
        )

        val dialog = MaterialAlertDialogBuilder(context)
            .setTitle(R.string.payment_title)
            .setView(content)
            .setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(
                context.getString(R.string.payment_confirm, Formatters.money(amountYuan)),
                null
            )
            .create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                dialog.dismiss()
                onConfirm(selected)
            }
        }
        dialog.show()
    }
}
