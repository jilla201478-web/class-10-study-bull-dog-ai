package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

data class PreparedStudyImage(
    val bitmap: Bitmap,
    val savedLocalPath: String
)

object ImageUtils {
    private const val MAX_DIMENSION_PX = 1280
    private const val JPEG_QUALITY = 82

    /**
     * Decodes a Photo Picker Uri on Dispatchers.IO, scales it cleanly below payload limits,
     * and persists a compressed JPEG copy inside app-private storage so saved chats and graded
     * answers continue displaying thumbnails offline.
     */
    suspend fun prepareAndSaveImage(context: Context, uri: Uri): PreparedStudyImage? {
        return withContext(Dispatchers.IO) {
            runCatching {
                val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use { input ->
                    BitmapFactory.decodeStream(input, null, boundsOpts)
                }

                val sampleSize = calculateInSampleSize(
                    boundsOpts.outWidth,
                    boundsOpts.outHeight,
                    MAX_DIMENSION_PX
                )
                val decodeOpts = BitmapFactory.Options().apply {
                    inSampleSize = sampleSize
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                }
                val rawBitmap = context.contentResolver.openInputStream(uri)?.use { input ->
                    BitmapFactory.decodeStream(input, null, decodeOpts)
                } ?: return@withContext null

                val scaled = scaleDownIfNeeded(rawBitmap, MAX_DIMENSION_PX)
                if (scaled !== rawBitmap) {
                    rawBitmap.recycle()
                }

                val dir = File(context.filesDir, "study_photos").apply { mkdirs() }
                val destFile = File(dir, "study_${UUID.randomUUID()}.jpg")
                FileOutputStream(destFile).use { out ->
                    scaled.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
                }

                PreparedStudyImage(bitmap = scaled, savedLocalPath = destFile.absolutePath)
            }.getOrNull()
        }
    }

    private fun calculateInSampleSize(width: Int, height: Int, maxDim: Int): Int {
        var inSampleSize = 1
        val largest = maxOf(width, height)
        if (largest > maxDim) {
            while ((largest / inSampleSize) > maxDim * 2) {
                inSampleSize *= 2
            }
        }
        return inSampleSize
    }

    private fun scaleDownIfNeeded(source: Bitmap, maxDim: Int): Bitmap {
        val largest = maxOf(source.width, source.height)
        if (largest <= maxDim) return source
        val scale = maxDim.toFloat() / largest.toFloat()
        val matrix = Matrix().apply { postScale(scale, scale) }
        return Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
    }
}
