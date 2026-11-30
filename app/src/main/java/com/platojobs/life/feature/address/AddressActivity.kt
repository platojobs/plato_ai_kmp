package com.platojobs.life.feature.address

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.platojobs.life.R
import com.platojobs.life.core.di.appContainer
import com.platojobs.life.core.model.Address
import com.platojobs.life.core.ui.applySystemBarPadding
import com.platojobs.life.core.ui.toast
import com.platojobs.life.core.ui.viewModelFactory
import com.platojobs.life.databinding.ActivityAddressBinding
import com.platojobs.life.databinding.DialogAddressBinding
import kotlinx.coroutines.launch

class AddressActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAddressBinding
    private val container by lazy { appContainer }

    private val viewModel: AddressViewModel by viewModels {
        viewModelFactory { AddressViewModel(container.addressRepository) }
    }

    private lateinit var adapter: AddressAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        binding = ActivityAddressBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.root.applySystemBarPadding(top = true, bottom = true)
        binding.toolbarInclude.toolbar.title = getString(R.string.address_title)
        binding.toolbarInclude.toolbar.setNavigationOnClickListener { finish() }

        adapter = AddressAdapter(onEdit = { editAddress(it) }, onDelete = { confirmDelete(it) })
        binding.rvAddresses.apply {
            layoutManager = LinearLayoutManager(this@AddressActivity)
            adapter = this@AddressActivity.adapter
        }
        binding.emptyState.emptyTitle.setText(R.string.address_empty)
        binding.fabAdd.setOnClickListener { showAddressDialog(null) }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.addresses.collect { addresses ->
                    adapter.submitList(addresses)
                    binding.emptyState.root.isVisible = addresses.isEmpty()
                }
            }
        }
    }

    private fun editAddress(address: Address) = showAddressDialog(address)

    private fun confirmDelete(address: Address) {
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.address_delete_confirm)
            .setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.common_delete) { _, _ ->
                viewModel.delete(address.id)
                toast(getString(R.string.address_deleted))
            }
            .show()
    }

    private fun showAddressDialog(address: Address?) {
        val dialogBinding = DialogAddressBinding.inflate(layoutInflater)
        val isNew = address == null
        val hasNoAddress = viewModel.addresses.value.isEmpty()
        dialogBinding.etName.setText(address?.name.orEmpty())
        dialogBinding.etPhone.setText(address?.phone.orEmpty())
        dialogBinding.etRegion.setText(address?.region ?: "上海市 静安区")
        dialogBinding.etDetail.setText(address?.detail.orEmpty())
        dialogBinding.switchDefault.isChecked = address?.isDefault ?: hasNoAddress

        MaterialAlertDialogBuilder(this)
            .setTitle(if (isNew) R.string.address_add else R.string.address_edit_title)
            .setView(dialogBinding.root)
            .setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.common_save) { _, _ ->
                val name = dialogBinding.etName.text?.toString()?.trim().orEmpty()
                val phone = dialogBinding.etPhone.text?.toString()?.trim().orEmpty()
                val region = dialogBinding.etRegion.text?.toString()?.trim().orEmpty()
                val detail = dialogBinding.etDetail.text?.toString()?.trim().orEmpty()
                if (name.isEmpty() || phone.length < 7 || region.isEmpty() || detail.isEmpty()) {
                    toast(getString(R.string.address_incomplete))
                    return@setPositiveButton
                }
                viewModel.save(
                    Address(
                        id = address?.id ?: 0L,
                        name = name,
                        phone = phone,
                        region = region,
                        detail = detail,
                        isDefault = dialogBinding.switchDefault.isChecked
                    )
                )
                toast(getString(R.string.address_saved))
            }
            .show()
    }

    companion object {
        fun start(context: Context) {
            context.startActivity(Intent(context, AddressActivity::class.java))
        }
    }
}
