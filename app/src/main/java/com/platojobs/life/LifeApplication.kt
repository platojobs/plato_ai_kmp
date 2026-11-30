package com.platojobs.life

import android.app.Application
import androidx.appcompat.app.AppCompatDelegate
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import com.platojobs.life.core.di.AppContainer
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

class LifeApplication : Application(), ImageLoaderFactory {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        applySavedThemeMode()
        container.appScope.launch {
            container.seedRepository.ensureSeeded()
        }
    }

    /**
     * 在首个 Activity 创建前同步读取外观偏好，避免冷启动先按系统主题渲染、随后重建造成的闪烁。
     * DataStore 读取在 IO 线程完成，这里只是短暂等待首次读取结果。
     */
    private fun applySavedThemeMode() {
        val mode = runCatching {
            runBlocking { container.profileRepository.themeMode.first() }
        }.getOrDefault(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM)
        AppCompatDelegate.setDefaultNightMode(mode)
    }

    override fun newImageLoader(): ImageLoader = ImageLoader.Builder(this)
        .crossfade(true)
        .memoryCache {
            coil.memory.MemoryCache.Builder(this)
                .maxSizePercent(0.15)
                .build()
        }
        .diskCache {
            DiskCache.Builder()
                .directory(cacheDir.resolve("image_cache"))
                .maxSizeBytes(50L * 1024 * 1024)
                .build()
        }
        .respectCacheHeaders(false)
        .build()
}
