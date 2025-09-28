package com.example.whatsnews.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import androidx.exifinterface.media.ExifInterface
import android.net.Uri
import android.util.Log
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream

object ImageUtils {

    private const val TAG = "ImageUtils"
    private const val AVATAR_SIZE = 300 // 头像尺寸为300x300像素
    private const val AVATAR_QUALITY = 90 // JPEG压缩质量

    /**
     * 处理从相册选择的图片，裁剪为正方形并保存到应用内部存储
     * @param context 上下文
     * @param sourceUri 原始图片URI
     * @param userId 用户ID，用于生成唯一文件名
     * @return 处理后图片的URI，如果处理失败则返回null
     */


    fun processAvatarImage(context: Context, sourceUri: Uri, userId: Long): Uri? {
        try {
            // 从URI读取原始图片
            val inputStream = context.contentResolver.openInputStream(sourceUri)
            val originalBitmap = BitmapFactory.decodeStream(inputStream)
            inputStream?.close()

            if (originalBitmap == null) {
                Log.e(TAG, "无法解码图片: $sourceUri")
                return null
            }

            // 获取图片的旋转角度
            val rotation = getImageRotation(context, sourceUri)

            // 如果需要旋转图片
            val rotatedBitmap = if (rotation != 0) {
                val matrix = Matrix()
                matrix.postRotate(rotation.toFloat())
                Bitmap.createBitmap(originalBitmap, 0, 0, originalBitmap.width, originalBitmap.height, matrix, true)
            } else {
                originalBitmap
            }

            // 裁剪为正方形
            val squareBitmap = cropToSquare(rotatedBitmap)

            // 缩放到目标尺寸
            val scaledBitmap = Bitmap.createScaledBitmap(squareBitmap, AVATAR_SIZE, AVATAR_SIZE, true)

            // 如果裁剪后的图片不是原始图片，释放内存
            if (squareBitmap != rotatedBitmap) {
                squareBitmap.recycle()
            }
            if (rotatedBitmap != originalBitmap) {
                rotatedBitmap.recycle()
            }

            // 保存处理后的图片到内部存储
            val avatarFile = saveAvatarToInternalStorage(context, scaledBitmap, userId)
            scaledBitmap.recycle()

            return if (avatarFile != null) Uri.fromFile(avatarFile) else null
        } catch (e: Exception) {
            Log.e(TAG, "处理头像图片失败", e)
            return null
        }
    }

    /**
     * 将图片裁剪为正方形
     * @param bitmap 原始图片
     * @return 裁剪后的正方形图片
     */
    private fun cropToSquare(bitmap: Bitmap): Bitmap {
        val width = bitmap.width
        val height = bitmap.height
        val size = Math.min(width, height)
        val x = (width - size) / 2
        val y = (height - size) / 2
        return Bitmap.createBitmap(bitmap, x, y, size, size)
    }

    /**
     * 保存头像到内部存储
     * @param context 上下文
     * @param bitmap 要保存的图片
     * @param userId 用户ID
     * @return 保存的文件，如果保存失败则返回null
     */
    private fun saveAvatarToInternalStorage(context: Context, bitmap: Bitmap, userId: Long): File? {
        try {
            // 创建头像文件
            val avatarFileName = "avatar_${userId}.jpg"
            val avatarFile = File(context.filesDir, avatarFileName)

            // 保存图片到文件
            FileOutputStream(avatarFile).use { fos ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, AVATAR_QUALITY, fos)
                fos.flush()
            }

            return avatarFile
        } catch (e: IOException) {
            Log.e(TAG, "保存头像到内部存储失败", e)
            return null
        }
    }

    /**
     * 获取图片的旋转角度
     * @param context 上下文
     * @param uri 图片URI
     * @return 旋转角度
     */
    private fun getImageRotation(context: Context, uri: Uri): Int {
        try {
            context.contentResolver.openInputStream(uri)?.use { inputStream ->
                val exif = ExifInterface(inputStream)
                val orientation = exif.getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )

                return when (orientation) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270
                    else -> 0
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "获取图片旋转角度失败", e)
        }
        return 0
    }

    /**
     * 将Drawable转换为Bitmap
     */
    fun drawableToBitmap(drawable: Drawable?): Bitmap? {
        if (drawable == null) return null

        if (drawable is BitmapDrawable) {
            return drawable.bitmap
        }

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
}