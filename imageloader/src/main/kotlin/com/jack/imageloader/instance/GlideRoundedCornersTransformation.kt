package com.jack.imageloader.instance

import android.content.Context
import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import com.bumptech.glide.load.Key
import com.bumptech.glide.load.engine.bitmap_recycle.BitmapPool
import com.bumptech.glide.load.resource.bitmap.BitmapTransformation
import java.nio.ByteBuffer
import java.security.MessageDigest
import kotlin.math.roundToInt

/**
 * 基于 Glide 5 [BitmapTransformation] 的抗锯齿圆角变换
 *
 * 严格实现 [equals]、[hashCode] 与 [updateDiskCacheKey]，确保不同圆角半径的磁盘与内存缓存 Key 精准隔离。
 */
internal class GlideRoundedCornersTransformation(
    context: Context?,
    radiusDp: Int,
) : BitmapTransformation() {

    private val radiusPx: Float = if (radiusDp <= 0) {
        0f
    } else {
        val rawDensity = context?.resources?.displayMetrics?.density
            ?: Resources.getSystem()?.displayMetrics?.density
            ?: 1f
        val density = if (rawDensity > 0f) rawDensity else 1f
        density * radiusDp
    }

    override fun transform(
        pool: BitmapPool,
        toTransform: Bitmap,
        outWidth: Int,
        outHeight: Int,
    ): Bitmap {
        if (radiusPx <= 0f) return toTransform

        val width = toTransform.width
        val height = toTransform.height
        val result = pool.get(width, height, Bitmap.Config.ARGB_8888)

        result.setHasAlpha(true)
        val canvas = Canvas(result)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = BitmapShader(toTransform, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
        }
        val rectF = RectF(0f, 0f, width.toFloat(), height.toFloat())
        canvas.drawRoundRect(rectF, radiusPx, radiusPx, paint)
        canvas.setBitmap(null)
        return result
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is GlideRoundedCornersTransformation) return false
        return radiusPx.roundToInt() == other.radiusPx.roundToInt()
    }

    override fun hashCode(): Int =
        31 * ID.hashCode() + radiusPx.roundToInt()

    override fun updateDiskCacheKey(messageDigest: MessageDigest) {
        messageDigest.update(ID_BYTES)
        val radiusBytes = ByteBuffer.allocate(4).putInt(radiusPx.roundToInt()).array()
        messageDigest.update(radiusBytes)
    }

    companion object {
        private const val ID = "com.jack.imageloader.instance.GlideRoundedCornersTransformation.1"
        private val ID_BYTES = ID.toByteArray(Key.CHARSET)
    }
}
