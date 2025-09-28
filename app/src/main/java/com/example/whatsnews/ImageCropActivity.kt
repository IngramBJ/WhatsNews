package com.example.whatsnews

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.graphics.RectF
import android.net.Uri
import android.os.Bundle
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.whatsnews.databinding.ActivityImageCropBinding
import com.example.whatsnews.util.ImageUtils
import java.io.File
import java.io.FileOutputStream
import java.io.IOException

class ImageCropActivity : AppCompatActivity() {

    private lateinit var binding: ActivityImageCropBinding
    private var sourceUri: Uri? = null
    private var userId: Long = -1
    private var originalBitmap: Bitmap? = null

    // 用于处理缩放手势
    private lateinit var scaleGestureDetector: ScaleGestureDetector
    private var scaleFactor = 1.0f
    private val minScale = 0.5f
    private val maxScale = 5.0f  // 增加最大缩放倍数

    // 用于处理拖动
    private var lastTouchX = 0f
    private var lastTouchY = 0f
    private var posX = 0f
    private var posY = 0f
    private var isDragging = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityImageCropBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // 确保裁剪框为正方形
        binding.cropFrameLayout.post {
            val size = Math.min(binding.cropFrameLayout.width, binding.cropFrameLayout.height)
            val layoutParams = binding.cropFrameLayout.layoutParams
            layoutParams.width = size
            layoutParams.height = size
            binding.cropFrameLayout.layoutParams = layoutParams
        }

        // 获取传递的参数
        sourceUri = intent.getParcelableExtra("sourceUri")
        userId = intent.getLongExtra("userId", -1)

        // 加载图片
        try {
            val inputStream = contentResolver.openInputStream(sourceUri!!)
            originalBitmap = BitmapFactory.decodeStream(inputStream)
            inputStream?.close()

            if (originalBitmap != null) {
                // 自动调整图片以填满裁剪框
                fitImageToCropView(originalBitmap!!)
            } else {
                Toast.makeText(this, "无法加载图片", Toast.LENGTH_SHORT).show()
                setResult(Activity.RESULT_CANCELED)
                finish()
            }
        } catch (e: Exception) {
            Toast.makeText(this, "加载图片失败: ${e.message}", Toast.LENGTH_SHORT).show()
            setResult(Activity.RESULT_CANCELED)
            finish()
        }

        // 初始化缩放检测器
        scaleGestureDetector = ScaleGestureDetector(this, ScaleListener())

