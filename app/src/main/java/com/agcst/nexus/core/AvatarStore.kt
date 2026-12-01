package com.agcst.nexus.core

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.min

class AvatarStore(private val context: Context) {

    private val directory: File
        get() = File(context.filesDir, "avatars").apply { if (!exists()) mkdirs() }

    /** Copies the picked image into app storage and returns its absolute path. */
    fun save(uid: String, uri: Uri): String? {
        return runCatching {
            val resolver = context.contentResolver
            // Sample large gallery photos before decoding; a full-resolution camera image
            // can otherwise exhaust the heap on low-memory devices.
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, bounds)
            } ?: return null
            var sample = 1
            while (bounds.outWidth / sample > 1280 || bounds.outHeight / sample > 1280) {
                sample *= 2
            }
            val bitmap = resolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(
                    it,
                    null,
                    BitmapFactory.Options().apply { inSampleSize = sample },
                )
            } ?: return null

            val target = 640
            val scale = min(1f, target.toFloat() / max(bitmap.width, bitmap.height))
            val scaled = if (scale < 1f) {
                Bitmap.createScaledBitmap(
                    bitmap,
                    (bitmap.width * scale).toInt().coerceAtLeast(1),
                    (bitmap.height * scale).toInt().coerceAtLeast(1),
                    true,
                )
            } else {
                bitmap
            }

            val file = File(directory, "$uid.jpg")
            FileOutputStream(file).use { output ->
                scaled.compress(Bitmap.CompressFormat.JPEG, 88, output)
            }
            if (scaled !== bitmap) scaled.recycle()
            bitmap.recycle()
            file.absolutePath
        }.getOrNull()
    }

    fun delete(uid: String) {
        File(directory, "$uid.jpg").delete()
    }

    fun pathFor(uid: String): String = File(directory, "$uid.jpg").absolutePath
}
