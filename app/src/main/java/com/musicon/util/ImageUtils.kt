package com.musicon.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import java.io.ByteArrayOutputStream
import java.io.InputStream

object ImageUtils {
    private const val MAX_IMAGE_SIZE_MB = 2
    private const val MAX_IMAGE_SIZE_BYTES = MAX_IMAGE_SIZE_MB * 1024 * 1024
    private const val INITIAL_QUALITY = 90
    private const val MIN_QUALITY = 50
    private const val MAX_DIMENSION = 2048

    /**
     * Uri에서 이미지를 읽어 ByteArray로 변환
     * 자동으로 회전 보정 및 압축 적용
     * inSampleSize를 사용하여 OOM 방지
     */
    fun uriToByteArray(context: Context, uri: Uri): ByteArray? {
        return try {
            // 1단계: 이미지 크기만 읽어서 inSampleSize 계산
            val boundsOptions = BitmapFactory.Options().apply {
                inJustDecodeBounds = true
            }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOptions)
            }

            // 2단계: inSampleSize를 적용하여 축소된 비트맵 디코딩
            val decodeOptions = BitmapFactory.Options().apply {
                inSampleSize = calculateInSampleSize(boundsOptions, MAX_DIMENSION, MAX_DIMENSION)
                inJustDecodeBounds = false
            }
            val bitmap = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOptions)
            } ?: return null

            // EXIF 회전 정보 읽기
            val rotatedBitmap = handleExifRotation(context, uri, bitmap)

            // 압축
            compressBitmap(rotatedBitmap)
        } catch (e: Throwable) {
            e.printStackTrace()
            null
        }
    }

    private fun calculateInSampleSize(
        options: BitmapFactory.Options,
        reqWidth: Int,
        reqHeight: Int
    ): Int {
        val height = options.outHeight
        val width = options.outWidth
        var inSampleSize = 1

        if (height > reqHeight || width > reqWidth) {
            val halfHeight = height / 2
            val halfWidth = width / 2
            while (halfHeight / inSampleSize >= reqHeight && halfWidth / inSampleSize >= reqWidth) {
                inSampleSize *= 2
            }
        }
        return inSampleSize
    }

    /**
     * ByteArray를 Bitmap으로 변환
     */
    fun byteArrayToBitmap(byteArray: ByteArray): Bitmap? {
        return try {
            BitmapFactory.decodeByteArray(byteArray, 0, byteArray.size)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /**
     * 표시할 크기에 맞춰 축소 디코딩한다.
     *
     * 악보 원본은 최대 2048px인데 화면에 맞춰 줄여 그릴 뿐이므로,
     * 원본 해상도로 디코딩하면 메모리만 몇 배로 쓰고 넘김이 끊긴다.
     * [reqWidth]/[reqHeight]가 0 이하면 원본 그대로 디코딩한다.
     */
    fun decodeSampled(byteArray: ByteArray, reqWidth: Int, reqHeight: Int): Bitmap? {
        return try {
            if (reqWidth <= 0 || reqHeight <= 0) {
                return byteArrayToBitmap(byteArray)
            }
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(byteArray, 0, byteArray.size, bounds)

            val options = BitmapFactory.Options().apply {
                inSampleSize = calculateInSampleSize(bounds, reqWidth, reqHeight)
            }
            BitmapFactory.decodeByteArray(byteArray, 0, byteArray.size, options)
        } catch (e: Throwable) {
            e.printStackTrace()
            null
        }
    }

    /**
     * Bitmap을 압축하여 ByteArray로 변환
     * 최대 크기를 초과하면 품질을 낮춰 재압축
     */
    private fun compressBitmap(bitmap: Bitmap): ByteArray {
        var quality = INITIAL_QUALITY
        var byteArray: ByteArray

        do {
            val outputStream = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, quality, outputStream)
            byteArray = outputStream.toByteArray()
            outputStream.close()

            if (byteArray.size <= MAX_IMAGE_SIZE_BYTES || quality <= MIN_QUALITY) {
                break
            }

            quality -= 10
        } while (byteArray.size > MAX_IMAGE_SIZE_BYTES)

        return byteArray
    }

    /**
     * EXIF 정보를 읽어 이미지 회전 보정
     */
    private fun handleExifRotation(context: Context, uri: Uri, bitmap: Bitmap): Bitmap {
        return try {
            val inputStream: InputStream = context.contentResolver.openInputStream(uri) ?: return bitmap
            val exif = ExifInterface(inputStream)
            inputStream.close()

            val orientation = exif.getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )

            when (orientation) {
                ExifInterface.ORIENTATION_ROTATE_90 -> rotateBitmap(bitmap, 90f)
                ExifInterface.ORIENTATION_ROTATE_180 -> rotateBitmap(bitmap, 180f)
                ExifInterface.ORIENTATION_ROTATE_270 -> rotateBitmap(bitmap, 270f)
                ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> flipBitmap(bitmap, horizontal = true, vertical = false)
                ExifInterface.ORIENTATION_FLIP_VERTICAL -> flipBitmap(bitmap, horizontal = false, vertical = true)
                else -> bitmap
            }
        } catch (e: Exception) {
            e.printStackTrace()
            bitmap
        }
    }

    /**
     * Bitmap 회전
     */
    private fun rotateBitmap(bitmap: Bitmap, degrees: Float): Bitmap {
        val matrix = Matrix().apply { postRotate(degrees) }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    /**
     * Bitmap 뒤집기
     */
    private fun flipBitmap(bitmap: Bitmap, horizontal: Boolean, vertical: Boolean): Bitmap {
        val matrix = Matrix().apply {
            postScale(
                if (horizontal) -1f else 1f,
                if (vertical) -1f else 1f,
                bitmap.width / 2f,
                bitmap.height / 2f
            )
        }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    /**
     * 이미지 크기 체크 (MB)
     */
    fun getImageSizeMB(byteArray: ByteArray): Double {
        return byteArray.size / (1024.0 * 1024.0)
    }

    /**
     * 이미지가 최대 크기를 초과하는지 확인
     */
    fun isImageTooLarge(byteArray: ByteArray): Boolean {
        return byteArray.size > MAX_IMAGE_SIZE_BYTES
    }
}
