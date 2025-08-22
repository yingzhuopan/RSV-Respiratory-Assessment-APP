package com.example.finalproject.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Rect
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.net.Uri
import com.example.finalproject.Constants.LABELS_PATH
import com.example.finalproject.Constants.MODEL_PATH
import com.example.finalproject.Constants.REDETECT_INTERVAL_FRAMES
import com.example.finalproject.Constants.VIDEO_DRAW_MASK
import com.example.finalproject.Constants.VIDEO_FRAME_INTERVAL_MS
import com.example.finalproject.Constants.VIDEO_LOCK_BOX_SIZE
import com.example.finalproject.Constants.VIDEO_MAX_LONG_SIDE
import com.example.finalproject.Constants.VIDEO_USE_ORIGINAL_TIMESTAMPS
import com.example.finalproject.ml.DrawImages
import com.example.finalproject.ml.InstanceSegmentation
import com.example.finalproject.ml.Success

class VideoProcessor(private val context: Context) {

    fun process(
        videoUri: Uri,
        smoothEdges: Boolean,
        onProgress: (Int) -> Unit = {}
    ): Uri? {
        val retriever = MediaMetadataRetriever()
        retriever.setDataSource(context, videoUri)
        val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L

        val frameTimesMs: List<Long> = if (VIDEO_USE_ORIGINAL_TIMESTAMPS) extractAllVideoTimestampsMs(videoUri) else emptyList()

        val instance = InstanceSegmentation(
            context = context,
            modelPath = MODEL_PATH,
            labelPath = LABELS_PATH
        ) { /* ignore */ }
        val drawImages = DrawImages(context)

        val framesForSave = mutableListOf<Bitmap>()
        val timestampsForSaveUs = mutableListOf<Long>()

        var t = 0L
        var tracker: SimpleTemplateTracker? = null
        var framesSinceDetect = 0
        var lastOverlayCropped: Bitmap? = null
        var lastRect: Rect? = null
        var lockedBoxSize: Pair<Int, Int>? = null

        val totalFrames: Int = if (VIDEO_USE_ORIGINAL_TIMESTAMPS && frameTimesMs.isNotEmpty()) frameTimesMs.size else ((durationMs / VIDEO_FRAME_INTERVAL_MS) + 1).toInt()
        var processedFrames = 0

        val loop: Sequence<Long> = if (VIDEO_USE_ORIGINAL_TIMESTAMPS && frameTimesMs.isNotEmpty()) frameTimesMs.asSequence() else generateSequence(0L) { it + VIDEO_FRAME_INTERVAL_MS }.takeWhile { it <= durationMs }
        for (tNow in loop) {
            val fetchTimeMs = if (VIDEO_USE_ORIGINAL_TIMESTAMPS) tNow else t
            val frameBitmapOrig = retriever.getFrameAtTime(fetchTimeMs * 1000, MediaMetadataRetriever.OPTION_CLOSEST)
            // 使用原视频分辨率，不再缩放到最长边
            val frameBitmap = frameBitmapOrig
            if (frameBitmap == null) {
                if (!VIDEO_USE_ORIGINAL_TIMESTAMPS) t += VIDEO_FRAME_INTERVAL_MS
                continue
            }

            var composedFrame: Bitmap? = null
            val needRedetect = tracker == null || framesSinceDetect >= REDETECT_INTERVAL_FRAMES
            if (needRedetect) {
                instance.invoke(
                    frame = frameBitmap,
                    smoothEdges = smoothEdges,
                    onSuccess = { success ->
                        handleDetectSuccess(frameBitmap, success, drawImages) { rect, overlayToSave, composed ->
                            if (tracker == null) tracker = SimpleTemplateTracker()
                            tracker?.initialize(frameBitmap, rect)
                            lastRect = rect
                            if (VIDEO_LOCK_BOX_SIZE && lockedBoxSize == null) lockedBoxSize = Pair(rect.width(), rect.height())
                            lastOverlayCropped = overlayToSave
                            composedFrame = composed
                        }
                    },
                    onFailure = { /* ignore */ }
                )
                framesSinceDetect = 0
            } else {
                val update = tracker?.update(frameBitmap)
                if (update != null) {
                    val newRectRaw = update.first
                    lastRect = if (VIDEO_LOCK_BOX_SIZE && lockedBoxSize != null) {
                        val w = lockedBoxSize!!.first
                        val h = lockedBoxSize!!.second
                        val cx = newRectRaw.centerX()
                        val cy = newRectRaw.centerY()
                        Rect(cx - w / 2, cy - h / 2, cx - w / 2 + w, cy - h / 2 + h)
                    } else newRectRaw

                    composedFrame = keepOnlyRectOnBitmap(frameBitmap, lastRect)
                } else {
                    composedFrame = frameBitmap
                }
                framesSinceDetect++
            }

            val composed = composedFrame ?: frameBitmap
            framesForSave.add(composed)
            timestampsForSaveUs.add(fetchTimeMs * 1000)
            processedFrames++
            onProgress(((processedFrames * 100.0 / totalFrames).coerceAtMost(100.0)).toInt())

            if (!VIDEO_USE_ORIGINAL_TIMESTAMPS) t += VIDEO_FRAME_INTERVAL_MS
        }

        retriever.release()

        val w = framesForSave.firstOrNull()?.width ?: return null
        val h = framesForSave.firstOrNull()?.height ?: return null
        val fps = estimateFpsFromTimestampsMs(if (VIDEO_USE_ORIGINAL_TIMESTAMPS && frameTimesMs.isNotEmpty()) frameTimesMs else null)
        val saver = VideoSaver(context)
        val uniqueName = "processed_" + System.currentTimeMillis().toString() + ".mp4"
        val uri = saver.saveBitmapsToGallery(
            framesForSave,
            VideoSaver.Spec(width = w, height = h, frameRate = fps),
            timestampsUs = timestampsForSaveUs,
            displayName = uniqueName
        )

        instance.close()
        onProgress(100)
        return uri
    }

