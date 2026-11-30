package com.platojobs.life.core.data

/**
 * 统一的数据结果：区分成功来源（远端 / 本地）与失败，UI 层据此展示离线提示。
 */
sealed interface AppResult<out T> {
    data class Success<T>(val data: T, val source: DataSource = DataSource.REMOTE) : AppResult<T>
    data class Failure(val message: String, val cause: Throwable? = null) : AppResult<Nothing>
}

enum class DataSource { REMOTE, CACHE, ASSET }
