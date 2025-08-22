package com.example.finalproject.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.media.MediaMetadataRetriever
import android.net.Uri
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.Face
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetectorOptions

class FaceMosaicVideoProcessor(private val context: Context) {

    /**
     * 逐帧进行人脸检测并对人脸区域打码，按固定 fps 重编码保存到相册。
     * 注意：当前实现会缓存全部帧到内存，适合短视频；长视频建议改为流式编码。
     */
    fun process(
        videoUri: Uri,
        fps: Int = 15,
        blockSize: Int = 32,
        onProgress: (Int) -> Unit = {}
    ): Uri? {
        val retriever = MediaMetadataRetriever()
        retriever.setDataSource(context, videoUri)
        val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L

        val frameIntervalMs = (1000.0 / fps).toLong().coerceAtLeast(1L)
        val totalFrames = ((durationMs / frameIntervalMs) + 1).toInt().coerceAtLeast(1)

        val options = FaceDetectorOptions.Builder()
            .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
            .enableTracking()
            .build()
        val detector = FaceDetection.getClient(options)

        val frames = ArrayList<Bitmap>(totalFrames.coerceAtMost(600))
        val timestampsUs = ArrayList<Long>(totalFrames.coerceAtMost(600))

        var processed = 0
        var tMs = 0L
        while (tMs <= durationMs) {
            val bmp = retriever.getFrameAtTime(tMs * 1000, MediaMetadataRetriever.OPTION_CLOSEST)
            if (bmp != null) {
                val mutable = bmp.copy(Bitmap.Config.ARGB_8888, true)
                val canvas = Canvas(mutable)
                val image = InputImage.fromBitmap(mutable, 0)
                val faces: List<Face> = try {
                    Tasks.await(detector.process(image))
                } catch (_: Exception) { emptyList() }
                val paint = Paint().apply { isFilterBitmap = false }
                for (f in faces) {
                    applyMosaicOnRect(mutable, canvas, f.boundingBox, paint, blockSize)
                }
                frames.add(mutable)
                timestampsUs.add(tMs * 1000)
            }
            processed++
            onProgress(((processed * 100.0 / totalFrames).coerceAtMost(100.0)).toInt())
            tMs += frameIntervalMs
        }

        retriever.release()
        detector.close()

        val first = frames.firstOrNull() ?: return null
        val saver = VideoSaver(context)
        val uri = saver.saveBitmapsToGallery(
            bitmaps = frames,
            spec = VideoSaver.Spec(width = first.width, height = first.height, frameRate = fps),
            timestampsUs = timestampsUs,
            displayName = "face_mosaic_" + System.currentTimeMillis() + ".mp4"
        )
        onProgress(100)
        return uri
    }

    private fun applyMosaicOnRect(source: Bitmap, canvas: Canvas, rect: Rect, paint: Paint, block: Int) {
        val left = rect.left.coerceAtLeast(0)
        val top = rect.top.coerceAtLeast(0)
        val right = rect.right.coerceAtMost(source.width)
        val bottom = rect.bottom.coerceAtMost(source.height)
        val width = (right - left).coerceAtLeast(1)
        val height = (bottom - top).coerceAtLeast(1)
        if (width <= 1 || height <= 1) return

        val faceRegion = Bitmap.createBitmap(source, left, top, width, height)
        val smallW = (width / block).coerceAtLeast(1)
        val smallH = (height / block).coerceAtLeast(1)
        val small = Bitmap.createScaledBitmap(faceRegion, smallW, smallH, true)
        val mosaic = Bitmap.createScaledBitmap(small, width, height, false)
        canvas.drawBitmap(mosaic, left.toFloat(), top.toFloat(), paint)
        small.recycle()
        faceRegion.recycle()
        mosaic.recycle()
    }
}




