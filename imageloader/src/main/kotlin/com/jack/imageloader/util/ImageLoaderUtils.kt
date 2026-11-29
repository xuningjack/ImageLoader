package com.jack.imageloader.util

import android.content.Context
import android.widget.ImageView
import com.jack.imageloader.BaseImageLoaderProvider
import com.jack.imageloader.ImageLoader
import com.jack.imageloader.imageLoader
import com.jack.imageloader.instance.CoilImageLoaderProvider

/**
 * 图片加载统一调度门面（Facade + 线程安全单例）
 *
 * 对外屏蔽底层图片加载框架细节：
 * - 默认启用现代 Kotlin 原生主流引擎 [CoilImageLoaderProvider]（基于 Coil 3 + Coroutines + OkHttp）；
 * - 支持通过 [setProvider] 动态热切换至 [com.jack.imageloader.instance.GlideImageLoaderProvider] 或其他自定义实现。
 */
class ImageLoaderUtils private constructor() {

    @Volatile
    private var provider: BaseImageLoaderProvider = CoilImageLoaderProvider()

    /**
     * 替换底层图片加载引擎实现（例如切换为 GlideImageLoaderProvider）
     */
    fun setProvider(customProvider: BaseImageLoaderProvider) {
        this.provider = customProvider
    }

    /**
     * 获取当前生效的图片加载引擎
     */
    fun getProvider(): BaseImageLoaderProvider = provider

    /**
     * 加载图片（支持直角与圆角）
     *
     * @param context 上下文实例（Activity / Fragment / View Context 等）
     * @param imageLoader 图片加载配置信息
     * @param imageView 目标 ImageView
     * @param imgUrl 图片 URL 地址
     * @param radius 圆角半径（单位：dp，默认为 0 表示直角）
     */
    @JvmOverloads
    fun loadImage(
        context: Context,
        imageLoader: ImageLoader,
        imageView: ImageView,
        imgUrl: String?,
        radius: Int = 0,
    ) {
        provider.loadImage(
            context = context,
            imageLoader = imageLoader,
            imageView = imageView,
            imgUrl = imgUrl,
            radius = radius,
            headers = null,
            callback = null,
        )
    }

    /**
     * 加载带自定义 HTTP 请求头的图片（可选结果回调）
     */
    @JvmOverloads
    fun loadImage(
        context: Context,
        imageLoader: ImageLoader,
        imageView: ImageView,
        imgUrl: String?,
        headers: Map<String, String>?,
        callback: BaseImageLoaderProvider.Callback? = null,
    ) {
        provider.loadImage(
            context = context,
            imageLoader = imageLoader,
            imageView = imageView,
            imgUrl = imgUrl,
            radius = 0,
            headers = headers,
            callback = callback,
        )
    }

    /**
     * 全参数图片加载（同时支持圆角、自定义 HTTP 请求头与加载完成回调）
     */
    fun loadImage(
        context: Context,
        imageLoader: ImageLoader,
        imageView: ImageView,
        imgUrl: String?,
        radius: Int,
        headers: Map<String, String>?,
        callback: BaseImageLoaderProvider.Callback?,
    ) {
        provider.loadImage(
            context = context,
            imageLoader = imageLoader,
            imageView = imageView,
            imgUrl = imgUrl,
            radius = radius,
            headers = headers,
            callback = callback,
        )
    }

    /**
     * 清理内存缓存（防止 OOM）
     */
    fun clearMemoryCache(context: Context) {
        provider.clearMemoryCache(context)
    }

    /**
     * 清理磁盘缓存
     */
    fun clearDiskCache(context: Context) {
        provider.clearDiskCache(context)
    }

    companion object {
        const val PIC_LARGE: Int = 0
        const val PIC_MEDIUM: Int = 1
        const val PIC_SMALL: Int = 2

        /** 正常网络加载策略 */
        const val LOAD_STRATEGY_NORMAL: Int = 0

        /** 仅在 Wi-Fi 下联网加载（移动数据下仅读取本地缓存） */
        const val LOAD_STRATEGY_ONLY_WIFI: Int = 1

        @Volatile
        private var instance: ImageLoaderUtils? = null

        @JvmStatic
        fun getInstance(): ImageLoaderUtils =
            instance ?: synchronized(this) {
                instance ?: ImageLoaderUtils().also { instance = it }
            }
    }
}

/**
 * ImageView 便捷图片加载 Kotlin 扩展函数
 */
fun ImageView.loadImage(
    url: String?,
    radiusDp: Int = 0,
    headers: Map<String, String>? = null,
    config: ImageLoader = imageLoader {},
    callback: BaseImageLoaderProvider.Callback? = null,
) {
    ImageLoaderUtils.getInstance().loadImage(
        context = this.context,
        imageLoader = config,
        imageView = this,
        imgUrl = url,
        radius = radiusDp,
        headers = headers,
        callback = callback,
    )
}
