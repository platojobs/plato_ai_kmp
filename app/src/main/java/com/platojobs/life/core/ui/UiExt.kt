package com.platojobs.life.core.ui

import android.content.Context
import android.view.View
import android.widget.ImageView
import android.widget.Toast
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.RecyclerView
import coil.load
import com.platojobs.life.R

fun View.setVisible(visible: Boolean) {
    visibility = if (visible) View.VISIBLE else View.GONE
}

fun View.setGone(gone: Boolean) = setVisible(!gone)

fun Context.dp(value: Float): Int = (value * resources.displayMetrics.density).toInt()

fun Fragment.toast(message: CharSequence?) {
    if (!message.isNullOrBlank()) {
        Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show()
    }
}

fun Context.toast(message: CharSequence?) {
    if (!message.isNullOrBlank()) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }
}

/**
 * 使用 Coil 加载本地封面图；资源缺失时回退占位图，避免列表出现空白块。
 */
fun ImageView.loadCover(coverKey: String) {
    val resId = context.resources.getIdentifier(coverKey, "drawable", context.packageName)
    load(if (resId != 0) resId else R.drawable.ic_image_placeholder) {
        crossfade(180)
        placeholder(R.drawable.bg_skeleton)
        error(R.drawable.ic_image_placeholder)
    }
}

/**
 * 边到边显示下，为根布局补充系统栏内边距（含刘海区域）。
 */
fun View.applySystemBarPadding(top: Boolean = true, bottom: Boolean = false) {
    val initialTop = paddingTop
    val initialBottom = paddingBottom
    ViewCompat.setOnApplyWindowInsetsListener(this) { view, insets ->
        val bars = insets.getInsets(
            WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
        )
        view.updatePadding(
            top = initialTop + if (top) bars.top else 0,
            bottom = initialBottom + if (bottom) bars.bottom else 0
        )
        insets
    }
    ViewCompat.requestApplyInsets(this)
}

/**
 * 通用 RecyclerView 间距，避免为每个列表单独写 ItemDecoration。
 */
class SpacingItemDecoration(
    private val vertical: Int = 0,
    private val horizontal: Int = 0
) : RecyclerView.ItemDecoration() {
    override fun getItemOffsets(
        outRect: android.graphics.Rect,
        view: View,
        parent: RecyclerView,
        state: RecyclerView.State
    ) {
        outRect.left = horizontal
        outRect.right = horizontal
        outRect.top = vertical
        outRect.bottom = vertical
    }
}
