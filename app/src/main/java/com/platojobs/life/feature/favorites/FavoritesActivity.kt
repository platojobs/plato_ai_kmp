package com.platojobs.life.feature.favorites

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
import com.platojobs.life.core.ui.adapter.MerchantAdapter
import com.platojobs.life.core.ui.applySystemBarPadding
import com.platojobs.life.core.ui.viewModelFactory
import com.platojobs.life.databinding.ActivityFavoritesBinding
import com.platojobs.life.feature.merchant.MerchantDetailActivity
import kotlinx.coroutines.launch

class FavoritesActivity : AppCompatActivity() {

    private lateinit var binding: ActivityFavoritesBinding
    private val container by lazy { appContainer }

    private val viewModel: FavoritesViewModel by viewModels {
        viewModelFactory { FavoritesViewModel(container.merchantRepository) }
    }

    private lateinit var adapter: MerchantAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        binding = ActivityFavoritesBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.root.applySystemBarPadding(top = true)
        binding.toolbarInclude.toolbar.title = getString(R.string.favorites_title)
        binding.toolbarInclude.toolbar.setNavigationOnClickListener { finish() }

        adapter = MerchantAdapter(
            onClick = { merchant -> MerchantDetailActivity.start(this, merchant.id) },
            onFavoriteClick = { merchant ->
                lifecycleScope.launch {
                    container.merchantRepository.toggleFavorite(merchant.id, !merchant.favorite)
                }
            }
        )
        binding.rvFavorites.apply {
            layoutManager = LinearLayoutManager(this@FavoritesActivity)
            adapter = this@FavoritesActivity.adapter
        }
        binding.emptyState.emptyTitle.setText(R.string.favorites_empty)
        binding.emptyState.emptyHint.text = getString(R.string.favorites_empty_hint)
        binding.emptyState.emptyHint.isVisible = true

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.favorites.collect { favorites ->
                    adapter.submitList(favorites)
                    binding.emptyState.root.isVisible = favorites.isEmpty()
                }
            }
        }
    }

    companion object {
        fun start(context: Context) {
            context.startActivity(Intent(context, FavoritesActivity::class.java))
        }
    }
}
