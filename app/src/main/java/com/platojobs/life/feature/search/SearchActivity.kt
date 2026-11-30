package com.platojobs.life.feature.search

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.chip.Chip
import com.platojobs.life.R
import com.platojobs.life.core.di.appContainer
import com.platojobs.life.core.ui.adapter.MerchantAdapter
import com.platojobs.life.core.ui.applySystemBarPadding
import com.platojobs.life.core.ui.viewModelFactory
import com.platojobs.life.databinding.ActivitySearchBinding
import com.platojobs.life.feature.merchant.MerchantDetailActivity
import kotlinx.coroutines.launch

class SearchActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySearchBinding
    private val container by lazy { appContainer }

    private val viewModel: SearchViewModel by viewModels {
        viewModelFactory {
            SearchViewModel(
                container.merchantRepository,
                container.profileRepository,
                container.seedRepository
            )
        }
    }

    private lateinit var merchantAdapter: MerchantAdapter
    private var suppressTextWatcher = false

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        binding = ActivitySearchBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.root.applySystemBarPadding(top = true)

        merchantAdapter = MerchantAdapter(
            onClick = { merchant -> MerchantDetailActivity.start(this, merchant.id) },
            onFavoriteClick = { merchant ->
                lifecycleScope.launch {
                    container.merchantRepository.toggleFavorite(merchant.id, !merchant.favorite)
                }
            }
        )
        binding.rvResults.apply {
            layoutManager = LinearLayoutManager(this@SearchActivity)
            adapter = merchantAdapter
        }

        binding.btnBack.setOnClickListener { finish() }
        binding.btnSearch.setOnClickListener { submitSearch() }
        binding.btnClearHistory.setOnClickListener { viewModel.clearHistory() }
        binding.etSearch.setOnEditorActionListener { _, actionId, event ->
            val isSearch = actionId == EditorInfo.IME_ACTION_SEARCH ||
                (event?.keyCode == KeyEvent.KEYCODE_ENTER && event.action == KeyEvent.ACTION_DOWN)
            if (isSearch) submitSearch()
            isSearch
        }
        binding.etSearch.doAfterTextChanged { text ->
            if (!suppressTextWatcher) {
                viewModel.onQueryChanged(text?.toString().orEmpty())
            }
        }
        binding.emptyState.emptyTitle.setText(R.string.search_no_result)
        binding.emptyState.emptyHint.text = getString(R.string.search_no_result_hint)
        binding.emptyState.emptyHint.isVisible = true

        collectState()
        prefillQuery()
        binding.etSearch.post { showKeyboard() }
    }

    private fun prefillQuery() {
        val initial = intent.getStringExtra(EXTRA_QUERY)?.takeIf { it.isNotBlank() } ?: return
        suppressTextWatcher = true
        binding.etSearch.setText(initial)
        binding.etSearch.setSelection(initial.length)
        suppressTextWatcher = false
        viewModel.submit(initial)
    }

    private fun submitSearch() {
        val keyword = binding.etSearch.text?.toString().orEmpty()
        if (keyword.isBlank()) return
        hideKeyboard()
        viewModel.submit(keyword)
    }

    private fun collectState() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.state.collect { state ->
                    val hasQuery = state.query.isNotBlank()
                    binding.panelSuggest.isVisible = !hasQuery
                    binding.rvResults.isVisible = hasQuery
                    binding.emptyState.root.isVisible =
                        hasQuery && state.results.isEmpty() && !state.searching

                    merchantAdapter.submitList(state.results)
                    if (state.results.isNotEmpty()) {
                        binding.emptyState.root.isVisible = false
                    }

                    buildChips(binding.chipHistory, state.history) { keyword -> applyKeyword(keyword) }
                    buildChips(binding.chipHot, state.hotKeywords) { keyword -> applyKeyword(keyword) }
                    binding.btnClearHistory.isVisible = state.history.isNotEmpty()
                }
            }
        }
    }

    private fun buildChips(
        chipGroup: com.google.android.material.chip.ChipGroup,
        values: List<String>,
        onClick: (String) -> Unit
    ) {
        if (chipGroup.childCount == values.size && chipGroup.tag == values) return
        chipGroup.removeAllViews()
        chipGroup.tag = values
        values.forEach { value ->
            val chip = Chip(this).apply {
                text = value
                isCheckable = false
                isClickable = true
                setOnClickListener { onClick(value) }
            }
            chipGroup.addView(chip)
        }
    }

    private fun applyKeyword(keyword: String) {
        suppressTextWatcher = true
        binding.etSearch.setText(keyword)
        binding.etSearch.setSelection(keyword.length)
        suppressTextWatcher = false
        hideKeyboard()
        viewModel.submit(keyword)
    }

    private fun showKeyboard() {
        binding.etSearch.requestFocus()
        val manager = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
        manager.showSoftInput(binding.etSearch, InputMethodManager.SHOW_IMPLICIT)
    }

    private fun hideKeyboard() {
        val manager = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
        manager.hideSoftInputFromWindow(binding.etSearch.windowToken, 0)
    }

    companion object {
        private const val EXTRA_QUERY = "extra_query"

        fun start(context: Context, query: String?) {
            context.startActivity(
                Intent(context, SearchActivity::class.java).apply {
                    if (!query.isNullOrBlank()) putExtra(EXTRA_QUERY, query)
                }
            )
        }
    }
}
