package com.jack.imageloader.instance

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Handler
import android.os.Looper
import android.widget.ImageView
import coil3.SingletonImageLoader
import coil3.network.NetworkHeaders
import coil3.network.httpHeaders
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.request.crossfade
import coil3.request.error
import coil3.request.fallback
import coil3.request.placeholder
import coil3.request.target
import coil3.request.transformations
import coil3.toBitmap
import com.jack.imageloader.BaseImageLoaderProvider
import com.jack.imageloader.ImageLoader
import com.jack.imageloader.util.ImageLoaderUtils
import com.jack.imageloader.util.Utils

/**
 * 基于 Coil 3（Coroutine Image Loader）的现代主流图片加载引擎实现
 *
 * 架构优势与系统兼容特性：
 * 1. Kotlin-first & Coroutines 原生并发调度，自动绑定 View 与 AndroidX Lifecycle 生命周期取消协程。
 * 2. 基于 OkHttp 网络引擎（HTTP/2 + TLS 1.3 连接池复用）与现代 Android ImageDecoder 解码管道。
 * 3. 通过 [CachePolicy] 精细控制三级缓存（内存 / 磁盘 / 网络），严格落实离线与“仅 Wi-Fi 联网加载”策略。
 * 4. Android 8.0 ~ Android 16+ 硬件位图安全保护：存在 Bitmap 回调或圆角软件绘制时自动禁用 HARDWARE 位图。
 */
class CoilImageLoaderProvider : BaseImageLoaderProvider() {

    override fun loadImage(
        context: Context,
        imageLoader: ImageLoader,
        imageView: ImageView,
        imgUrl: String?,
        radius: Int,
        headers: Map<String, String>?,
        callback: Callback?,
    ) {
        if (!Utils.isOnMainThread()) {
            val mainLooper = Looper.getMainLooper() ?: return
            Handler(mainLooper).post {
                loadImage(context, imageLoader, imageView, imgUrl, radius, headers, callback)
            }
            return
        }

        if (!isValidContext(context)) {
            return
        }

        val dataModel: Any? = when {
            imageLoader.imgRes != 0 -> imageLoader.imgRes
            imgUrl.isNullOrBlank() -> null
            else -> imgUrl
        }

        val requestBuilder = ImageRequest.Builder(context)
            .data(dataModel)
            .crossfade(true)
            .target(imageView)

        if (imageLoader.placeHolder != 0) {
            requestBuilder.placeholder(imageLoader.placeHolder)
        }
        if (imageLoader.errorImg != 0) {
            requestBuilder.error(imageLoader.errorImg)
            requestBuilder.fallback(imageLoader.errorImg)
        }

        if (!headers.isNullOrEmpty() && imageLoader.imgRes == 0) {
            val networkHeaders = NetworkHeaders.Builder().apply {
                for ((key, value) in headers) {
                    add(key, value)
                }
            }.build()
            requestBuilder.httpHeaders(networkHeaders)
        }

        if (radius > 0) {
            requestBuilder.transformations(CoilRoundedCornersTransformation(context, radius))
        }

        if (callback != null || radius > 0) {
            requestBuilder.allowHardware(false)
        }

        applyCacheStrategy(context, imageLoader, requestBuilder)

        if (callback != null) {
            requestBuilder.listener(
                onSuccess = { _, result: SuccessResult ->
                    val bitmap = runCatching { result.image.toBitmap() }.getOrNull()
                    if (bitmap != null) {
                        callback.callBack(imgUrl, imageView, bitmap)
                    }
                },
            )
        }

        SingletonImageLoader.get(context.applicationContext).enqueue(requestBuilder.build())
    }

    override fun clearMemoryCache(context: Context) {
        val appContext = context.applicationContext
        if (Utils.isOnMainThread()) {
            SingletonImageLoader.get(appContext).memoryCache?.clear()
        } else {
            val mainLooper = Looper.getMainLooper() ?: return
            Handler(mainLooper).post {
                SingletonImageLoader.get(appContext).memoryCache?.clear()
            }
        }
    }

    override fun clearDiskCache(context: Context) {
        val appContext = context.applicationContext
        if (Utils.isOnMainThread()) {
            Thread {
                SingletonImageLoader.get(appContext).diskCache?.clear()
            }.start()
        } else {
            SingletonImageLoader.get(appContext).diskCache?.clear()
        }
    }

    private fun applyCacheStrategy(
        context: Context,
        imageLoader: ImageLoader,
        builder: ImageRequest.Builder,
    ) {
        when {
            imageLoader.isDisableCache -> {
                builder
                    .memoryCachePolicy(CachePolicy.DISABLED)
                    .diskCachePolicy(CachePolicy.DISABLED)
                    .networkCachePolicy(CachePolicy.ENABLED)
            }
            imageLoader.imgRes == 0 && shouldLoadFromCacheOnly(context, imageLoader) -> {
                builder
                    .memoryCachePolicy(CachePolicy.ENABLED)
                    .diskCachePolicy(CachePolicy.ENABLED)
                    .networkCachePolicy(CachePolicy.DISABLED)
            }
            else -> {
                builder
                    .memoryCachePolicy(CachePolicy.ENABLED)
                    .diskCachePolicy(CachePolicy.ENABLED)
                    .networkCachePolicy(CachePolicy.ENABLED)
            }
        }
    }

    private fun shouldLoadFromCacheOnly(context: Context, imageLoader: ImageLoader): Boolean {
        if (!Utils.isNetworkConnected(context)) {
            return true
        }
        if (imageLoader.strategy == ImageLoaderUtils.LOAD_STRATEGY_ONLY_WIFI &&
            !Utils.isWifiConnected(context)
        ) {
            return true
        }
        return false
    }

    private tailrec fun findActivity(context: Context?): Activity? = when (context) {
        null -> null
        is Activity -> context
        is ContextWrapper -> findActivity(context.baseContext)
        else -> null
    }

    private fun isValidContext(context: Context): Boolean {
        val activity = findActivity(context) ?: return true
        return !activity.isFinishing && !activity.isDestroyed
    }
}
