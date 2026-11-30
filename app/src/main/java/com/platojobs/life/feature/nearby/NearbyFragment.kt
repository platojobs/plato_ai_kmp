package com.platojobs.life.feature.nearby

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.widget.PopupMenu
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.chip.Chip
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.platojobs.life.R
import com.platojobs.life.core.di.appContainer
import com.platojobs.life.core.permission.PermissionUtils
import com.platojobs.life.core.ui.BaseFragment
import com.platojobs.life.core.ui.adapter.MerchantAdapter
import com.platojobs.life.core.ui.setVisible
import com.platojobs.life.core.ui.toast
import com.platojobs.life.core.ui.viewModelFactory
import com.platojobs.life.databinding.FragmentNearbyBinding
import com.platojobs.life.feature.merchant.MerchantDetailActivity
import kotlinx.coroutines.launch

class NearbyFragment : BaseFragment<FragmentNearbyBinding>() {

    private val container by lazy { requireContext().appContainer }

    private val viewModel: NearbyViewModel by viewModels {
        viewModelFactory {
            NearbyViewModel(
                container.seedRepository,
                container.merchantRepository,
                container.locationProvider
            )
        }
    }

    private lateinit var merchantAdapter: MerchantAdapter
    private var lastChipSignature: String? = null

    private val locationLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val granted = result.values.any { it }
        if (granted) {
            viewModel.onPermissionGranted()
        } else {
            viewModel.onPermissionDenied()
            toast(getString(R.string.nearby_permission_denied))
        }
    }

    override fun inflateBinding(inflater: LayoutInflater, container: ViewGroup?): FragmentNearbyBinding =
        FragmentNearbyBinding.inflate(inflater, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        merchantAdapter = MerchantAdapter(
            onClick = { merchant -> MerchantDetailActivity.start(requireContext(), merchant.id) },
            onFavoriteClick = { merchant ->
                viewLifecycleOwner.lifecycleScope.launch {
                    container.merchantRepository.toggleFavorite(merchant.id, !merchant.favorite)
                }
            }
        )
        binding.rvNearby.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = merchantAdapter
        }
        binding.swipeRefresh.setOnRefreshListener { viewModel.refresh() }
        binding.btnSort.setOnClickListener { showSortMenu() }
        binding.btnLocation.setOnClickListener { handleLocationClick() }
        binding.emptyState.emptyAction.setOnClickListener {
            binding.btnLocation.performClick()
        }
        collectState()
    }

    override fun onResume() {
        super.onResume()
        viewModel.updatePermission(PermissionUtils.hasLocationPermission(requireContext()))
        if (PermissionUtils.hasLocationPermission(requireContext())) {
            viewModel.requestLocation()
        }
    }

    private fun collectState() {
        viewLifecycleOwner.lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.state.collect { state ->
                    merchantAdapter.submitList(state.merchants)
                    binding.tvCount.text = getString(R.string.nearby_count, state.merchants.size)
                    binding.swipeRefresh.isRefreshing = state.refreshing
                    binding.emptyState.root.isVisible = state.merchants.isEmpty()

                    val signature = state.categories.joinToString { it.name } + "|" + state.selectedCategory
                    if (signature != lastChipSignature) {
                        lastChipSignature = signature
                        rebuildChips(state)
                    }
                    renderLocation(state)
                    binding.btnSort.text = getString(
                        when (state.sort) {
                            NearbySort.DISTANCE -> R.string.nearby_sort_distance
                            NearbySort.RATING -> R.string.nearby_sort_rating
                            NearbySort.SALES -> R.string.nearby_sort_sales
                            NearbySort.DEFAULT -> R.string.nearby_sort_default
                        }
                    )
                }
            }
        }
    }

    private fun rebuildChips(state: NearbyUiState) {
        binding.chipGroup.removeAllViews()
        addChip(getString(R.string.common_all), null, state.selectedCategory == null)
        state.categories.forEach { category ->
            addChip(category.name, category.name, state.selectedCategory == category.name)
        }
    }

    private fun addChip(label: String, value: String?, checked: Boolean) {
        val chip = Chip(requireContext()).apply {
            text = label
            isCheckable = true
            isChecked = checked
            isCheckedIconVisible = false
            chipStrokeWidth = resources.displayMetrics.density
            chipStrokeColor = ContextCompat.getColorStateList(requireContext(), R.color.outline)
            setOnClickListener { viewModel.selectCategory(value) }
        }
        binding.chipGroup.addView(chip)
    }

    private fun renderLocation(state: NearbyUiState) {
        val (text, action, showAction) = when (state.locationStatus) {
            NearbyLocationStatus.NO_PERMISSION -> Triple(
                getString(R.string.nearby_location_off),
                getString(R.string.nearby_enable_location),
                true
            )
            NearbyLocationStatus.PERMISSION_DENIED -> Triple(
                getString(R.string.nearby_permission_denied),
                getString(R.string.nearby_go_settings),
                true
            )
            NearbyLocationStatus.LOCATING -> Triple(
                getString(R.string.common_loading),
                "",
                false
            )
            NearbyLocationStatus.ACTIVE -> Triple(
                getString(R.string.nearby_location_on, getString(R.string.nearby_current_position)),
                "",
                false
            )
            NearbyLocationStatus.UNAVAILABLE -> Triple(
                getString(R.string.nearby_location_off),
                getString(R.string.common_retry),
                true
            )
        }
        binding.tvLocationStatus.text = text
        binding.btnLocation.text = action
        binding.btnLocation.setVisible(showAction)
    }

    private fun handleLocationClick() {
        val context = requireContext()
        if (PermissionUtils.hasLocationPermission(context)) {
            viewModel.requestLocation()
            return
        }
        if (PermissionUtils.isPermanentlyDenied(requireActivity(), Manifest.permission.ACCESS_FINE_LOCATION)) {
            openAppSettings()
            return
        }
        MaterialAlertDialogBuilder(context)
            .setTitle(R.string.nearby_enable_location)
            .setMessage(R.string.nearby_permission_rationale)
            .setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.common_confirm) {
                _, _ -> locationLauncher.launch(PermissionUtils.locationPermissions())
            }
            .show()
    }

    private fun openAppSettings() {
        startActivity(
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", requireContext().packageName, null)
            }
        )
    }

    private fun showSortMenu() {
        PopupMenu(requireContext(), binding.btnSort).apply {
            menu.add(0, 0, 0, R.string.nearby_sort_default)
            menu.add(0, 1, 1, R.string.nearby_sort_distance)
            menu.add(0, 2, 2, R.string.nearby_sort_rating)
            menu.add(0, 3, 3, R.string.nearby_sort_sales)
            setOnMenuItemClickListener { item ->
                viewModel.selectSort(
                    when (item.itemId) {
                        1 -> NearbySort.DISTANCE
                        2 -> NearbySort.RATING
                        3 -> NearbySort.SALES
                        else -> NearbySort.DEFAULT
                    }
                )
                true
            }
            show()
        }
    }
}