    private fun handleDetectSuccess(
        frameBitmap: Bitmap,
        success: Success,
        drawImages: DrawImages,
        onReady: (rect: Rect, overlayToSave: Bitmap?, composed: Bitmap) -> Unit
    ) {
        val box = success.results.firstOrNull()?.box ?: run {
            onReady(Rect(0, 0, frameBitmap.width, frameBitmap.height), null, frameBitmap)
            return
        }
        val rect = Rect(
            (box.x1 * frameBitmap.width).toInt(),
            (box.y1 * frameBitmap.height).toInt(),
            (box.x2 * frameBitmap.width).toInt(),
            (box.y2 * frameBitmap.height).toInt()
        )

        val preview: Pair<Bitmap, Bitmap?>? = if (VIDEO_DRAW_MASK) {
            drawImages.invoke(
                original = frameBitmap,
                success = success,
                isSeparateOut = false,
                isMaskOut = false
            ).firstOrNull()
        } else {
            val width = frameBitmap.width
            val height = frameBitmap.height
            val overlay = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val res = success.results.firstOrNull()
            if (res != null) {
                val canvas = android.graphics.Canvas(overlay)
                val paint = android.graphics.Paint().apply {
                    color = android.graphics.Color.parseColor("#2196F3")
                    strokeWidth = 4F
                    style = android.graphics.Paint.Style.STROKE
                }
                val left = (res.box.x1 * width).toInt()
                val top = (res.box.y1 * height).toInt()
                val right = (res.box.x2 * width).toInt()
                val bottom = (res.box.y2 * height).toInt()
                canvas.drawRect(left.toFloat(), top.toFloat(), right.toFloat(), bottom.toFloat(), paint)
            }
            Pair(frameBitmap, overlay)
        }

        val overlayToSave: Bitmap? = null
        val composed = keepOnlyRectOnBitmap(frameBitmap, rect)
        onReady(rect, overlayToSave, composed)
    }

    private fun keepOnlyRectOnBitmap(base: Bitmap, rect: Rect?): Bitmap {
        val out = Bitmap.createBitmap(base.width, base.height, Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(out)
        // 全黑背景
        canvas.drawColor(android.graphics.Color.BLACK)
        if (rect == null) return out
        // 安全裁剪 rect
        val safe = Rect(
            rect.left.coerceIn(0, base.width),
            rect.top.coerceIn(0, base.height),
            rect.right.coerceIn(0, base.width),
            rect.bottom.coerceIn(0, base.height)
        )
        if (safe.width() <= 0 || safe.height() <= 0) return out
        // 仅绘制框内区域：src=rect，dst=相同位置
        val dst = android.graphics.Rect(safe.left, safe.top, safe.right, safe.bottom)
        canvas.drawBitmap(base, safe, dst, null)
        return out
    }

    private fun extractAllVideoTimestampsMs(uri: Uri): List<Long> {
        val extractor = MediaExtractor()
        extractor.setDataSource(context, uri, null)
        var videoTrack = -1
        for (i in 0 until extractor.trackCount) {
            val format = extractor.getTrackFormat(i)
            val mime = format.getString(MediaFormat.KEY_MIME) ?: ""
            if (mime.startsWith("video/")) { videoTrack = i; break }
        }
        if (videoTrack == -1) {
            extractor.release()
            return emptyList()
        }
        extractor.selectTrack(videoTrack)
        val times = mutableListOf<Long>()
        while (true) {
            val sampleTime = extractor.sampleTime
            if (sampleTime < 0) break
            times.add(sampleTime / 1000)
            extractor.advance()
        }
        extractor.release()
        return times
    }

    private fun scaleToMaxLongSide(src: Bitmap, maxLongSide: Int): Bitmap {
        val w = src.width
        val h = src.height
        val longSide = maxOf(w, h)
        if (longSide <= maxLongSide) return src
        val scale = maxLongSide.toFloat() / longSide.toFloat()
        val newW = (w * scale).toInt()
        val newH = (h * scale).toInt()
        return Bitmap.createScaledBitmap(src, newW, newH, true)
    }

    private fun estimateFpsFromTimestampsMs(timestampsMs: List<Long>?): Int {
        if (timestampsMs == null || timestampsMs.size < 2) {
            val fallback = (1000 / VIDEO_FRAME_INTERVAL_MS).toInt().coerceAtLeast(1)
            return fallback
        }
        val deltas = timestampsMs.zipWithNext { a, b -> (b - a).coerceAtLeast(1L) }
        val avg = deltas.average()
        val fps = (1000.0 / avg).toInt().coerceIn(1, 60)
        return fps
    }
}
