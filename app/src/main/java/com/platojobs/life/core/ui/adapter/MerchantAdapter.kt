package com.platojobs.life.core.ui.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.platojobs.life.R
import com.platojobs.life.core.model.Merchant
import com.platojobs.life.core.ui.loadCover
import com.platojobs.life.databinding.ItemMerchantBinding
import com.platojobs.life.databinding.ItemTagBinding

/**
 * 商家列表通用适配器：首页、附近、收藏、搜索结果复用。
 */
class MerchantAdapter(
    private val onClick: (Merchant) -> Unit,
    private val onFavoriteClick: ((Merchant) -> Unit)? = null
) : ListAdapter<Merchant, MerchantAdapter.MerchantViewHolder>(DIFF) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MerchantViewHolder {
        val binding = ItemMerchantBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return MerchantViewHolder(binding)
    }

    override fun onBindViewHolder(holder: MerchantViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class MerchantViewHolder(
        private val binding: ItemMerchantBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(merchant: Merchant) {
            val context = binding.root.context
            binding.tvName.text = merchant.name
            binding.tvRating.text = merchant.ratingText
            binding.tvSales.text = context.getString(R.string.merchant_sales, merchant.monthlySales)
            binding.tvPerCapita.text = context.getString(R.string.merchant_per_capita, merchant.perCapita)
            binding.tvDistance.text = merchant.distanceText
            binding.tvCategory.text = merchant.categoryLabel
            binding.ivCover.loadCover(merchant.coverKey)

            binding.flowTags.removeAllViews()
            merchant.tags.take(3).forEach { tag ->
                val tagView = ItemTagBinding.inflate(
                    LayoutInflater.from(context), binding.flowTags, false
                ).root
                tagView.text = tag
                binding.flowTags.addView(tagView)
            }

            val favoriteColor = ContextCompat.getColor(
                context,
                if (merchant.favorite) R.color.primary else R.color.on_surface_muted
            )
            binding.ivFavorite.setImageResource(
                if (merchant.favorite) R.drawable.ic_heart else R.drawable.ic_heart_outline
            )
            binding.ivFavorite.setColorFilter(favoriteColor)
            binding.ivFavorite.setOnClickListener {
                onFavoriteClick?.invoke(merchant)
            }
            binding.ivFavorite.visibility =
                if (onFavoriteClick == null) android.view.View.GONE else android.view.View.VISIBLE

            binding.root.setOnClickListener { onClick(merchant) }
        }
    }

    companion object {
        private val DIFF = object : DiffUtil.ItemCallback<Merchant>() {
            override fun areItemsTheSame(oldItem: Merchant, newItem: Merchant): Boolean =
                oldItem.id == newItem.id

            override fun areContentsTheSame(oldItem: Merchant, newItem: Merchant): Boolean =
                oldItem == newItem
        }
    }
}
