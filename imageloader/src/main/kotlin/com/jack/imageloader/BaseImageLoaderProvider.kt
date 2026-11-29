package com.jack.imageloader

import android.content.Context
import android.graphics.Bitmap
import android.widget.ImageView

/**
 * 图片加载引擎抽象契约（Strategy / Provider 模式）
 *
 * 业务层仅依赖此抽象契约与 [ImageLoader] 配置模型，不直接耦合底层第三方图片框架（如 Glide / Coil）。
 */
abstract class BaseImageLoaderProvider {

    /**
     * 基础图片加载（无自定义请求头与回调）
     */
    open fun loadImage(
        context: Context,
        imageLoader: ImageLoader,
        imageView: ImageView,
        imgUrl: String?,
    ) {
        loadImage(
            context = context,
            imageLoader = imageLoader,
            imageView = imageView,
            imgUrl = imgUrl,
            radius = 0,
            headers = null,
            callback = null,
        )
    }

    /**
     * 带自定义 HTTP 请求头的图片加载
     */
    open fun loadImage(
        context: Context,
        imageLoader: ImageLoader,
        imageView: ImageView,
        imgUrl: String?,
        headers: Map<String, String>?,
    ) {
        loadImage(
            context = context,
            imageLoader = imageLoader,
            imageView = imageView,
            imgUrl = imgUrl,
            radius = 0,
            headers = headers,
            callback = null,
        )
    }

    /**
     * 完整参数图片加载入口（支持圆角、自定义 HTTP 请求头及加载完成位图回调）
     *
     * @param context 上下文（支持 Activity / FragmentActivity / Application 等，自动感知生命周期）
     * @param imageLoader 图片加载配置参数
     * @param imageView 目标 ImageView
     * @param imgUrl 图片远程 URL
     * @param radius 圆角半径（单位：dp，<= 0 表示直角）
     * @param headers 请求头键值对
     * @param callback 图片加载完成后的 Bitmap 回调
     */
    abstract fun loadImage(
        context: Context,
        imageLoader: ImageLoader,
        imageView: ImageView,
        imgUrl: String?,
        radius: Int,
        headers: Map<String, String>?,
        callback: Callback?,
    )

    /**
     * 清理内存缓存（需在主线程调用）
     */
    abstract fun clearMemoryCache(context: Context)

    /**
     * 清理磁盘缓存（需在后台线程调用）
     */
    open fun clearDiskCache(context: Context) = Unit

    /**
     * 图片加载成功后的回调接口（SAM 函数式接口，支持 Kotlin Lambda）
     */
    fun interface Callback {
        fun callBack(url: String?, img: ImageView, bitmap: Bitmap)
    }
}
