package com.example.data

import android.content.Context
import android.util.Base64
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class EncodedVideoClip(
    val base64: String,
    val sizeBytes: Long
)

object VideoMediaHelper {
    const val MAX_DURATION_SECONDS = 6
    const val MAX_VIDEO_BYTES = 750L * 1024L
    const val MAX_VIDEO_BASE64_LENGTH = 1_040_000

    fun createTempVideoFile(context: Context): File {
        val cacheDir = context.cacheDir.apply { mkdirs() }
        val file = File(cacheDir, "video_${System.currentTimeMillis()}.mp4")
        if (!file.exists()) {
            file.createNewFile()
        }
        return file
    }

    suspend fun encodeVideoFileToBase64(file: File): Result<EncodedVideoClip> =
        withContext(Dispatchers.IO) {
            try {
                if (!file.exists() || file.length() <= 0L) {
                    return@withContext Result.failure(
                        IllegalStateException("No se grabó ningún clip de video.")
                    )
                }

                val sizeBytes = file.length()
                if (sizeBytes > MAX_VIDEO_BYTES) {
                    val sizeKb = (sizeBytes / 1024L).coerceAtLeast(1L)
                    return@withContext Result.failure(
                        IllegalArgumentException(
                            "El clip pesa ${sizeKb} KB y supera el límite de 750 KB. Graba un clip más corto (máx. 6 seg)."
                        )
                    )
                }

                val rawBytes = file.readBytes()
                if (rawBytes.isEmpty()) {
                    return@withContext Result.failure(
                        IllegalStateException("El archivo de video está vacío.")
                    )
                }

                val encoded = Base64.encodeToString(rawBytes, Base64.NO_WRAP)
                if (encoded.length > MAX_VIDEO_BASE64_LENGTH) {
                    return@withContext Result.failure(
                        IllegalArgumentException(
                            "El clip supera el límite permitido para enviarse directo en el chat. Graba uno más corto."
                        )
                    )
                }

                Result.success(EncodedVideoClip(base64 = encoded, sizeBytes = sizeBytes))
            } catch (e: Exception) {
                Result.failure(e)
            } finally {
                file.delete()
            }
        }

    suspend fun ensureVideoCacheFile(
        context: Context,
        messageId: String,
        base64: String
    ): File? = withContext(Dispatchers.IO) {
        try {
            val clean = base64.substringAfter("base64,", base64).trim()
            if (clean.isEmpty()) return@withContext null

            val videosDir = File(context.cacheDir, "chat_videos").apply { mkdirs() }
            val safeName = messageId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
                .ifBlank { clean.hashCode().toString() }
            val outFile = File(videosDir, "clip_${safeName}.mp4")

            if (!outFile.exists() || outFile.length() <= 0L) {
                val bytes = Base64.decode(clean, Base64.DEFAULT)
                if (bytes.isEmpty()) return@withContext null
                FileOutputStream(outFile).use { stream ->
                    stream.write(bytes)
                }
            }
            outFile
        } catch (_: Exception) {
            null
        }
    }

    fun formatSizeKb(sizeBytes: Long): String {
        val kb = (sizeBytes / 1024L).coerceAtLeast(1L)
        return "$kb KB"
    }
}
