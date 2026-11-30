package com.platojobs.life.feature.merchant

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.platojobs.life.R
import com.platojobs.life.core.model.Coupon
import com.platojobs.life.core.model.Review
import com.platojobs.life.core.model.ServiceItem
import com.platojobs.life.core.util.Formatters
import com.platojobs.life.databinding.ItemCouponMerchantBinding
import com.platojobs.life.databinding.ItemReviewBinding
import com.platojobs.life.databinding.ItemServiceBinding

class ServiceAdapter(
    private val onQuantityChange: (ServiceItem, Int) -> Unit
) : RecyclerView.Adapter<ServiceAdapter.VH>() {

    private var services: List<ServiceItem> = emptyList()
    private var quantities: Map<String, Int> = emptyMap()

    fun submit(services: List<ServiceItem>, quantities: Map<String, Int>) {
        this.services = services
        this.quantities = quantities
        notifyDataSetChanged()
    }

    override fun getItemCount(): Int = services.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH =
        VH(ItemServiceBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: VH, position: Int) {
        val service = services[position]
        val quantity = quantities[service.id] ?: 0
        holder.binding.tvName.text = service.name
        holder.binding.tvDesc.text = service.description
        holder.binding.tvPrice.text = Formatters.money(service.priceYuan)
        holder.binding.tvQty.text = quantity.toString()
        holder.binding.btnMinus.isEnabled = quantity > 0
        holder.binding.btnMinus.alpha = if (quantity > 0) 1f else 0.4f
        holder.binding.btnPlus.setOnClickListener { onQuantityChange(service, 1) }
        holder.binding.btnMinus.setOnClickListener { onQuantityChange(service, -1) }
    }

    class VH(val binding: ItemServiceBinding) : RecyclerView.ViewHolder(binding.root)
}

/** 商家详情页的本地评价列表。 */
class ReviewAdapter : ListAdapter<Review, ReviewAdapter.VH>(diff) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH =
        VH(ItemReviewBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: VH, position: Int) {
        holder.bind(getItem(position))
    }

    class VH(private val binding: ItemReviewBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(review: Review) {
            val context = binding.root.context
            binding.tvStars.text = "★★★★★".take(review.rating) +
                "☆☆☆☆☆".take(5 - review.rating)
            binding.tvContent.text = review.content.ifBlank {
                context.getString(R.string.review_only_rating)
            }
            binding.tvDate.text = Formatters.dateTime(review.createdAt)
        }
    }

    companion object {
        private val diff = object : DiffUtil.ItemCallback<Review>() {
            override fun areItemsTheSame(oldItem: Review, newItem: Review) =
                oldItem.orderId == newItem.orderId

            override fun areContentsTheSame(oldItem: Review, newItem: Review) =
                oldItem == newItem
        }
    }
}

data class CouponRow(val coupon: Coupon, val claimed: Boolean)

class MerchantCouponAdapter(
    private val onClaim: (Coupon) -> Unit
) : ListAdapter<CouponRow, MerchantCouponAdapter.VH>(diff) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH =
        VH(ItemCouponMerchantBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: VH, position: Int) {
        val row = getItem(position)
        holder.bind(row)
        holder.binding.btnClaim.setOnClickListener {
            if (!row.claimed) onClaim(row.coupon)
        }
    }

    class VH(val binding: ItemCouponMerchantBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(row: CouponRow) {
            val context = binding.root.context
            binding.tvAmount.text = context.getString(
                R.string.common_yuan,
                row.coupon.amountYuan.toString()
            )
            binding.tvThreshold.text = context.getString(
                R.string.merchant_coupon_threshold,
                row.coupon.thresholdYuan
            )
            binding.tvTitle.text = row.coupon.title
            binding.tvValid.text = context.getString(
                R.string.merchant_coupon_valid,
                Formatters.couponDate(row.coupon.expiresAt)
            )
            binding.btnClaim.text = context.getString(
                if (row.claimed) R.string.merchant_claimed else R.string.merchant_claim
            )
            binding.btnClaim.isEnabled = !row.claimed
            binding.btnClaim.alpha = if (row.claimed) 0.6f else 1f
            binding.tvAmount.setTextColor(
                ContextCompat.getColor(
                    context,
                    if (row.claimed) R.color.on_surface_muted else R.color.primary
                )
            )
        }
    }

    companion object {
        private val diff = object : DiffUtil.ItemCallback<CouponRow>() {
            override fun areItemsTheSame(oldItem: CouponRow, newItem: CouponRow) =
                oldItem.coupon.id == newItem.coupon.id

            override fun areContentsTheSame(oldItem: CouponRow, newItem: CouponRow) =
                oldItem == newItem
        }
    }
}
