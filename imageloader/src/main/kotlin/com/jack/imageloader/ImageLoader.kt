package com.jack.imageloader

import androidx.annotation.DrawableRes
import com.jack.imageloader.util.ImageLoaderUtils

/**
 * 图片加载配置模型（不可变值对象）
 *
 * 采用 Builder 模式与 Kotlin DSL 双重构建支持，保证多线程共享配置时的不可变安全性。
 */
class ImageLoader private constructor(
    /** 图片尺寸类型（大图、中图、小图） */
    val type: Int,
    /** 本地 Drawable 资源 ID（非 0 时优先加载本地资源） */
    @get:DrawableRes val imgRes: Int,
    /** 加载过程中的占位图资源 ID */
    @get:DrawableRes val placeHolder: Int,
    /** 加载失败时的错误占位图资源 ID */
    @get:DrawableRes val errorImg: Int,
    /** 网络加载策略（正常加载 / 仅 Wi-Fi 下联网加载） */
    val strategy: Int,
    /** 是否禁用内存与磁盘缓存（每次强制重新请求） */
    val isDisableCache: Boolean,
) {
    /** 兼容旧版命名访问器 */
    val isDisAbleCache: Boolean
        get() = isDisableCache

    /**
     * 链式构造器
     */
    class Builder {
        var type: Int = ImageLoaderUtils.PIC_MEDIUM
        @DrawableRes var imgRes: Int = 0
        @DrawableRes var placeHolder: Int = 0
        @DrawableRes var errorImg: Int = 0
        var strategy: Int = ImageLoaderUtils.LOAD_STRATEGY_NORMAL
        var disableCache: Boolean = false

        fun type(type: Int): Builder = apply { this.type = type }

        fun placeHolder(@DrawableRes placeHolder: Int): Builder = apply { this.placeHolder = placeHolder }

        fun strategy(strategy: Int): Builder = apply { this.strategy = strategy }

        fun imgRes(@DrawableRes imgRes: Int): Builder = apply { this.imgRes = imgRes }

        fun disableCache(disableCache: Boolean): Builder = apply { this.disableCache = disableCache }

        fun errorImg(@DrawableRes errorId: Int): Builder = apply { this.errorImg = errorId }

        fun build(): ImageLoader = ImageLoader(
            type = type,
            imgRes = imgRes,
            placeHolder = placeHolder,
            errorImg = errorImg,
            strategy = strategy,
            isDisableCache = disableCache,
        )
    }
}

/**
 * Kotlin DSL 构建函数
 */
inline fun imageLoader(block: ImageLoader.Builder.() -> Unit): ImageLoader =
    ImageLoader.Builder().apply(block).build()
