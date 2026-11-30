package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.security.MessageDigest
import java.util.Locale
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

object WeFriendMediaHelper {
    private const val MAX_DIM_PX = 480
    private const val MAX_RAW_BYTES = 95_000

    suspend fun encodeUriToBoundedDataUri(context: Context, uri: Uri): String? =
        withContext(Dispatchers.IO) {
            runCatching {
                val resolver = context.contentResolver
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
                if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@withContext null

                var sampleSize = 1
                while (
                    (bounds.outWidth / sampleSize) > MAX_DIM_PX * 2 ||
                    (bounds.outHeight / sampleSize) > MAX_DIM_PX * 2
                ) {
                    sampleSize *= 2
                }

                val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                val decoded = resolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, decodeOpts)
                } ?: return@withContext null

                val scale = minOf(
                    1f,
                    MAX_DIM_PX.toFloat() / maxOf(decoded.width, decoded.height).toFloat()
                )
                val target = if (scale < 1f) {
                    Bitmap.createScaledBitmap(
                        decoded,
                        (decoded.width * scale).roundToInt().coerceAtLeast(1),
                        (decoded.height * scale).roundToInt().coerceAtLeast(1),
                        true
                    ).also {
                        if (it !== decoded) decoded.recycle()
                    }
                } else {
                    decoded
                }

                var quality = 78
                var bytes: ByteArray
                do {
                    val baos = ByteArrayOutputStream()
                    target.compress(Bitmap.CompressFormat.JPEG, quality, baos)
                    bytes = baos.toByteArray()
                    quality -= 12
                } while (bytes.size > MAX_RAW_BYTES && quality >= 28)

                target.recycle()
                if (bytes.size > 105_000) return@withContext null

                val b64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
                "data:image/jpeg;base64,$b64"
            }.getOrNull()
        }

    fun decodeDataUriBytes(source: String): ByteArray? {
        if (!source.startsWith("data:image")) return null
        val commaIdx = source.indexOf(',')
        if (commaIdx < 0 || commaIdx + 1 >= source.length) return null
        return runCatching {
            Base64.decode(source.substring(commaIdx + 1), Base64.DEFAULT)
        }.getOrNull()
    }
}

fun normalizePhoneNumber(rawPhone: String): String {
    return rawPhone.replace(Regex("[^0-9+]"), "")
}

fun sha256Hex(input: String): String {
    val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
    return digest.joinToString("") { "%02x".format(it) }
}

fun roundCoordinateCoarse(value: Double): Double {
    return (value * 100.0).roundToInt() / 100.0
}

fun haversineDistanceKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
    val r = 6371.0
    val dLat = Math.toRadians(lat2 - lat1)
    val dLon = Math.toRadians(lon2 - lon1)
    val a = sin(dLat / 2) * sin(dLat / 2) +
        cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
        sin(dLon / 2) * sin(dLon / 2)
    val c = 2 * atan2(sqrt(a), sqrt(1 - a))
    return r * c
}

fun formatDistanceLabel(km: Double): String {
    return if (km < 1.0) {
        val meters = (km * 1000).roundToInt().coerceAtLeast(50)
        "~$meters m away"
    } else {
        String.format(Locale.US, "~%.1f km away", km)
    }
}
