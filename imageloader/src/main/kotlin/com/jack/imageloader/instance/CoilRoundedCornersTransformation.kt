package com.jack.imageloader.instance

import android.content.Context
import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import androidx.core.graphics.createBitmap
import coil3.size.Size
import coil3.transform.Transformation
import kotlin.math.roundToInt

/**
 * 基于 Coil 3 [Transformation] 的等比保真抗锯齿圆角变换
 *
 * 保持源图原始宽高比绘制圆角矩形（不强制裁切长方形图像边缘），并通过 [cacheKey] 隔离不同圆角半径的内存缓存。
 */
internal class CoilRoundedCornersTransformation(
    context: Context?,
    radiusDp: Int,
) : Transformation() {

    private val radiusPx: Float = if (radiusDp <= 0) {
        0f
    } else {
        val rawDensity = context?.resources?.displayMetrics?.density
            ?: Resources.getSystem()?.displayMetrics?.density
            ?: 1f
        val density = if (rawDensity > 0f) rawDensity else 1f
        density * radiusDp
    }

    override val cacheKey: String =
        "com.jack.imageloader.instance.CoilRoundedCornersTransformation(${radiusPx.roundToInt()})"

    override suspend fun transform(input: Bitmap, size: Size): Bitmap {
        if (radiusPx <= 0f) return input

        val width = input.width
        val height = input.height
        val output = createBitmap(width, height, Bitmap.Config.ARGB_8888)
        output.setHasAlpha(true)

        val canvas = Canvas(output)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = BitmapShader(input, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
        }
        val rectF = RectF(0f, 0f, width.toFloat(), height.toFloat())
        canvas.drawRoundRect(rectF, radiusPx, radiusPx, paint)
        canvas.setBitmap(null)
        return output
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is CoilRoundedCornersTransformation) return false
        return radiusPx.roundToInt() == other.radiusPx.roundToInt()
    }

    override fun hashCode(): Int = cacheKey.hashCode()
}
