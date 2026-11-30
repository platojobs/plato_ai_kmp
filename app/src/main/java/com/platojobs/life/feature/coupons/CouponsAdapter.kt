package com.platojobs.life.feature.coupons

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.platojobs.life.R
import com.platojobs.life.core.model.UserCoupon
import com.platojobs.life.core.util.Formatters
import com.platojobs.life.databinding.ItemCouponBinding

class CouponsAdapter(
    private val onUse: (UserCoupon) -> Unit
) : ListAdapter<UserCoupon, CouponsAdapter.VH>(diff) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH =
        VH(ItemCouponBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: VH, position: Int) {
        val coupon = getItem(position)
        holder.bind(coupon)
        holder.binding.root.setOnClickListener {
            if (!coupon.isUsed && !coupon.isExpired()) onUse(coupon)
        }
    }

    class VH(val binding: ItemCouponBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(coupon: UserCoupon) {
            val context = binding.root.context
            val expired = !coupon.isUsed && coupon.isExpired()
            val inactive = coupon.isUsed || expired
            binding.tvAmount.text = context.getString(
                R.string.common_yuan,
                coupon.amountYuan.toString()
            )
            binding.tvThreshold.text = context.getString(
                R.string.merchant_coupon_threshold,
                coupon.thresholdYuan
            )
            binding.tvMerchant.text = coupon.merchantName
            binding.tvTitle.text = coupon.title
            binding.tvValid.text = context.getString(
                R.string.coupons_valid_until,
                Formatters.couponDate(coupon.expiresAt)
            )
            binding.tvState.text = context.getString(
                when {
                    coupon.isUsed -> R.string.coupons_used
                    expired -> R.string.coupons_expired
                    else -> R.string.coupons_use
                }
            )
            val color = if (inactive) R.color.on_surface_muted else R.color.primary
            binding.tvState.setTextColor(ContextCompat.getColor(context, color))
            binding.tvAmount.alpha = if (inactive) 0.5f else 1f
            binding.tvMerchant.alpha = if (inactive) 0.6f else 1f
        }
    }

    companion object {
        private val diff = object : DiffUtil.ItemCallback<UserCoupon>() {
            override fun areItemsTheSame(oldItem: UserCoupon, newItem: UserCoupon) =
                oldItem.id == newItem.id

            override fun areContentsTheSame(oldItem: UserCoupon, newItem: UserCoupon) =
                oldItem == newItem
        }
    }
}
