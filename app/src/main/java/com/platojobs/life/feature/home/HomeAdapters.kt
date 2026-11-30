package com.platojobs.life.feature.home

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.platojobs.life.R
import com.platojobs.life.core.model.Banner
import com.platojobs.life.core.model.Category
import com.platojobs.life.core.ui.loadCover
import com.platojobs.life.databinding.ItemBannerBinding
import com.platojobs.life.databinding.ItemCategoryBinding
import com.platojobs.life.databinding.ItemFlashDealBinding
import java.util.Locale

class BannerAdapter(
    private val onClick: (Banner) -> Unit
) : ListAdapter<Banner, BannerAdapter.VH>(diff) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH =
        VH(ItemBannerBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: VH, position: Int) {
        val item = getItem(position)
        holder.bind(item)
        holder.binding.root.setOnClickListener { onClick(item) }
    }

    class VH(val binding: ItemBannerBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(item: Banner) {
            binding.tvTag.text = item.tag
            binding.tvTitle.text = item.title
            binding.tvSubtitle.text = item.subtitle
            binding.tvEmoji.text = item.emoji
            binding.root.setBackgroundResource(
                when (item.style) {
                    "green" -> R.drawable.bg_banner_green
                    "blue" -> R.drawable.bg_banner_blue
                    else -> R.drawable.bg_banner_orange
                }
            )
        }
    }

    companion object {
        private val diff = object : DiffUtil.ItemCallback<Banner>() {
            override fun areItemsTheSame(oldItem: Banner, newItem: Banner) = oldItem.id == newItem.id
            override fun areContentsTheSame(oldItem: Banner, newItem: Banner) = oldItem == newItem
        }
    }
}

class CategoryAdapter(
    private val onClick: (Category) -> Unit
) : ListAdapter<Category, CategoryAdapter.VH>(diff) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH =
        VH(ItemCategoryBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: VH, position: Int) {
        val item = getItem(position)
        holder.binding.tvEmoji.text = item.emoji
        holder.binding.tvName.text = item.name
        holder.binding.iconContainer.setBackgroundResource(
            when (item.background) {
                "green" -> R.drawable.bg_circle_green
                "blue" -> R.drawable.bg_circle_blue
                "pink" -> R.drawable.bg_circle_pink
                "purple" -> R.drawable.bg_circle_purple
                else -> R.drawable.bg_circle_orange
            }
        )
        holder.binding.root.setOnClickListener { onClick(item) }
    }

    class VH(val binding: ItemCategoryBinding) : RecyclerView.ViewHolder(binding.root)

    companion object {
        private val diff = object : DiffUtil.ItemCallback<Category>() {
            override fun areItemsTheSame(oldItem: Category, newItem: Category) = oldItem.id == newItem.id
            override fun areContentsTheSame(oldItem: Category, newItem: Category) = oldItem == newItem
        }
    }
}

class FlashDealAdapter(
    private val onClick: (FlashDealCard) -> Unit
) : ListAdapter<FlashDealCard, FlashDealAdapter.VH>(diff) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH =
        VH(ItemFlashDealBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: VH, position: Int) {
        val item = getItem(position)
        holder.bind(item)
        holder.binding.root.setOnClickListener { onClick(item) }
    }

    class VH(val binding: ItemFlashDealBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(item: FlashDealCard) {
            val context = binding.root.context
            binding.tvTitle.text = item.deal.title
            binding.tvTag.text = item.deal.tag
            binding.tvPrice.text = context.getString(R.string.common_yuan, item.deal.priceYuan.toString())
            binding.tvOrigin.text = String.format(
                Locale.CHINA,
                "¥%d",
                item.deal.originalYuan
            )
            binding.tvOrigin.paintFlags =
                binding.tvOrigin.paintFlags or android.graphics.Paint.STRIKE_THRU_TEXT_FLAG
            binding.ivCover.loadCover(item.merchant.coverKey)
            binding.tvPrice.setTextColor(ContextCompat.getColor(context, R.color.primary))
        }
    }

    companion object {
        private val diff = object : DiffUtil.ItemCallback<FlashDealCard>() {
            override fun areItemsTheSame(oldItem: FlashDealCard, newItem: FlashDealCard) =
                oldItem.deal.merchantId == newItem.deal.merchantId

            override fun areContentsTheSame(oldItem: FlashDealCard, newItem: FlashDealCard) =
                oldItem == newItem
        }
    }
}
