package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.ExifInterface
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import androidx.core.content.FileProvider

object PhotoMetadataHelper {

    fun createCameraCaptureUri(context: Context): Uri {
        val dir = File(context.cacheDir, "shared").apply { mkdirs() }
        val file = File(dir, "bus_capture_${System.currentTimeMillis()}.jpg")
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    suspend fun loadScaledBitmapAndExif(
        context: Context,
        uri: Uri,
        maxDimensionPx: Int = 1024
    ): Pair<Bitmap?, ExifPhotoMetadata> = withContext(Dispatchers.IO) {
        val exifMeta = runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val exif = ExifInterface(stream)
                val ts = exif.getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL)
                    ?: exif.getAttribute(ExifInterface.TAG_DATETIME)
                val model = exif.getAttribute(ExifInterface.TAG_MODEL)
                val latLonArr = FloatArray(2)
                val hasGps = exif.getLatLong(latLonArr)
                ExifPhotoMetadata(
                    capturedTimestamp = ts,
                    gpsLatLon = if (hasGps) LatLon(latLonArr[0].toDouble(), latLonArr[1].toDouble()) else null,
                    cameraModel = model
                )
            }
        }.getOrNull() ?: ExifPhotoMetadata(null, null, null)

        val bitmap = runCatching {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOpts)
            }
            var sampleSize = 1
            val longest = maxOf(boundsOpts.outWidth, boundsOpts.outHeight)
            while (longest / sampleSize > maxDimensionPx) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            }
        }.getOrNull()

        bitmap to exifMeta
    }
}
