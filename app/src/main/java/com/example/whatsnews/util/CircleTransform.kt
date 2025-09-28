package com.example.whatsnews.util

import android.content.Context
import android.graphics.*
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.widget.ImageView
import androidx.core.content.ContextCompat
import com.example.whatsnews.R

object CircleTransform {

    /**
     * 将ImageView中的图片转换为圆形
     */
    fun transform(imageView: ImageView) {
        val drawable = imageView.drawable ?: return

        val bitmap = when (drawable) {
            is BitmapDrawable -> drawable.bitmap
            else -> getBitmapFromDrawable(drawable)
        } ?: return

        val circularBitmap = getCircularBitmap(bitmap)
        imageView.setImageBitmap(circularBitmap)
    }

    /**
     * 将资源ID转换为圆形Bitmap
     */
    fun transform(context: Context, resourceId: Int): Bitmap? {
        val drawable = ContextCompat.getDrawable(context, resourceId) ?: return null
        val bitmap = getBitmapFromDrawable(drawable) ?: return null
        return getCircularBitmap(bitmap)
    }

    /**
     * 将URI加载的Bitmap转换为圆形
     */
    fun transform(bitmap: Bitmap): Bitmap {
        return getCircularBitmap(bitmap)
    }

    private fun getBitmapFromDrawable(drawable: Drawable): Bitmap? {
        try {
            val bitmap = Bitmap.createBitmap(
                drawable.intrinsicWidth,
                drawable.intrinsicHeight,
                Bitmap.Config.ARGB_8888
            )

            val canvas = Canvas(bitmap)
            drawable.setBounds(0, 0, canvas.width, canvas.height)
            drawable.draw(canvas)

            return bitmap
        } catch (e: Exception) {
            e.printStackTrace()
            return null
        }
    }

    private fun getCircularBitmap(bitmap: Bitmap): Bitmap {
        val output = Bitmap.createBitmap(
            bitmap.width,
            bitmap.height,
            Bitmap.Config.ARGB_8888
        )

        val canvas = Canvas(output)
        val paint = Paint().apply {
            isAntiAlias = true
            color = Color.BLACK
        }

        val rect = Rect(0, 0, bitmap.width, bitmap.height)
        val rectF = RectF(rect)

        canvas.drawOval(rectF, paint)

        paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
        canvas.drawBitmap(bitmap, rect, rect, paint)

        return output
    }
}