package com.platojobs.life

import android.os.Bundle
import android.view.View
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.Lifecycle
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import com.platojobs.life.core.di.appContainer
import com.platojobs.life.core.ui.applySystemBarPadding
import com.platojobs.life.core.ui.toast
import com.platojobs.life.databinding.ActivityMainBinding
import com.platojobs.life.feature.home.HomeFragment
import com.platojobs.life.feature.messages.MessagesFragment
import com.platojobs.life.feature.nearby.NearbyFragment
import com.platojobs.life.feature.orders.OrdersFragment
import com.platojobs.life.feature.profile.ProfileFragment
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val container by lazy { appContainer }
    private var privacyDialogShown = false

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.root.applySystemBarPadding(top = true, bottom = true)

        binding.bottomNav.setOnItemSelectedListener { item ->
            showTab(item.itemId)
            true
        }
        if (savedInstanceState == null) {
            binding.bottomNav.selectedItemId = R.id.tab_home
        } else {
            showTab(binding.bottomNav.selectedItemId)
        }

        observeUnreadCount()
        observeNetwork()
        checkPrivacyConsent()
    }

    fun switchTab(itemId: Int) {
        binding.bottomNav.selectedItemId = itemId
    }

    private fun showTab(itemId: Int) {
        val tag = when (itemId) {
            R.id.tab_nearby -> TAG_NEARBY
            R.id.tab_orders -> TAG_ORDERS
            R.id.tab_messages -> TAG_MESSAGES
            R.id.tab_profile -> TAG_PROFILE
            else -> TAG_HOME
        }
        val fragmentManager = supportFragmentManager
        val transaction = fragmentManager.beginTransaction()
        fragmentManager.fragments.forEach { fragment ->
            if (fragment.tag != tag && !fragment.isHidden) transaction.hide(fragment)
        }
        val existing = fragmentManager.findFragmentByTag(tag)
        if (existing == null) {
            transaction.add(R.id.fragment_container, createFragment(tag), tag)
        } else {
            transaction.show(existing)
        }
        transaction.commit()
    }

    private fun createFragment(tag: String) = when (tag) {
        TAG_NEARBY -> NearbyFragment()
        TAG_ORDERS -> OrdersFragment()
        TAG_MESSAGES -> MessagesFragment()
        TAG_PROFILE -> ProfileFragment()
        else -> HomeFragment()
    }

    private fun observeUnreadCount() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                container.messageRepository.observeUnreadCount().collect { count ->
                    val badge = binding.bottomNav.getOrCreateBadge(R.id.tab_messages)
                    badge.isVisible = count > 0
                    badge.number = count
                    badge.backgroundColor = ContextCompat.getColor(this@MainActivity, R.color.error)
                }
            }
        }
    }

    private fun observeNetwork() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                container.networkMonitor.isOnline.drop(1).collect { online ->
                    val message = getString(
                        if (online) R.string.network_online else R.string.network_offline
                    )
                    Snackbar.make(binding.root, message, Snackbar.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun checkPrivacyConsent() {
        lifecycleScope.launch {
            val accepted = container.profileRepository.privacyAccepted.first()
            if (!accepted && !privacyDialogShown) {
                showPrivacyDialog()
            }
        }
    }

    private fun showPrivacyDialog() {
        privacyDialogShown = true
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.privacy_dialog_title)
            .setMessage(R.string.privacy_dialog_content)
            .setCancelable(false)
            .setPositiveButton(R.string.privacy_agree) { _, _ ->
                lifecycleScope.launch {
                    container.profileRepository.acceptPrivacy()
                    container.seedRepository.ensureSeeded(forceRefresh = true)
                    toast(getString(R.string.privacy_agree))
                }
            }
            .setNegativeButton(R.string.privacy_disagree) { _, _ ->
                toast(getString(R.string.privacy_disagree_toast))
            }
            .show()
    }

    companion object {
        private const val TAG_HOME = "tab_home"
        private const val TAG_NEARBY = "tab_nearby"
        private const val TAG_ORDERS = "tab_orders"
        private const val TAG_MESSAGES = "tab_messages"
        private const val TAG_PROFILE = "tab_profile"
    }
}
