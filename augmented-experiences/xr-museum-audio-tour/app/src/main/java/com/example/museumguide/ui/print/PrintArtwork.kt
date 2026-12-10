/*
 * Copyright 2026 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.example.museumguide.ui.print

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.os.Bundle
import android.os.CancellationSignal
import android.os.Handler
import android.os.Looper
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.print.pdf.PrintedPdfDocument
import android.util.Log
import androidx.core.graphics.withTranslation
import com.example.museumguide.R
import com.example.museumguide.data.Artwork
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.common.BitMatrix
import com.google.zxing.qrcode.QRCodeWriter
import java.io.FileOutputStream
import java.util.concurrent.Executors
import kotlin.math.min

private const val TAG = "PosterPrintAdapter"

const val POSTER_PDF_FILE_NAME = "museum_guide_posters.pdf"

// Sizes are in points (1/72 inch). The margin keeps clear of the edge printers can't reach.
const val MARGIN = 36f
const val FRAME_WIDTH = 14f
const val FRAME_GAP = 5f

// One and a half inches, big enough for the glasses' camera to read from about a meter away.
const val QR_CODE_SIZE = 108f

// At least four QR modules (~20.6 pt for 21x21) so the black frame stays outside the quiet zone.
const val QR_CODE_GAP = 22f

// Must be called with an Activity context, because the print dialog is an Activity.
fun printArtwork(context: Context, artworks: List<Artwork>) {
    if (artworks.isEmpty()) return
    val activity = context.findActivity() ?: return
    val printManager = activity.getSystemService(PrintManager::class.java) ?: return
    val jobName =
        if (artworks.size == 1) {
            artworks.single().title
        } else {
            activity.getString(R.string.print_job_all_posters)
        }
    // Starts the dialog on color and portrait; the user picks the paper size.
    val attributes =
        PrintAttributes.Builder()
            .setMediaSize(PrintAttributes.MediaSize.UNKNOWN_PORTRAIT)
            .setColorMode(PrintAttributes.COLOR_MODE_COLOR)
            .build()
    val adapter = PosterPrintAdapter(activity.applicationContext, artworks)
    printManager.print(jobName, adapter, attributes)
}

fun Context.findActivity(): Activity? {
    var current: Context? = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return null
}

// One poster per page.
class PosterPrintAdapter(val context: Context, val artworks: List<Artwork>) :
    PrintDocumentAdapter() {

    // Pages are drawn off the main thread so decoding the images doesn't freeze the dialog.
    private val executor = Executors.newSingleThreadExecutor()
    val mainHandler = Handler(Looper.getMainLooper())
    private var attributes: PrintAttributes? = null

    override fun onLayout(
        oldAttributes: PrintAttributes?,
        newAttributes: PrintAttributes,
        cancellationSignal: CancellationSignal,
        callback: LayoutResultCallback,
        extras: Bundle?,
    ) {
        if (cancellationSignal.isCanceled) return callback.onLayoutCancelled()
        attributes = newAttributes
        val info =
            PrintDocumentInfo.Builder(POSTER_PDF_FILE_NAME)
                .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                .setPageCount(artworks.size)
                .build()
        callback.onLayoutFinished(info, newAttributes != oldAttributes)
    }

    // Writes every poster; the print framework keeps only the pages the user picked.
    override fun onWrite(
        pages: Array<out PageRange>,
        destination: ParcelFileDescriptor,
        cancellationSignal: CancellationSignal,
        callback: WriteResultCallback,
    ) {
        val printAttributes = attributes ?: return callback.onWriteFailed(null)
        executor.execute {
            val document = PrintedPdfDocument(context, printAttributes)
            try {
                artworks.forEachIndexed { index, artwork ->
                    if (cancellationSignal.isCanceled) {
                        mainHandler.post { callback.onWriteCancelled() }
                        return@execute
                    }
                    val page = document.startPage(index)
                    drawPoster(context, page.canvas, artwork)
                    document.finishPage(page)
                }
                FileOutputStream(destination.fileDescriptor).use { document.writeTo(it) }
                mainHandler.post { callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES)) }
            } catch (e: Exception) {
                Log.w(TAG, "Couldn't write the posters", e)
                mainHandler.post { callback.onWriteFailed(e.message) }
            } finally {
                document.close()
            }
        }
    }

    override fun onFinish() {
        executor.shutdown()
    }
}

/**
 * Draws the artwork in a frame, as large as the page allows without stretching or cropping it,
 * with its QR code below the frame. A wide artwork is turned a quarter turn, so the sheet hangs in
 * landscape; every page keeps the same paper orientation, so any printer prints them all without
 * changing settings.
 */
