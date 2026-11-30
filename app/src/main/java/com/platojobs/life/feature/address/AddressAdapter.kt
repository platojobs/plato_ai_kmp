package com.platojobs.life.feature.address

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.platojobs.life.core.model.Address
import com.platojobs.life.databinding.ItemAddressBinding

class AddressAdapter(
    private val onEdit: (Address) -> Unit,
    private val onDelete: (Address) -> Unit
) : ListAdapter<Address, AddressAdapter.VH>(diff) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH =
        VH(ItemAddressBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: VH, position: Int) {
        val address = getItem(position)
        holder.bind(address)
        holder.binding.btnEdit.setOnClickListener { onEdit(address) }
        holder.binding.btnDelete.setOnClickListener { onDelete(address) }
    }

    class VH(val binding: ItemAddressBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(address: Address) {
            binding.tvName.text = address.name
            binding.tvPhone.text = address.phone
            binding.tvAddress.text = "${address.region} ${address.detail}"
            binding.tvDefault.isVisible = address.isDefault
        }
    }

    companion object {
        private val diff = object : DiffUtil.ItemCallback<Address>() {
            override fun areItemsTheSame(oldItem: Address, newItem: Address) = oldItem.id == newItem.id
            override fun areContentsTheSame(oldItem: Address, newItem: Address) = oldItem == newItem
        }
    }
}
