package com.musicon.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream

object PdfUtils {
    private const val PDF_RENDER_DPI = 150 // 렌더링 해상도
    private const val JPEG_QUALITY = 90 // JPEG 압축 품질

    /**
     * PDF 파일을 이미지 리스트로 변환
     *
     * @param context Android Context
     * @param uri PDF 파일 URI
     * @param maxPages 최대 변환 페이지 수 (null이면 전체)
     * @return 각 페이지를 이미지로 변환한 ByteArray 리스트
     */
    fun pdfToImages(
        context: Context,
        uri: Uri,
        maxPages: Int? = null
    ): Result<List<ByteArray>> {
        return try {
            // URI에서 임시 파일로 복사 (PdfRenderer는 파일 경로 필요)
            val tempFile = copyUriToTempFile(context, uri)
                ?: return Result.failure(Exception("Failed to copy PDF to temp file"))

            try {
                // PdfRenderer 초기화
                val fileDescriptor = ParcelFileDescriptor.open(
                    tempFile,
                    ParcelFileDescriptor.MODE_READ_ONLY
                )
                val pdfRenderer = PdfRenderer(fileDescriptor)

                // 변환할 페이지 수 결정
                val pageCount = maxPages?.coerceAtMost(pdfRenderer.pageCount)
                    ?: pdfRenderer.pageCount

                val images = mutableListOf<ByteArray>()

                // 각 페이지를 이미지로 변환
                for (pageIndex in 0 until pageCount) {
                    val page = pdfRenderer.openPage(pageIndex)

                    // 비트맵 생성 (PDF 페이지 크기에 맞춤)
                    val scale = PDF_RENDER_DPI / 72f // PDF는 72 DPI 기본
                    val bitmap = Bitmap.createBitmap(
                        (page.width * scale).toInt(),
                        (page.height * scale).toInt(),
                        Bitmap.Config.ARGB_8888
                    )

                    // 페이지 렌더링
                    page.render(
                        bitmap,
                        null,
                        null,
                        PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY
                    )
                    page.close()

                    // Bitmap을 ByteArray로 변환
                    val byteArray = bitmapToByteArray(bitmap)
                    if (byteArray != null) {
                        images.add(byteArray)
                    }

                    bitmap.recycle()
                }

                pdfRenderer.close()
                fileDescriptor.close()

                Result.success(images)
            } finally {
                // 임시 파일 삭제
                tempFile.delete()
            }
        } catch (e: Exception) {
            e.printStackTrace()
            Result.failure(e)
        }
    }

    /**
     * PDF 페이지 수 확인
     */
    fun getPdfPageCount(context: Context, uri: Uri): Int? {
        return try {
            val tempFile = copyUriToTempFile(context, uri) ?: return null

            try {
                val fileDescriptor = ParcelFileDescriptor.open(
                    tempFile,
                    ParcelFileDescriptor.MODE_READ_ONLY
                )
                val pdfRenderer = PdfRenderer(fileDescriptor)
                val pageCount = pdfRenderer.pageCount

                pdfRenderer.close()
                fileDescriptor.close()

                pageCount
            } finally {
                tempFile.delete()
            }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /**
     * URI에서 임시 파일로 복사
     * (PdfRenderer는 파일 디스크립터가 필요하므로)
     */
    private fun copyUriToTempFile(context: Context, uri: Uri): File? {
        return try {
            val inputStream = context.contentResolver.openInputStream(uri) ?: return null
            val tempFile = File.createTempFile("temp_pdf_", ".pdf", context.cacheDir)

            FileOutputStream(tempFile).use { output ->
                inputStream.copyTo(output)
            }
            inputStream.close()

            tempFile
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /**
     * Bitmap을 ByteArray로 변환 (JPEG 압축)
     */
    private fun bitmapToByteArray(bitmap: Bitmap): ByteArray? {
        return try {
            val outputStream = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, outputStream)
            val byteArray = outputStream.toByteArray()
            outputStream.close()
            byteArray
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /**
     * PDF 파일인지 확인
     */
    fun isPdfFile(context: Context, uri: Uri): Boolean {
        return try {
            val mimeType = context.contentResolver.getType(uri)
            mimeType == "application/pdf"
        } catch (e: Exception) {
            false
        }
    }
}
