package io.github.samolego.canta

import android.app.Application
import android.content.ComponentCallbacks2
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import io.github.samolego.canta.core.AndroidCantaHandler
import io.github.samolego.canta.core.AndroidCantaPlatform
import io.github.samolego.canta.core.CantaAppDependencies
import io.github.samolego.canta.util.LogUtils
import io.github.samolego.canta.util.clearAndroidPinyinSortCache
import java.util.concurrent.atomic.AtomicBoolean

class CantaApplication : Application(), ViewModelStoreOwner {

    override val viewModelStore: ViewModelStore = ViewModelStore()

    val platform: AndroidCantaPlatform by lazy { AndroidCantaPlatform(this) }

    val dependencies: CantaAppDependencies by lazy { provideAndroidDependencies(this, platform) }

    private val uiWarmedUp = AtomicBoolean(false)

    /** Defers handler/preset initialization until the first UI Activity starts. */
    fun warmUpForUi() {
        if (!uiWarmedUp.compareAndSet(false, true)) return
        dependencies.handler
        Thread({ runCatching { dependencies.presetStore } }, "canta-preset-warmup").apply {
            isDaemon = true
            start()
        }
    }

    @Suppress("DEPRECATION")
    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= ComponentCallbacks2.TRIM_MEMORY_BACKGROUND) {
            platform.notifyMemoryTrim(keepMax = 0)
            (dependencies.handler as? AndroidCantaHandler)?.onBackgroundTrim()
            dependencies.bloatRepository.clearMemoryCache()
            clearAndroidPinyinSortCache()
            LogUtils.trimToRecent(keepMax = 100)
        } else if (level >= ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN) {
            platform.notifyMemoryTrim(keepMax = 24)
            (dependencies.handler as? AndroidCantaHandler)?.onBackgroundTrim()
        }
    }
}
