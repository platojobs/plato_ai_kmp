package com.platojobs.life.feature.review

import android.content.Context
import android.graphics.Typeface
import android.text.InputFilter
import android.view.Gravity
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.platojobs.life.R
import com.platojobs.life.core.data.ReviewRepository
import com.platojobs.life.core.ui.dp

/**
 * 订单评价弹窗：五星评分 + 选填文字，订单列表与订单详情共用。
 */
object ReviewDialog {

    fun show(
        context: Context,
        merchantName: String,
        onSubmit: (rating: Int, content: String) -> Unit
    ) {
        var rating = ReviewRepository.MAX_RATING
        val starColor = ContextCompat.getColor(context, R.color.star)
        val idleColor = ContextCompat.getColor(context, R.color.on_surface_muted)
        val onSurface = ContextCompat.getColor(context, R.color.on_surface)
        val muted = ContextCompat.getColor(context, R.color.on_surface_variant)

        val stars = mutableListOf<TextView>()
        val starRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        repeat(ReviewRepository.MAX_RATING) { index ->
            val star = TextView(context).apply {
                text = "★"
                textSize = 32f
                setPadding(context.dp(6f), 0, context.dp(6f), 0)
                setTextColor(starColor)
                setOnClickListener {
                    rating = index + 1
                    stars.forEachIndexed { i, view ->
                        view.setTextColor(if (i < rating) starColor else idleColor)
                    }
                }
            }
            stars.add(star)
            starRow.addView(star)
        }

        val content = EditText(context).apply {
            hint = context.getString(R.string.review_content_hint)
            gravity = Gravity.TOP
            minLines = 3
            maxLines = 4
            filters = arrayOf(InputFilter.LengthFilter(ReviewRepository.MAX_CONTENT_LENGTH))
            background = ContextCompat.getDrawable(context, R.drawable.bg_edit_text)
            setPadding(context.dp(12f), context.dp(10f), context.dp(12f), context.dp(10f))
        }

        val wrapper = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(context.dp(20f), 0, context.dp(20f), 0)
        }
        wrapper.addView(
            TextView(context).apply {
                text = context.getString(R.string.review_rating_hint)
                setTextColor(muted)
                textSize = 13f
            }
        )
        wrapper.addView(
            starRow,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = context.dp(4f) }
        )
        wrapper.addView(
            TextView(context).apply {
                text = context.getString(R.string.review_content_label)
                setTextColor(onSurface)
                textSize = 13f
                setTypeface(typeface, Typeface.BOLD)
                setPadding(0, context.dp(12f), 0, context.dp(6f))
            }
        )
        wrapper.addView(
            content,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        )
        wrapper.addView(
            TextView(context).apply {
                text = context.getString(
                    R.string.review_content_tip,
                    ReviewRepository.MAX_CONTENT_LENGTH
                )
                setTextColor(muted)
                textSize = 11f
                setPadding(0, context.dp(6f), 0, 0)
            }
        )

        MaterialAlertDialogBuilder(context)
            .setTitle(context.getString(R.string.review_title, merchantName))
            .setView(wrapper)
            .setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.review_submit) { _, _ ->
                onSubmit(rating, content.text?.toString().orEmpty())
            }
            .show()
    }
}