fun drawPoster(context: Context, canvas: Canvas, artwork: Artwork) {
    val bitmap =
        context.assets.open(artwork.assetPath).use(BitmapFactory::decodeStream)
            ?: error("Failed to decode artwork asset: ${artwork.assetPath}")
    try {
        val pageWidth = canvas.width.toFloat()
        val pageHeight = canvas.height.toFloat()
        val portrait = posterImageRect(bitmap.width, bitmap.height, pageWidth, pageHeight)
        val landscape = posterImageRect(bitmap.width, bitmap.height, pageHeight, pageWidth)
        if (landscape.width() > portrait.width()) {
            // The poster's top runs along the page's right edge.
            canvas.withTranslation(pageWidth, 0f) {
                rotate(90f)
                drawFramedArtwork(this, bitmap, landscape, artwork.qrCode)
            }
        } else {
            drawFramedArtwork(canvas, bitmap, portrait, artwork.qrCode)
        }
    } finally {
        bitmap.recycle()
    }
}

/**
 * Returns where an [imageWidth] by [imageHeight] artwork goes on a [pageWidth] by [pageHeight]
 * page: as large as fits inside the margins, its frame, and the QR code below it, without
 * stretching it. The framed artwork and its QR code are centered on the page.
 */
fun posterImageRect(imageWidth: Int, imageHeight: Int, pageWidth: Float, pageHeight: Float): RectF {
    val border = FRAME_WIDTH + FRAME_GAP
    val qrCodeHeight = QR_CODE_GAP + QR_CODE_SIZE
    val maxWidth = (pageWidth - MARGIN * 2 - border * 2).coerceAtLeast(1f)
    val maxHeight = (pageHeight - MARGIN * 2 - border * 2 - qrCodeHeight).coerceAtLeast(1f)
    val scale = min(maxWidth / imageWidth, maxHeight / imageHeight)
    val width = imageWidth * scale
    val height = imageHeight * scale
    val left = (pageWidth - width) / 2
    val top = (pageHeight - height - border * 2 - qrCodeHeight) / 2 + border
    return RectF(left, top, left + width, top + height)
}

/**
 * Draws [bitmap] in [image] inside a frame, and the QR code with [qrCode] below the frame's bottom
 * right corner.
 */
fun drawFramedArtwork(canvas: Canvas, bitmap: Bitmap, image: RectF, qrCode: String) {
    // A thick black frame with a thin white gap around the artwork.
    // This is to improve object detection for cropping photos.
    val border = FRAME_WIDTH + FRAME_GAP
    val black = Paint().apply { color = Color.BLACK }
    val white = Paint().apply { color = Color.WHITE }
    canvas.drawRect(RectF(image).apply { inset(-border, -border) }, black)
    canvas.drawRect(RectF(image).apply { inset(-FRAME_GAP, -FRAME_GAP) }, white)
    canvas.drawBitmap(bitmap, null, image, Paint(Paint.FILTER_BITMAP_FLAG))
    // Outside the frame, so it doesn't get in the way of cropping the photo to the artwork.
    drawQrCode(
        canvas,
        qrCode,
        left = qrCodeLeft(image.right + border),
        top = image.bottom + border + QR_CODE_GAP,
    )
}

fun qrCodeLeft(frameRight: Float): Float = (frameRight - QR_CODE_SIZE).coerceAtLeast(MARGIN)

// Draws each dark square of the QR code as a rectangle, so it stays sharp at any print size.
fun drawQrCode(canvas: Canvas, text: String, left: Float, top: Float) {
    val modules = qrCodeModules(text)
    val moduleSize = QR_CODE_SIZE / modules.width
    val black = Paint().apply { color = Color.BLACK }
    for (x in 0 until modules.width) {
        for (y in 0 until modules.height) {
            if (!modules[x, y]) continue
            val moduleLeft = left + x * moduleSize
            val moduleTop = top + y * moduleSize
            val moduleRight = moduleLeft + moduleSize
            canvas.drawRect(moduleLeft, moduleTop, moduleRight, moduleTop + moduleSize, black)
        }
    }
}

// The QR code's grid of squares, with no border: the white paper around it is the quiet zone.
fun qrCodeModules(text: String): BitMatrix =
    QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, 0, 0, mapOf(EncodeHintType.MARGIN to 0))