        // 设置触摸监听器处理拖动
        binding.ivCropImage.setOnTouchListener { _, event ->
            scaleGestureDetector.onTouchEvent(event)

            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    lastTouchX = event.x
                    lastTouchY = event.y
                    isDragging = true
                }
                MotionEvent.ACTION_MOVE -> {
                    if (isDragging && event.pointerCount == 1) { // 确保只有在单指触摸时才处理拖动
                        val dx = event.x - lastTouchX
                        val dy = event.y - lastTouchY

                        posX += dx
                        posY += dy

                        // 限制拖动范围，防止图片被拖出裁剪框太远
                        val cropViewWidth = binding.cropFrameLayout.width
                        val cropViewHeight = binding.cropFrameLayout.height
                        val imageWidth = binding.ivCropImage.width * scaleFactor
                        val imageHeight = binding.ivCropImage.height * scaleFactor

                        // 计算允许的最大拖动距离
                        val maxDragX = (imageWidth - cropViewWidth) / 2 + 50 // 添加一些额外的余量
                        val maxDragY = (imageHeight - cropViewHeight) / 2 + 50

                        posX = posX.coerceIn(-maxDragX, maxDragX)
                        posY = posY.coerceIn(-maxDragY, maxDragY)

                        binding.ivCropImage.translationX = posX
                        binding.ivCropImage.translationY = posY

                        lastTouchX = event.x
                        lastTouchY = event.y
                    }
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    isDragging = false
                }
            }
            true
        }

        // 设置确认按钮点击事件
        binding.btnConfirm.setOnClickListener {
            cropAndSaveImage()
        }

        // 设置取消按钮点击事件
        binding.btnCancel.setOnClickListener {
            setResult(Activity.RESULT_CANCELED)
            finish()
        }

        // 添加重置按钮点击事件
        binding.btnReset.setOnClickListener {
            resetImagePosition()
        }
    }

    // 自动调整图片以填满裁剪框
    private fun fitImageToCropView(bitmap: Bitmap) {
        // 延迟执行，确保视图已经布局完成
        binding.cropFrameLayout.post {
            val cropViewWidth = binding.cropFrameLayout.width
            val cropViewHeight = binding.cropFrameLayout.height

            // 确保裁剪框为正方形
            if (cropViewWidth != cropViewHeight) {
                val size = Math.min(cropViewWidth, cropViewHeight)
                val layoutParams = binding.cropFrameLayout.layoutParams
                layoutParams.width = size
                layoutParams.height = size
                binding.cropFrameLayout.layoutParams = layoutParams

                // 重新获取尺寸
                val newSize = size

                if (newSize <= 0) {
                    // 如果裁剪框尺寸无效，直接显示原图
                    binding.ivCropImage.setImageBitmap(bitmap)
                    return@post
                }

                // 使用正方形尺寸计算缩放
                val imageWidth = bitmap.width
                val imageHeight = bitmap.height

                // 计算缩放比例，使图片至少填满裁剪框的一个维度
                val scaleX = newSize.toFloat() / imageWidth
                val scaleY = newSize.toFloat() / imageHeight

                // 选择较大的缩放比例，确保图片能填满裁剪框
                scaleFactor = Math.max(scaleX, scaleY)
            } else {
                if (cropViewWidth <= 0 || cropViewHeight <= 0) {
                    // 如果裁剪框尺寸无效，直接显示原图
                    binding.ivCropImage.setImageBitmap(bitmap)
                    return@post
                }

                val imageWidth = bitmap.width
                val imageHeight = bitmap.height

                // 计算缩放比例，使图片至少填满裁剪框的一个维度
                val scaleX = cropViewWidth.toFloat() / imageWidth
                val scaleY = cropViewHeight.toFloat() / imageHeight

                // 选择较大的缩放比例，确保图片能填满裁剪框
                scaleFactor = Math.max(scaleX, scaleY)
            }

            // 设置图片并应用缩放
            binding.ivCropImage.setImageBitmap(bitmap)
            binding.ivCropImage.scaleX = scaleFactor
            binding.ivCropImage.scaleY = scaleFactor

            // 重置位置
            posX = 0f
            posY = 0f
            binding.ivCropImage.translationX = posX
            binding.ivCropImage.translationY = posY

            // 显示操作提示
            Toast.makeText(this, "可拖动调整位置，双指缩放调整大小", Toast.LENGTH_SHORT).show()
        }
    }

    // 重置图片位置和缩放
    private fun resetImagePosition() {
        originalBitmap?.let {
            fitImageToCropView(it)
        }
    }

    private inner class ScaleListener : ScaleGestureDetector.SimpleOnScaleGestureListener() {
        override fun onScale(detector: ScaleGestureDetector): Boolean {
            scaleFactor *= detector.scaleFactor

            // 限制缩放范围
            scaleFactor = scaleFactor.coerceIn(minScale, maxScale)

            binding.ivCropImage.scaleX = scaleFactor
            binding.ivCropImage.scaleY = scaleFactor

            return true
        }
    }

    private fun cropAndSaveImage() {
        // 显示加载提示
        binding.progressBar.visibility = View.VISIBLE
        binding.btnConfirm.isEnabled = false
        binding.btnCancel.isEnabled = false
        binding.btnReset.isEnabled = false

        Thread {
            try {
                // 获取当前显示的图片
                val drawable = binding.ivCropImage.drawable
                val bitmap = ImageUtils.drawableToBitmap(drawable)

                if (bitmap != null) {
                    // 创建临时文件保存裁剪后的图片
                    val tempFile = File(cacheDir, "temp_crop_${System.currentTimeMillis()}.jpg")
                    FileOutputStream(tempFile).use { out ->
                        bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)
                    }

                    // 创建结果URI
                    val resultUri = Uri.fromFile(tempFile)

                    // 返回结果
                    runOnUiThread {
                        val resultIntent = Intent()
                        resultIntent.putExtra("croppedUri", resultUri)
                        setResult(Activity.RESULT_OK, resultIntent)
                        finish()
                    }
                } else {
                    runOnUiThread {
                        Toast.makeText(this, "裁剪失败", Toast.LENGTH_SHORT).show()
                        binding.progressBar.visibility = View.GONE
                        binding.btnConfirm.isEnabled = true
                        binding.btnCancel.isEnabled = true
                        binding.btnReset.isEnabled = true
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
                runOnUiThread {
                    Toast.makeText(this, "裁剪失败: ${e.message}", Toast.LENGTH_SHORT).show()
                    binding.progressBar.visibility = View.GONE
                    binding.btnConfirm.isEnabled = true
                    binding.btnCancel.isEnabled = true
                    binding.btnReset.isEnabled = true
                }
            }
        }.start()
    }
}