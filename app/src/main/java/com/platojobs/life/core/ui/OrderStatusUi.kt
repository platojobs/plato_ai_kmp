package com.platojobs.life.core.ui

import androidx.annotation.ColorRes
import androidx.annotation.StringRes
import com.platojobs.life.R
import com.platojobs.life.core.model.OrderStatus

@StringRes
fun orderStatusText(status: String): Int = when (status) {
    OrderStatus.PENDING -> R.string.orders_status_pending
    OrderStatus.ONGOING -> R.string.orders_status_ongoing
    OrderStatus.DONE -> R.string.orders_status_done
    OrderStatus.REFUNDED -> R.string.orders_status_refunded
    else -> R.string.orders_status_canceled
}

@ColorRes
fun orderStatusColor(status: String): Int = when (status) {
    OrderStatus.PENDING -> R.color.status_ongoing
    OrderStatus.ONGOING -> R.color.primary
    OrderStatus.DONE -> R.color.status_done
    else -> R.color.status_canceled
}
