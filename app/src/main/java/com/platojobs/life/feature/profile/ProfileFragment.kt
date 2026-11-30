package com.platojobs.life.feature.profile

import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.FrameLayout
import androidx.core.view.isVisible
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.platojobs.life.MainActivity
import com.platojobs.life.R
import com.platojobs.life.core.di.appContainer
import com.platojobs.life.core.ui.BaseFragment
import com.platojobs.life.core.ui.dp
import com.platojobs.life.core.ui.toast
import com.platojobs.life.core.ui.viewModelFactory
import com.platojobs.life.databinding.FragmentProfileBinding
import com.platojobs.life.feature.address.AddressActivity
import com.platojobs.life.feature.coupons.CouponsActivity
import com.platojobs.life.feature.favorites.FavoritesActivity
import com.platojobs.life.feature.settings.SettingsActivity
import kotlinx.coroutines.launch

class ProfileFragment : BaseFragment<FragmentProfileBinding>() {

    private val container by lazy { requireContext().appContainer }

    private val viewModel: ProfileViewModel by viewModels {
        viewModelFactory {
            ProfileViewModel(
                container.profileRepository,
                container.merchantRepository,
                container.couponRepository,
                container.addressRepository,
                container.orderRepository
            )
        }
    }

    private var currentNickname = ""

    override fun inflateBinding(inflater: LayoutInflater, container: ViewGroup?): FragmentProfileBinding =
        FragmentProfileBinding.inflate(inflater, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupMenuRows()
        binding.btnEditName.setOnClickListener { showEditNicknameDialog() }
        binding.statFavorites.setOnClickListener { FavoritesActivity.start(requireContext()) }
        binding.statCoupons.setOnClickListener { CouponsActivity.start(requireContext()) }
        binding.statAddresses.setOnClickListener { AddressActivity.start(requireContext()) }
        collectState()
    }

    private fun setupMenuRows() {
        binding.rowOrders.ivIcon.setImageResource(R.drawable.ic_order)
        binding.rowOrders.tvTitle.setText(R.string.profile_menu_orders)
        binding.rowOrders.root.setOnClickListener {
            (activity as? MainActivity)?.switchTab(R.id.tab_orders)
        }

        binding.rowFavorites.ivIcon.setImageResource(R.drawable.ic_heart_outline)
        binding.rowFavorites.tvTitle.setText(R.string.profile_menu_favorites)
        binding.rowFavorites.root.setOnClickListener { FavoritesActivity.start(requireContext()) }

        binding.rowCoupons.ivIcon.setImageResource(R.drawable.ic_coupon)
        binding.rowCoupons.tvTitle.setText(R.string.profile_menu_coupons)
        binding.rowCoupons.root.setOnClickListener { CouponsActivity.start(requireContext()) }

        binding.rowAddresses.ivIcon.setImageResource(R.drawable.ic_nearby)
        binding.rowAddresses.tvTitle.setText(R.string.profile_menu_address)
        binding.rowAddresses.root.setOnClickListener { AddressActivity.start(requireContext()) }

        binding.rowPrivacy.ivIcon.setImageResource(R.drawable.ic_shield)
        binding.rowPrivacy.tvTitle.setText(R.string.profile_menu_privacy)
        binding.rowPrivacy.root.setOnClickListener { SettingsActivity.start(requireContext()) }

        binding.rowSettings.ivIcon.setImageResource(R.drawable.ic_settings)
        binding.rowSettings.tvTitle.setText(R.string.profile_menu_settings)
        binding.rowSettings.root.setOnClickListener { SettingsActivity.start(requireContext()) }

        binding.rowAbout.ivIcon.setImageResource(R.drawable.ic_info)
        binding.rowAbout.tvTitle.setText(R.string.profile_menu_about)
        binding.rowAbout.root.setOnClickListener { showAboutDialog() }
    }

    private fun collectState() {
        viewLifecycleOwner.lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.state.collect { state ->
                    currentNickname = state.nickname
                    binding.tvNickname.text = state.nickname
                    binding.tvAvatar.text = state.nickname.take(1)
                    binding.tvSavings.text = getString(
                        R.string.profile_summary,
                        state.doneOrderCount,
                        state.favoriteCount
                    )
                    binding.tvStatFavorites.text = state.favoriteCount.toString()
                    binding.tvStatCoupons.text = state.couponCount.toString()
                    binding.tvStatAddresses.text = state.addressCount.toString()

                    setRowValue(binding.rowFavorites, state.favoriteCount)
                    setRowValue(binding.rowCoupons, state.couponCount)
                    setRowValue(binding.rowAddresses, state.addressCount)
                }
            }
        }
    }

    private fun setRowValue(
        row: com.platojobs.life.databinding.ItemMenuRowBinding,
        value: Int
    ) {
        row.tvValue.isVisible = value > 0
        row.tvValue.text = value.toString()
    }

    private fun showEditNicknameDialog() {
        val ctx = requireContext()
        val input = EditText(ctx).apply {
            setText(currentNickname)
            setSelection(currentNickname.length)
            setSingleLine(true)
            hint = getString(R.string.profile_nickname_hint)
            setPadding(ctx.dp(14f), ctx.dp(12f), ctx.dp(14f), ctx.dp(12f))
            background = ctx.getDrawable(R.drawable.bg_edit_text)
        }
        val wrapper = FrameLayout(ctx).apply {
            setPadding(ctx.dp(24f), ctx.dp(8f), ctx.dp(24f), 0)
            addView(
                input,
                FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ctx.dp(48f)
                ).apply { gravity = Gravity.CENTER_VERTICAL }
            )
        }
        MaterialAlertDialogBuilder(ctx)
            .setTitle(R.string.profile_edit_name)
            .setView(wrapper)
            .setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.common_save) { _, _ ->
                val value = input.text?.toString().orEmpty()
                if (value.isNotBlank()) {
                    viewModel.updateNickname(value)
                    toast(getString(R.string.profile_nickname_saved))
                }
            }
            .show()
    }

    private fun showAboutDialog() {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.profile_about_title)
            .setMessage(R.string.profile_about_content)
            .setPositiveButton(R.string.common_confirm, null)
            .show()
    }
}
