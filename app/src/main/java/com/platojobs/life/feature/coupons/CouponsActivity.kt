package com.platojobs.life.feature.coupons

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
import com.platojobs.life.R
import com.platojobs.life.core.di.appContainer
import com.platojobs.life.core.ui.applySystemBarPadding
import com.platojobs.life.core.ui.viewModelFactory
import com.platojobs.life.databinding.ActivityCouponsBinding
import com.platojobs.life.feature.merchant.MerchantDetailActivity
import kotlinx.coroutines.launch

class CouponsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityCouponsBinding
    private val container by lazy { appContainer }

    private val viewModel: CouponsViewModel by viewModels {
        viewModelFactory { CouponsViewModel(container.couponRepository) }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        binding = ActivityCouponsBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.root.applySystemBarPadding(top = true)
        binding.toolbarInclude.toolbar.title = getString(R.string.coupons_title)
        binding.toolbarInclude.toolbar.setNavigationOnClickListener { finish() }

        val adapter = CouponsAdapter { coupon ->
            MerchantDetailActivity.start(this, coupon.merchantId)
        }
        binding.rvCoupons.apply {
            layoutManager = LinearLayoutManager(this@CouponsActivity)
            this.adapter = adapter
        }
        binding.emptyState.emptyTitle.setText(R.string.coupons_empty)
        binding.emptyState.emptyHint.text = getString(R.string.coupons_empty_hint)
        binding.emptyState.emptyHint.isVisible = true

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.coupons.collect { coupons ->
                    adapter.submitList(coupons)
                    binding.emptyState.root.isVisible = coupons.isEmpty()
                }
            }
        }
    }

    companion object {
        fun start(context: Context) {
            context.startActivity(Intent(context, CouponsActivity::class.java))
        }
    }
}
