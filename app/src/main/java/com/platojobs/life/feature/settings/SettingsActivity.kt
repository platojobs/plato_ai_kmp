package com.platojobs.life.feature.settings

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatDelegate
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import coil.imageLoader
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.platojobs.life.BuildConfig
import com.platojobs.life.R
import com.platojobs.life.core.di.appContainer
import com.platojobs.life.core.permission.PermissionUtils
import com.platojobs.life.core.ui.applySystemBarPadding
import com.platojobs.life.core.ui.toast
import com.platojobs.life.databinding.ActivitySettingsBinding
import kotlinx.coroutines.launch

class SettingsActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySettingsBinding
    private val container by lazy { appContainer }
    private var themeMode = AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM

    private val notificationLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { updatePermissionRows() }

    private val locationLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { updatePermissionRows() }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        binding = ActivitySettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.root.applySystemBarPadding(top = true)
        binding.toolbarInclude.toolbar.title = getString(R.string.settings_title)
        binding.toolbarInclude.toolbar.setNavigationOnClickListener { finish() }

        setupRows()
        observeThemeMode()
        updatePermissionRows()
    }

    override fun onResume() {
        super.onResume()
        updatePermissionRows()
    }

    private fun setupRows() {
        binding.rowDarkMode.ivIcon.setImageResource(R.drawable.ic_dark_mode)
        binding.rowDarkMode.tvTitle.setText(R.string.settings_dark_mode)
        binding.rowDarkMode.tvValue.isVisible = true
        binding.rowDarkMode.ivArrow.isVisible = true
        binding.rowDarkMode.root.setOnClickListener { showThemeModeDialog() }

        binding.rowNotification.ivIcon.setImageResource(R.drawable.ic_notification)
        binding.rowNotification.tvTitle.setText(R.string.settings_notification)
        binding.rowNotification.tvValue.isVisible = true
        binding.rowNotification.root.setOnClickListener { handleNotificationPermission() }

        binding.rowLocation.ivIcon.setImageResource(R.drawable.ic_nearby)
        binding.rowLocation.tvTitle.setText(R.string.settings_location)
        binding.rowLocation.tvValue.isVisible = true
        binding.rowLocation.root.setOnClickListener { handleLocationPermission() }

        binding.rowPrivacy.ivIcon.setImageResource(R.drawable.ic_shield)
        binding.rowPrivacy.tvTitle.setText(R.string.settings_privacy)
        binding.rowPrivacy.root.setOnClickListener {
            PolicyActivity.start(this, PolicyActivity.TYPE_PRIVACY)
        }

        binding.rowTerms.ivIcon.setImageResource(R.drawable.ic_info)
        binding.rowTerms.tvTitle.setText(R.string.settings_terms)
        binding.rowTerms.root.setOnClickListener {
            PolicyActivity.start(this, PolicyActivity.TYPE_TERMS)
        }

        binding.rowCache.ivIcon.setImageResource(R.drawable.ic_delete)
        binding.rowCache.tvTitle.setText(R.string.settings_clear_cache)
        binding.rowCache.root.setOnClickListener { clearImageCache() }

        binding.rowVersion.ivIcon.setImageResource(R.drawable.ic_info)
        binding.rowVersion.tvTitle.setText(R.string.settings_version)
        binding.rowVersion.tvValue.text = BuildConfig.VERSION_NAME
        binding.rowVersion.tvValue.isVisible = true
        binding.rowVersion.ivArrow.isVisible = false
    }

    private fun observeThemeMode() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                container.profileRepository.themeMode.collect { mode ->
                    themeMode = mode
                    binding.rowDarkMode.tvValue.text =
                        getString(themeModeLabelRes(mode))
                }
            }
        }
    }

    private fun showThemeModeDialog() {
        val modes = intArrayOf(
            AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM,
            AppCompatDelegate.MODE_NIGHT_NO,
            AppCompatDelegate.MODE_NIGHT_YES
        )
        val labels = modes.map { getString(themeModeLabelRes(it)) }.toTypedArray()
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.settings_theme_dialog_title)
            .setSingleChoiceItems(labels, modes.indexOf(themeMode).coerceAtLeast(0)) { dialog, which ->
                dialog.dismiss()
                val selected = modes[which]
                if (selected != themeMode) {
                    lifecycleScope.launch {
                        container.profileRepository.setThemeMode(selected)
                        AppCompatDelegate.setDefaultNightMode(selected)
                    }
                }
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun themeModeLabelRes(mode: Int) = when (mode) {
        AppCompatDelegate.MODE_NIGHT_NO -> R.string.settings_theme_light
        AppCompatDelegate.MODE_NIGHT_YES -> R.string.settings_theme_dark
        else -> R.string.settings_theme_system
    }

    private fun updatePermissionRows() {
        val notification = PermissionUtils.hasNotificationPermission(this)
        binding.rowNotification.tvValue.text = getString(
            if (notification) R.string.settings_granted else R.string.settings_denied
        )
        val location = PermissionUtils.hasLocationPermission(this)
        binding.rowLocation.tvValue.text = getString(
            if (location) R.string.settings_granted else R.string.settings_denied
        )
    }

    private fun handleNotificationPermission() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            openNotificationSettings()
            return
        }
        if (PermissionUtils.hasNotificationPermission(this)) {
            openNotificationSettings()
        } else if (PermissionUtils.isPermanentlyDenied(this, Manifest.permission.POST_NOTIFICATIONS)) {
            openAppSettings()
        } else {
            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    private fun handleLocationPermission() {
        if (PermissionUtils.hasLocationPermission(this)) {
            openAppSettings()
        } else if (PermissionUtils.isPermanentlyDenied(this, Manifest.permission.ACCESS_FINE_LOCATION)) {
            openAppSettings()
        } else {
            locationLauncher.launch(PermissionUtils.locationPermissions())
        }
    }

    private fun clearImageCache() {
        lifecycleScope.launch {
            runCatching {
                imageLoader.diskCache?.clear()
                imageLoader.memoryCache?.clear()
            }
            toast(getString(R.string.settings_cache_cleared))
        }
    }

    private fun openNotificationSettings() {
        startActivity(
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
            }
        )
    }

    private fun openAppSettings() {
        startActivity(
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", packageName, null)
            }
        )
    }

    companion object {
        fun start(context: android.content.Context) {
            context.startActivity(Intent(context, SettingsActivity::class.java))
        }
    }
}
