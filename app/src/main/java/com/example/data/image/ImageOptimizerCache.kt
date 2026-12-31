package com.example.data.image

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.util.Log
import com.example.data.local.SlideEntity
import com.example.data.model.BundledAssets
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class OptimizedSlideResult(
    val filePath: String,
    val width: Int,
    val height: Int
)

class ImageOptimizerCache(private val context: Context) {

    private val slidesDir: File by lazy {
        File(context.filesDir, "slides").apply {
            if (!exists()) mkdirs()
        }
    }

    /**
     * Decodes a Photo Picker Uri with subsampling + EXIF orientation fix,
     * scales down to screen-optimal bounds (protecting One UI devices from OOM on 50MP-200MP photos),
     * and stores an internal optimized JPEG copy that stays valid across reboots without storage permissions.
     */
    suspend fun importAndOptimize(uri: Uri): OptimizedSlideResult? = withContext(Dispatchers.IO) {
        try {
            val metrics = context.resources.displayMetrics
            // Allow 15% extra horizontal headroom for subtle One UI home-screen parallax
            val targetW = (max(metrics.widthPixels, 1080) * 1.15f).roundToInt().coerceAtMost(1650)
            val targetH = max(metrics.heightPixels, 2340).coerceAtMost(3200)

            val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOptions)
            }
            val srcW = boundsOptions.outWidth
            val srcH = boundsOptions.outHeight
            if (srcW <= 0 || srcH <= 0) return@withContext null

            val sampleSize = calculateInSampleSize(srcW, srcH, targetW, targetH)
            val decodeOptions = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }

            val rawBitmap = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOptions)
            } ?: return@withContext null

            val exifRotation = readExifRotation(uri)
            val oriented = applyOrientationIfNeeded(rawBitmap, exifRotation)
            if (oriented !== rawBitmap) {
                rawBitmap.recycle()
            }

            val finalBitmap = scaleToFitBounds(oriented, targetW, targetH)
            if (finalBitmap !== oriented) {
                oriented.recycle()
            }

            val outputFile = File(slidesDir, "slide_${UUID.randomUUID()}.jpg")
            FileOutputStream(outputFile).use { out ->
                finalBitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)
            }
            val resultW = finalBitmap.width
            val resultH = finalBitmap.height
            finalBitmap.recycle()

            OptimizedSlideResult(
                filePath = outputFile.absolutePath,
                width = resultW,
                height = resultH
            )
        } catch (t: Throwable) {
            Log.e(TAG, "Failed to optimize imported image: $uri", t)
            null
        }
    }

    /**
     * Decodes a SlideEntity (bundled starter artwork or cached local slide) safely at target surface size.
     */
    fun decodeSlideBitmap(
        slide: SlideEntity,
        reqWidth: Int,
        reqHeight: Int
    ): Bitmap? {
        val safeW = reqWidth.coerceIn(240, 1800)
        val safeH = reqHeight.coerceIn(320, 3200)
        return try {
            if (slide.isBundledDrawable) {
                val resId = BundledAssets.drawableResForKey(slide.source)
                val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeResource(context.resources, resId, opts)
                opts.inSampleSize = calculateInSampleSize(opts.outWidth, opts.outHeight, safeW, safeH)
                opts.inJustDecodeBounds = false
                opts.inPreferredConfig = Bitmap.Config.ARGB_8888
                BitmapFactory.decodeResource(context.resources, resId, opts)
            } else {
                val file = File(slide.source)
                if (!file.exists()) return null
                val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(file.absolutePath, opts)
                if (opts.outWidth <= 0 || opts.outHeight <= 0) return null
                opts.inSampleSize = calculateInSampleSize(opts.outWidth, opts.outHeight, safeW, safeH)
                opts.inJustDecodeBounds = false
                opts.inPreferredConfig = Bitmap.Config.ARGB_8888
                BitmapFactory.decodeFile(file.absolutePath, opts)
            }
        } catch (t: Throwable) {
            Log.e(TAG, "Failed to decode slide ${slide.id}", t)
            null
        }
    }

    fun deleteCachedFile(slide: SlideEntity) {
        if (slide.isBundledDrawable) return
        runCatching {
            val file = File(slide.source)
            if (file.exists() && file.parentFile?.absolutePath == slidesDir.absolutePath) {
                file.delete()
            }
        }
    }

    private fun readExifRotation(uri: Uri): Int {
        return try {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val exif = ExifInterface(stream)
                when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270
                    else -> 0
                }
            } ?: 0
        } catch (_: Throwable) {
            0
        }
    }

    private fun applyOrientationIfNeeded(bitmap: Bitmap, degrees: Int): Bitmap {
        if (degrees == 0) return bitmap
        val matrix = Matrix().apply { postRotate(degrees.toFloat()) }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    private fun scaleToFitBounds(bitmap: Bitmap, maxW: Int, maxH: Int): Bitmap {
        val bw = bitmap.width
        val bh = bitmap.height
        if (bw <= maxW && bh <= maxH) return bitmap
        val scale = min(maxW.toFloat() / bw.toFloat(), maxH.toFloat() / bh.toFloat())
        val targetW = (bw * scale).roundToInt().coerceAtLeast(1)
        val targetH = (bh * scale).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
    }

    private fun calculateInSampleSize(srcW: Int, srcH: Int, reqW: Int, reqH: Int): Int {
        var inSampleSize = 1
        if (srcH > reqH || srcW > reqW) {
            val halfH = srcH / 2
            val halfW = srcW / 2
            while ((halfH / inSampleSize) >= reqH && (halfW / inSampleSize) >= reqW) {
                inSampleSize *= 2
            }
        }
        return inSampleSize.coerceAtLeast(1)
    }

    companion object {
        private const val TAG = "ImageOptimizerCache"
    }
}
