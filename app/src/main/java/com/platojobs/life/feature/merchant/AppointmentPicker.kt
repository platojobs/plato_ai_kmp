package com.platojobs.life.feature.merchant

import android.app.AlertDialog
import android.view.View
import android.view.ViewGroup
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.platojobs.life.R
import com.platojobs.life.core.ui.toast
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

/** 某一天可选的到店时段。 */
data class AppointmentDay(val label: String, val slots: List<AppointmentSlot>)

data class AppointmentSlot(val at: Long, val label: String)

/**
 * 到店预约时段：按商家营业时间每 30 分钟生成，支持跨天营业（如 17:00 - 03:00）。
 * 今天只保留至少 30 分钟后的时段，最多展示未来 7 天。
 */
object AppointmentPicker {

    private const val STEP_MINUTES = 30
    private const val LEAD_MINUTES = 30L
    private const val MAX_DAYS = 7

    private val rangePattern = Regex("""(\d{1,2}):(\d{2})\s*[-~至]\s*(\d{1,2}):(\d{2})""")
    private val dayFormat = DateTimeFormatter.ofPattern("M月d日 EEE", Locale.CHINA)
    private val timeFormat = DateTimeFormatter.ofPattern("HH:mm", Locale.CHINA)

    fun buildDays(businessHours: String, now: Long = System.currentTimeMillis()): List<AppointmentDay> {
        val (openMinute, closeMinute) = parseRange(businessHours) ?: return emptyList()
        val zone = ZoneId.systemDefault()
        val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
        return (0 until MAX_DAYS).mapNotNull { offset ->
            val date = today.plusDays(offset.toLong())
            val dayStart = date.atStartOfDay(zone).toInstant().toEpochMilli()
            val slots = generateSequence(openMinute) { it + STEP_MINUTES }
                .takeWhile { it + STEP_MINUTES <= closeMinute }
                .mapNotNull { minuteOfDay ->
                    val at = dayStart + minuteOfDay * 60_000L
                    if (at < now + LEAD_MINUTES * 60_000L) return@mapNotNull null
                    val time = LocalTime.of((minuteOfDay / 60) % 24, minuteOfDay % 60)
                    AppointmentSlot(at, time.format(timeFormat))
                }
                .toList()
            if (slots.isEmpty()) null else AppointmentDay(labelFor(date, today), slots)
        }
    }

