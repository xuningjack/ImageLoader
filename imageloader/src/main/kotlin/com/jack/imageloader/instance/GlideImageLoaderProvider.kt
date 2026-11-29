package com.jack.imageloader.instance

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Handler
import android.os.Looper
import android.widget.ImageView
import androidx.core.graphics.drawable.toBitmap
import com.bumptech.glide.Glide
import com.bumptech.glide.load.DataSource
import com.bumptech.glide.load.engine.DiskCacheStrategy
import com.bumptech.glide.load.engine.GlideException
import com.bumptech.glide.load.model.GlideUrl
import com.bumptech.glide.load.model.LazyHeaders
import com.bumptech.glide.request.RequestListener
import com.bumptech.glide.request.RequestOptions
import com.bumptech.glide.request.target.Target
import com.jack.imageloader.BaseImageLoaderProvider
import com.jack.imageloader.ImageLoader
import com.jack.imageloader.util.ImageLoaderUtils
import com.jack.imageloader.util.Utils

/**
 * 基于 Glide 5 的现代图片加载引擎实现
 *
 * 核心能力与系统兼容保障：
 * 1. 宿主 Activity 生命周期守卫（同时校验 isFinishing 与 isDestroyed，杜绝后台销毁崩溃）。
 * 2. 严格实现“仅 Wi-Fi 联网加载”与离线缓存读取（基于 [RequestOptions.onlyRetrieveFromCache]）。
 * 3. Android 8.0+ (API 26~36) 硬件加速位图保护：存在 Bitmap 回调时自动禁用 HARDWARE 位图配置。
 * 4. 统一支持远程 URL、自定义 HTTP Headers、本地 Drawable 资源与圆角变换。
 */
class GlideImageLoaderProvider : BaseImageLoaderProvider() {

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

        if (!isValidContextForGlide(context)) {
            return
        }

        val model: Any? = buildLoadModel(imageLoader, imgUrl, headers)
        val options = buildRequestOptions(context, imageLoader, radius, callback != null)

        var requestBuilder = Glide.with(context)
            .load(model)
            .apply(options)

        if (callback != null) {
            requestBuilder = requestBuilder.listener(createCallbackListener(imgUrl, imageView, callback))
        }

        requestBuilder.into(imageView)
    }

    override fun clearMemoryCache(context: Context) {
        if (Utils.isOnMainThread()) {
            Glide.get(context.applicationContext).clearMemory()
        } else {
            val mainLooper = Looper.getMainLooper() ?: return
            Handler(mainLooper).post {
                Glide.get(context.applicationContext).clearMemory()
            }
        }
    }

    override fun clearDiskCache(context: Context) {
        if (Utils.isOnMainThread()) {
            Thread {
                Glide.get(context.applicationContext).clearDiskCache()
            }.start()
        } else {
            Glide.get(context.applicationContext).clearDiskCache()
        }
    }

    private fun buildLoadModel(
        imageLoader: ImageLoader,
        imgUrl: String?,
        headers: Map<String, String>?,
    ): Any? {
        if (imageLoader.imgRes != 0) {
            return imageLoader.imgRes
        }
        if (imgUrl.isNullOrBlank()) {
            return null
        }
        if (headers.isNullOrEmpty()) {
            return imgUrl
        }
        val lazyHeadersBuilder = LazyHeaders.Builder()
        for ((key, value) in headers) {
            lazyHeadersBuilder.addHeader(key, value)
        }
        return GlideUrl(imgUrl, lazyHeadersBuilder.build())
    }

    private fun buildRequestOptions(
        context: Context,
        imageLoader: ImageLoader,
        radius: Int,
        requireSoftwareBitmap: Boolean,
    ): RequestOptions {
        var options = RequestOptions()

        if (imageLoader.placeHolder != 0) {
            options = options.placeholder(imageLoader.placeHolder)
        }
        if (imageLoader.errorImg != 0) {
            options = options.error(imageLoader.errorImg)
        }
        if (radius > 0) {
            options = options.transform(GlideRoundedCornersTransformation(context, radius))
        }
        if (requireSoftwareBitmap) {
            options = options.disallowHardwareConfig()
        }

        when {
            imageLoader.isDisableCache -> {
                options = options
                    .diskCacheStrategy(DiskCacheStrategy.NONE)
                    .skipMemoryCache(true)
            }
            imageLoader.imgRes == 0 && shouldLoadFromCacheOnly(context, imageLoader) -> {
                options = options
                    .onlyRetrieveFromCache(true)
                    .diskCacheStrategy(DiskCacheStrategy.ALL)
            }
            else -> {
                options = options.diskCacheStrategy(DiskCacheStrategy.AUTOMATIC)
            }
        }

        return options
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

    private fun createCallbackListener(
        imgUrl: String?,
        imageView: ImageView,
        callback: Callback,
    ): RequestListener<Drawable> = object : RequestListener<Drawable> {
        override fun onLoadFailed(
            e: GlideException?,
            model: Any?,
            target: Target<Drawable>,
            isFirstResource: Boolean,
        ): Boolean = false

        override fun onResourceReady(
            resource: Drawable,
            model: Any,
            target: Target<Drawable>?,
            dataSource: DataSource,
            isFirstResource: Boolean,
        ): Boolean {
            val bitmap = (resource as? BitmapDrawable)?.bitmap ?: runCatching {
                resource.toBitmap()
            }.getOrNull()

            if (bitmap != null) {
                callback.callBack(imgUrl, imageView, bitmap)
            }
            return false
        }
    }

    private tailrec fun findActivity(context: Context?): Activity? = when (context) {
        null -> null
        is Activity -> context
        is ContextWrapper -> findActivity(context.baseContext)
        else -> null
    }

    private fun isValidContextForGlide(context: Context): Boolean {
        val activity = findActivity(context) ?: return true
        return !activity.isFinishing && !activity.isDestroyed
    }
}
