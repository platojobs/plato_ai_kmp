package com.platojobs.life.feature.settings

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.webkit.WebView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.platojobs.life.R
import com.platojobs.life.core.ui.applySystemBarPadding
import com.platojobs.life.databinding.ActivityPolicyBinding

class PolicyActivity : AppCompatActivity() {

    private lateinit var binding: ActivityPolicyBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        binding = ActivityPolicyBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.root.applySystemBarPadding(top = true)
        binding.toolbarInclude.toolbar.setNavigationOnClickListener { finish() }

        val type = intent.getStringExtra(EXTRA_TYPE) ?: TYPE_PRIVACY
        val isPrivacy = type == TYPE_PRIVACY
        binding.toolbarInclude.toolbar.title = getString(
            if (isPrivacy) R.string.privacy_title else R.string.terms_title
        )

        binding.webView.apply {
            setBackgroundColor(ContextCompat.getColor(this@PolicyActivity, R.color.background))
            settings.apply {
                javaScriptEnabled = false
                allowFileAccess = true
                allowContentAccess = false
                domStorageEnabled = false
                textZoom = 100
            }
            loadUrl(
                "file:///android_asset/policy/" +
                    (if (isPrivacy) "privacy.html" else "terms.html")
            )
        }
    }

    override fun onDestroy() {
        binding.webView.loadUrl("about:blank")
        binding.webView.destroy()
        super.onDestroy()
    }

    companion object {
        const val TYPE_PRIVACY = "privacy"
        const val TYPE_TERMS = "terms"
        private const val EXTRA_TYPE = "extra_type"

        fun start(context: Context, type: String) {
            context.startActivity(
                Intent(context, PolicyActivity::class.java).putExtra(EXTRA_TYPE, type)
            )
        }
    }
}
