package com.jack.imageloader

import android.content.Context
import android.content.ContextWrapper
import android.widget.ImageView
import com.jack.imageloader.instance.CoilImageLoaderProvider
import com.jack.imageloader.instance.CoilRoundedCornersTransformation
import com.jack.imageloader.instance.GlideImageLoaderProvider
import com.jack.imageloader.instance.GlideRoundedCornersTransformation
import com.jack.imageloader.util.ImageLoaderUtils
import com.jack.imageloader.util.Utils
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class ImageLoaderTest {

    @After
    fun tearDown() {
        ImageLoaderUtils.getInstance().setProvider(CoilImageLoaderProvider())
    }

    @Test
    fun `default provider is modern CoilImageLoaderProvider and supports switching to Glide`() {
        val utils = ImageLoaderUtils.getInstance()
        assertTrue(utils.getProvider() is CoilImageLoaderProvider)

        val glideProvider = GlideImageLoaderProvider()
        utils.setProvider(glideProvider)
        assertSame(glideProvider, utils.getProvider())
    }

    @Test
    fun `builder preserves all configured properties`() {
        val config = ImageLoader.Builder()
            .type(ImageLoaderUtils.PIC_LARGE)
            .imgRes(101)
            .placeHolder(102)
            .errorImg(103)
            .strategy(ImageLoaderUtils.LOAD_STRATEGY_ONLY_WIFI)
            .disableCache(true)
            .build()

        assertEquals(ImageLoaderUtils.PIC_LARGE, config.type)
        assertEquals(101, config.imgRes)
        assertEquals(102, config.placeHolder)
        assertEquals(103, config.errorImg)
        assertEquals(ImageLoaderUtils.LOAD_STRATEGY_ONLY_WIFI, config.strategy)
        assertTrue(config.isDisableCache)
        assertTrue(config.isDisAbleCache)
    }

    @Test
    fun `kotlin dsl creates independent immutable instances`() {
        val defaultConfig = imageLoader {}
        val customConfig = imageLoader {
            type = ImageLoaderUtils.PIC_SMALL
            placeHolder = 201
            disableCache = true
        }

        assertEquals(ImageLoaderUtils.PIC_MEDIUM, defaultConfig.type)
        assertEquals(0, defaultConfig.placeHolder)
        assertFalse(defaultConfig.isDisableCache)

        assertEquals(ImageLoaderUtils.PIC_SMALL, customConfig.type)
        assertEquals(201, customConfig.placeHolder)
        assertTrue(customConfig.isDisableCache)
    }

    @Test
    fun `facade delegates all parameters to active provider`() {
        var capturedUrl: String? = null
        var capturedRadius = -1
        var capturedHeaders: Map<String, String>? = null
        var memoryCleared = false
        var diskCleared = false

        val fakeProvider = object : BaseImageLoaderProvider() {
            override fun loadImage(
                context: Context,
                imageLoader: ImageLoader,
                imageView: ImageView,
                imgUrl: String?,
                radius: Int,
                headers: Map<String, String>?,
                callback: Callback?,
            ) {
                capturedUrl = imgUrl
                capturedRadius = radius
                capturedHeaders = headers
            }

            override fun clearMemoryCache(context: Context) {
                memoryCleared = true
            }

            override fun clearDiskCache(context: Context) {
                diskCleared = true
            }
        }

        val utils = ImageLoaderUtils.getInstance()
        utils.setProvider(fakeProvider)
        assertSame(fakeProvider, utils.getProvider())

        val stubContext = ContextWrapper(null)
        val stubImageView = ImageView(stubContext)
        val headers = mapOf("Authorization" to "Bearer token")
        val config = imageLoader { disableCache = true }

        utils.loadImage(
            context = stubContext,
            imageLoader = config,
            imageView = stubImageView,
            imgUrl = "https://example.com/pic.png",
            radius = 24,
            headers = headers,
            callback = null,
        )
        utils.clearMemoryCache(stubContext)
        utils.clearDiskCache(stubContext)

        assertEquals("https://example.com/pic.png", capturedUrl)
        assertEquals(24, capturedRadius)
        assertEquals(headers, capturedHeaders)
        assertTrue(memoryCleared)
        assertTrue(diskCleared)
    }

    @Test
    fun `rounded corners transformations isolate cache keys by radius`() {
        val coil16a = CoilRoundedCornersTransformation(null, 16)
        val coil16b = CoilRoundedCornersTransformation(null, 16)
        val coil32 = CoilRoundedCornersTransformation(null, 32)

        assertEquals(coil16a, coil16b)
        assertEquals(coil16a.hashCode(), coil16b.hashCode())
        assertEquals(coil16a.cacheKey, coil16b.cacheKey)
        assertNotEquals(coil16a, coil32)
        assertNotEquals(coil16a.cacheKey, coil32.cacheKey)

        val glide16a = GlideRoundedCornersTransformation(null, 16)
        val glide16b = GlideRoundedCornersTransformation(null, 16)
        val glide32 = GlideRoundedCornersTransformation(null, 32)

        assertEquals(glide16a, glide16b)
        assertEquals(glide16a.hashCode(), glide16b.hashCode())
        assertNotEquals(glide16a, glide32)
    }

    @Test
    fun `utils network checks return false safely on null context`() {
        assertFalse(Utils.isNetworkConnected(null))
        assertFalse(Utils.isWifiConnected(null))
    }
}