    fun show(
        activity: AppCompatActivity,
        businessHours: String,
        selectedAt: Long,
        onSelected: (Long) -> Unit
    ) {
        val days = buildDays(businessHours)
        if (days.isEmpty()) {
            activity.toast(activity.getString(R.string.appointment_empty_hint))
            return
        }

        val context = activity
        val onSurface = ContextCompat.getColor(context, R.color.on_surface)
        val muted = ContextCompat.getColor(context, R.color.on_surface_variant)
        var asap = selectedAt <= 0L
        var pendingAt = selectedAt
        var currentDay: AppointmentDay? = null

        fun dp(value: Int): Int = (value * activity.resources.displayMetrics.density).toInt()

        val content = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(4), dp(20), dp(4))
        }
        content.addView(
            TextView(context).apply {
                text = context.getString(R.string.appointment_hours_hint, businessHours)
                setTextColor(muted)
                textSize = 12f
                setPadding(0, dp(2), 0, dp(10))
            }
        )

        val modeGroup = RadioGroup(context).apply {
            orientation = LinearLayout.HORIZONTAL
        }
        val rbAsap = RadioButton(context).apply {
            id = View.generateViewId()
            text = context.getString(R.string.appointment_asap)
            setTextColor(onSurface)
            isChecked = asap
            layoutParams = RadioGroup.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        val rbSlot = RadioButton(context).apply {
            id = View.generateViewId()
            text = context.getString(R.string.appointment_specific)
            setTextColor(onSurface)
            isChecked = !asap
            layoutParams = RadioGroup.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        modeGroup.addView(rbAsap)
        modeGroup.addView(rbSlot)
        content.addView(modeGroup)

        val sections = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(4), 0, 0)
            isVisible = !asap
        }

        val dayChips = ChipGroup(context).apply {
            isSingleSelection = true
            isSelectionRequired = true
        }
        sections.addView(
            HorizontalScrollView(context).apply {
                isHorizontalScrollBarEnabled = false
                addView(
                    dayChips,
                    ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                    )
                )
            },
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(8) }
        )

        val slotChips = ChipGroup(context).apply {
            isSingleSelection = true
            isSelectionRequired = true
            setPadding(0, dp(10), 0, dp(4))
        }
        sections.addView(
            ScrollView(context).apply {
                addView(slotChips)
            },
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(220)
            )
        )
        content.addView(sections)

        fun makeChip(label: String): Chip = Chip(context).apply {
            id = View.generateViewId()
            text = label
            isCheckable = true
            isClickable = true
            chipMinHeight = dp(36).toFloat()
            textSize = 13f
        }

        fun showDay(day: AppointmentDay, preserveSelection: Boolean) {
            currentDay = day
            slotChips.removeAllViews()
            day.slots.forEach { slot ->
                val chip = makeChip(slot.label).apply {
                    tag = slot
                    setOnClickListener {
                        pendingAt = slot.at
                        rbSlot.isChecked = true
                        asap = false
                        sections.isVisible = true
                    }
                }
                slotChips.addView(chip)
            }
            val matched = day.slots.firstOrNull { it.at == pendingAt }
            if (preserveSelection && matched != null) {
                slotChips.check(slotChips.getChildAt(day.slots.indexOf(matched)).id)
            } else {
                pendingAt = day.slots.first().at
                slotChips.check(slotChips.getChildAt(0).id)
            }
        }

        days.forEach { day ->
            val chip = makeChip(day.label).apply {
                tag = day
                setOnClickListener {
                    if (currentDay?.label == day.label) return@setOnClickListener
                    rbSlot.isChecked = true
                    asap = false
                    sections.isVisible = true
                    showDay(day, preserveSelection = false)
                }
            }
            dayChips.addView(chip)
        }

        val initialDay = days.firstOrNull { day -> day.slots.any { it.at == selectedAt } } ?: days.first()
        dayChips.check(dayChips.getChildAt(days.indexOf(initialDay)).id)
        showDay(initialDay, preserveSelection = selectedAt > 0L)

        modeGroup.setOnCheckedChangeListener { _, checkedId ->
            asap = checkedId == rbAsap.id
            sections.isVisible = !asap
            if (asap) pendingAt = 0L else if (pendingAt <= 0L) {
                showDay(currentDay ?: days.first(), preserveSelection = false)
            }
        }

        val dialog = MaterialAlertDialogBuilder(context)
            .setTitle(R.string.appointment_dialog_title)
            .setView(content)
            .setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.common_confirm, null)
            .create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                when {
                    asap -> {
                        dialog.dismiss()
                        onSelected(0L)
                    }
                    pendingAt > 0L -> {
                        dialog.dismiss()
                        onSelected(pendingAt)
                    }
                    else -> activity.toast(context.getString(R.string.appointment_required))
                }
            }
        }
        dialog.show()
    }

    /** 解析「HH:mm - HH:mm」，跨天营业时结束时间顺延到次日。 */
    private fun parseRange(businessHours: String): Pair<Int, Int>? {
        val match = rangePattern.find(businessHours) ?: return null
        val (openHour, openMinute, closeHour, closeMinute) = match.destructured
        val open = openHour.toInt() * 60 + openMinute.toInt()
        var close = closeHour.toInt() * 60 + closeMinute.toInt()
        if (close <= open) close += 24 * 60
        return if (close - open < STEP_MINUTES) null else open to close
    }

    private fun labelFor(date: LocalDate, today: LocalDate): String =
        when (ChronoUnit.DAYS.between(today, date).toInt()) {
            0 -> "今天"
            1 -> "明天"
            2 -> "后天"
            else -> date.format(dayFormat)
        }
}
