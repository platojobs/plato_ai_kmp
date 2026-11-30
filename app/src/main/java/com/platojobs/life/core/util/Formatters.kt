package com.platojobs.life.core.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object Formatters {

    private val dateTimeFormat = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.CHINA)
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.CHINA)
    private val couponFormat = SimpleDateFormat("yyyy.MM.dd", Locale.CHINA)

    fun dateTime(epochMillis: Long): String = dateTimeFormat.format(Date(epochMillis))

    fun date(epochMillis: Long): String = dateFormat.format(Date(epochMillis))

    fun couponDate(epochMillis: Long): String = couponFormat.format(Date(epochMillis))

    fun money(yuan: Int): String = "¥$yuan"

    fun money(yuan: Double): String = String.format(Locale.CHINA, "¥%.2f", yuan)

    /** 首页/消息列表的相对时间：刚刚 / x 分钟前 / x 小时前 / x 天前 / 日期。 */
    fun relativeTime(epochMillis: Long, now: Long = System.currentTimeMillis()): String {
        val delta = now - epochMillis
        return when {
            delta < 60_000L -> "刚刚"
            delta < 3_600_000L -> "${delta / 60_000L} 分钟前"
            delta < 86_400_000L -> "${delta / 3_600_000L} 小时前"
            delta < 7 * 86_400_000L -> "${delta / 86_400_000L} 天前"
            else -> date(epochMillis)
        }
    }
}
