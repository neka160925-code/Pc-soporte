package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.util.Base64
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object ImageCompression {
    private const val MAX_DIMENSION_PX = 800
    private const val INITIAL_JPEG_QUALITY = 70
    private const val MAX_BASE64_LENGTH = 300_000

    fun createTempCameraFile(context: Context): File {
        val cacheDir = context.cacheDir.apply { mkdirs() }
        val file = File(cacheDir, "camera_${System.currentTimeMillis()}.jpg")
        if (!file.exists()) {
            file.createNewFile()
        }
        return file
    }

    suspend fun compressUriToBase64(context: Context, uri: Uri): Result<String> =
        withContext(Dispatchers.IO) {
            var tempCopy: File? = null
            try {
                tempCopy = copyUriToTempFile(context, uri)
                    ?: return@withContext Result.failure(
                        IllegalStateException("No se pudo abrir la imagen seleccionada.")
                    )

                if (!tempCopy.exists() || tempCopy.length() <= 0L) {
                    return@withContext Result.failure(
                        IllegalStateException("El archivo de imagen está vacío o inaccesible.")
                    )
                }

                compressLocalFileInternal(tempCopy)
            } catch (e: SecurityException) {
                Result.failure(
                    IllegalStateException("Sin permiso para leer la imagen seleccionada.", e)
                )
            } catch (e: Exception) {
                Result.failure(e)
            } finally {
                tempCopy?.delete()
            }
        }

    suspend fun compressCameraFileToBase64(file: File): Result<String> =
        withContext(Dispatchers.IO) {
            try {
                if (!file.exists() || file.length() <= 0L) {
                    return@withContext Result.failure(
                        IllegalStateException("No se capturó ninguna fotografía.")
                    )
                }
                compressLocalFileInternal(file)
            } catch (e: Exception) {
                Result.failure(e)
            } finally {
                file.delete()
            }
        }

    private fun copyUriToTempFile(context: Context, uri: Uri): File? {
        if (uri.scheme.equals("file", ignoreCase = true)) {
            val sourcePath = uri.path ?: return null
            val sourceFile = File(sourcePath)
            if (!sourceFile.exists() || sourceFile.length() <= 0L) return null
            val copy = File.createTempFile("img_src_", ".tmp", context.cacheDir)
            FileInputStream(sourceFile).use { input ->
                FileOutputStream(copy).use { output ->
                    input.copyTo(output)
                }
            }
            return copy
        }

        val resolver = context.contentResolver
        val copy = File.createTempFile("img_src_", ".tmp", context.cacheDir)
        var copiedBytes = 0L

        try {
            resolver.openInputStream(uri)?.use { input ->
                FileOutputStream(copy).use { output ->
                    copiedBytes = input.copyTo(output)
                }
            }
        } catch (_: Exception) {
            copiedBytes = 0L
        }

        if (copiedBytes <= 0L) {
            try {
                resolver.openAssetFileDescriptor(uri, "r")?.use { afd ->
                    afd.createInputStream().use { input ->
                        FileOutputStream(copy).use { output ->
                            copiedBytes = input.copyTo(output)
                        }
                    }
                }
            } catch (_: Exception) {
                copiedBytes = 0L
            }
        }

        if (copiedBytes <= 0L) {
            copy.delete()
            return null
        }
        return copy
    }

    private fun compressLocalFileInternal(file: File): Result<String> {
        val decoded = decodeScaledSoftwareBitmap(file)
            ?: return Result.failure(
                IllegalArgumentException("No se pudo abrir o decodificar el formato de la imagen.")
            )

        val scaled = scaleDownIfNeeded(decoded, MAX_DIMENSION_PX)
        if (scaled !== decoded) {
            decoded.recycle()
        }

        var quality = INITIAL_JPEG_QUALITY
        var encoded: String
        do {
            val out = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
            val bytes = out.toByteArray()
            encoded = Base64.encodeToString(bytes, Base64.NO_WRAP)
            quality -= 10
        } while (encoded.length > MAX_BASE64_LENGTH && quality >= 30)

        scaled.recycle()

        if (encoded.length > MAX_BASE64_LENGTH) {
            return Result.failure(
                IllegalArgumentException("La imagen supera el límite de 300 KB para enviarse en el chat.")
            )
        }

        return Result.success(encoded)
    }

    private fun decodeScaledSoftwareBitmap(file: File): Bitmap? {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, boundsOpts)
        val rawWidth = boundsOpts.outWidth
        val rawHeight = boundsOpts.outHeight

        if (rawWidth > 0 && rawHeight > 0) {
            var sampleSize = 1
            while ((rawWidth / sampleSize) > MAX_DIMENSION_PX * 2 ||
                (rawHeight / sampleSize) > MAX_DIMENSION_PX * 2
            ) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val bitmap = BitmapFactory.decodeFile(file.absolutePath, decodeOpts)
            if (bitmap != null) {
                val rotated = applyExifRotationIfNeeded(file, bitmap)
                if (rotated !== bitmap) {
                    bitmap.recycle()
                }
                return rotated
            }
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            return try {
                val source = ImageDecoder.createSource(file)
                ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    val w = info.size.width
                    val h = info.size.height
                    if (w > MAX_DIMENSION_PX || h > MAX_DIMENSION_PX) {
                        val ratio = w.toFloat() / h.toFloat().coerceAtLeast(1f)
                        val targetW: Int
                        val targetH: Int
                        if (w >= h) {
                            targetW = MAX_DIMENSION_PX
                            targetH = (MAX_DIMENSION_PX / ratio).toInt().coerceAtLeast(1)
                        } else {
                            targetH = MAX_DIMENSION_PX
                            targetW = (MAX_DIMENSION_PX * ratio).toInt().coerceAtLeast(1)
                        }
                        decoder.setTargetSize(targetW, targetH)
                    }
                }
            } catch (_: Exception) {
                null
            }
        }

        return null
    }

    fun decodeBase64ToImageBitmap(base64: String): ImageBitmap? {
        return try {
            val clean = base64.substringAfter("base64,", base64)
            val bytes = Base64.decode(clean, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
        } catch (_: Exception) {
            null
        }
    }

    private fun scaleDownIfNeeded(bitmap: Bitmap, maxDimension: Int): Bitmap {
        val width = bitmap.width
        val height = bitmap.height
        if (width <= maxDimension && height <= maxDimension) return bitmap

        val ratio = width.toFloat() / height.toFloat().coerceAtLeast(1f)
        val targetWidth: Int
        val targetHeight: Int
        if (width >= height) {
            targetWidth = maxDimension
            targetHeight = (maxDimension / ratio).toInt().coerceAtLeast(1)
        } else {
            targetHeight = maxDimension
            targetWidth = (maxDimension * ratio).toInt().coerceAtLeast(1)
        }
        return Bitmap.createScaledBitmap(bitmap, targetWidth, targetHeight, true)
    }

    private fun applyExifRotationIfNeeded(file: File, bitmap: Bitmap): Bitmap {
        return try {
            val orientation = ExifInterface(file.absolutePath).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
            val matrix = Matrix()
            when (orientation) {
                ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
                ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
                ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
                ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
                ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
                else -> return bitmap
            }
            Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        } catch (_: Exception) {
            bitmap
        }
    }
}
