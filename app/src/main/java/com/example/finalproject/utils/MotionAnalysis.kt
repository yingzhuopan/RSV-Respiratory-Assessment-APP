package com.example.finalproject.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.media.Image
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

object MotionAnalysis {
    data class MotionResult(
        val values: List<Float>,
        val fps: Float
    )

    data class PeakAnalysis(
        val peakIndices: List<Int>,
        val breathsPerMin: Float
    )

    /**
     * 计算全画面运动强度曲线（按 lluvia 思路）：
     * - 逐帧解码（MediaExtractor + MediaCodec）
     * - 每帧先等比例缩放到较低分辨率（默认长边 160）
     * - 灰度差分 + EMA 平滑 + 滑窗归一化 + gamma/gain
     */
    fun computeMotionSeries(
        context: Context,
        video: Uri,
        longSide: Int = 160,
        emaAlpha: Float = 0.5f,
        windowLimit: Int = 2000,
        gain: Float = 2.0f,
        gamma: Float = 0.7f
    ): MotionResult {
        val values = ArrayList<Float>(windowLimit)
        var fps = 30f
        var decoder: MediaCodec? = null
        val extractor = MediaExtractor()
        try {
            extractor.setDataSource(context, video, null)
            var videoTrack = -1
            var format: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val f = extractor.getTrackFormat(i)
                val mime = f.getString(MediaFormat.KEY_MIME) ?: ""
                if (mime.startsWith("video/")) { videoTrack = i; format = f; break }
            }
            if (videoTrack < 0 || format == null) return MotionResult(emptyList(), fps)
            extractor.selectTrack(videoTrack)
            fps = try { (format.getInteger(MediaFormat.KEY_FRAME_RATE)).toFloat() } catch (_: Throwable) { 30f }

            decoder = MediaCodec.createDecoderByType(format.getString(MediaFormat.KEY_MIME)!!)
            decoder.configure(format, null, null, 0)
            decoder.start()

            var prevLuma: FloatArray? = null
            var ema = 0f
            val normWindow: ArrayDeque<Float> = ArrayDeque()
            val info = MediaCodec.BufferInfo()
            var eos = false
            while (!eos) {
                val inId = decoder.dequeueInputBuffer(10000)
                if (inId >= 0) {
                    val ib = decoder.getInputBuffer(inId)
                    val sampleSize = extractor.readSampleData(ib!!, 0)
                    if (sampleSize < 0) {
                        decoder.queueInputBuffer(inId, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                        eos = true
                    } else {
                        val pts = extractor.sampleTime
                        decoder.queueInputBuffer(inId, 0, sampleSize, pts, 0)
                        extractor.advance()
                    }
                }

                val outId = decoder.dequeueOutputBuffer(info, 10000)
                if (outId >= 0) {
                    val img: Image? = decoder.getOutputImage(outId)
                    if (img != null) {
                        try {
                            val bmp = imageToBitmap(context, img)
                            if (bmp != null) {
                                val small = downscaleKeepAspect(bmp, longSide)
                                val luma = toLuma(small)
                                small.recycle()
                                bmp.recycle()
                                if (prevLuma != null && prevLuma.size == luma.size) {
                                    var sum = 0.0
                                    for (i in luma.indices) sum += abs(luma[i] - prevLuma[i])
                                    var diff = (sum / (luma.size * 255.0)).toFloat()
                                    diff *= gain
                                    ema = if (values.isEmpty()) diff else emaAlpha * diff + (1f - emaAlpha) * ema
                                    normWindow.addLast(ema)
                                    if (normWindow.size > windowLimit) normWindow.removeFirst()
                                    var wMin = Float.MAX_VALUE; var wMax = -Float.MAX_VALUE
                                    for (v in normWindow) { if (v < wMin) wMin = v; if (v > wMax) wMax = v }
                                    val scaled = if (wMax - wMin > 1e-6f) (ema - wMin) / (wMax - wMin) else 0f
                                    val shaped = scaled.pow(gamma)
                                    values.add(shaped.coerceIn(0f, 1f))
                                } else {
                                    values.add(0f)
                                }
                                prevLuma = luma
                                if (values.size >= windowLimit) {
                                    img.close(); decoder.releaseOutputBuffer(outId, false)
                                    break
                                }
                            }
                        } finally {
                            img.close()
                        }
                    }
                    decoder.releaseOutputBuffer(outId, false)
                    if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) break
                }
            }
        } catch (_: Throwable) {
            // ignore, return what we have
        } finally {
            try { decoder?.stop() } catch (_: Throwable) {}
            try { decoder?.release() } catch (_: Throwable) {}
            try { extractor.release() } catch (_: Throwable) {}
        }

        return MotionResult(values, fps)
    }

    private fun downscaleKeepAspect(src: Bitmap, longSide: Int): Bitmap {
        val w = src.width
        val h = src.height
        val scale = if (w >= h) longSide.toFloat() / w else longSide.toFloat() / h
        val dw = max(16, (w * scale).toInt())
        val dh = max(16, (h * scale).toInt())
        return Bitmap.createScaledBitmap(src, dw, dh, true)
    }

    private fun toLuma(bmp: Bitmap): FloatArray {
        val w = bmp.width
        val h = bmp.height
        val px = IntArray(w * h)
        bmp.getPixels(px, 0, w, 0, 0, w, h)
        val out = FloatArray(px.size)
        var i = 0
        while (i < px.size) {
            val p = px[i]
            val r = (p shr 16) and 0xFF
            val g = (p shr 8) and 0xFF
            val b = p and 0xFF
            out[i] = (0.299 * r + 0.587 * g + 0.114 * b).toFloat()
            i++
        }
        return out
    }

    private fun imageToBitmap(context: Context, image: Image): Bitmap? {
        return try {
            val w = image.width
            val h = image.height
            val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            YuvToRgbConverter(context).yuvToRgb(image, out)
            out
        } catch (_: Throwable) { null }
    }

    /**
     * 将曲线渲染为 Bitmap，包含坐标轴、时间刻度与自适应 Y 轴范围
     */
    fun renderMotionChart(
        context: Context,
        data: List<Float>,
        widthPx: Int,
        heightPx: Int,
        fps: Float,
        peaks: List<Int>? = null,
        bpm: Float? = null
    ): Bitmap {
        val bmp = Bitmap.createBitmap(max(1, widthPx), max(1, heightPx), Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val density = context.resources.displayMetrics.density

        val axis = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.DKGRAY; strokeWidth = 2f }
        val grid = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x33000000; strokeWidth = 1f }
        val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF2196F3.toInt(); strokeWidth = 4f; style = Paint.Style.STROKE }
        val peakPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x66F44336; strokeWidth = 2f }
        val text = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.BLACK; textSize = 12f * density }

        val padL = 56f * density
        val padB = 28f * density
        val padT = 12f * density
        val padR = 12f * density
        val x0 = padL
        val y0 = padT
        val x1 = widthPx - padR
        val y1 = heightPx - padB
        c.drawColor(Color.WHITE)
        c.drawLine(x0, y1, x1, y1, axis)
        c.drawLine(x0, y0, x0, y1, axis)

        // Y 自适应
        var minV = Float.MAX_VALUE
        var maxV = -Float.MAX_VALUE
        for (v in data) { if (v < minV) minV = v; if (v > maxV) maxV = v }
        if (data.isEmpty()) { minV = 0f; maxV = 1f }
        if (!(maxV > minV)) maxV = minV + 1e-3f
        val padRange = (maxV - minV) * 0.05f
        minV -= padRange; maxV += padRange
        if (!(maxV > minV)) maxV = minV + 1e-3f

        // Y 刻度 5 段
        repeat(5) { i ->
            val frac = i / 4f
            val vTick = minV + frac * (maxV - minV)
            val y = y1 - (vTick - minV) / (maxV - minV) * (y1 - y0)
            c.drawLine(x0, y, x1, y, grid)
            val label = if (kotlin.math.abs(vTick) >= 1f) String.format("%.2f", vTick) else String.format("%.3f", vTick)
            val tw = text.measureText(label)
            c.drawText(label, x0 - 8f * density - tw, y + 4f * density, text)
        }

        // X 时间刻度
        val n = data.size
        val fpsSafe = if (fps > 0f) fps else 30f
        val totalSec = if (n > 1) n / fpsSafe else 0f
        val stepSec = when {
            totalSec > 120f -> 20f
            totalSec > 60f -> 10f
            totalSec > 30f -> 5f
            totalSec > 10f -> 2f
            else -> 1f
        }
        var s = 0f
        while (s <= totalSec + 1e-3f) {
            val frac = if (totalSec > 1e-6f) s / totalSec else 0f
            val x = x0 + frac * (x1 - x0)
            c.drawLine(x, y1, x, y1 + 6f * density, axis)
            val label = String.format("%.0fs", s)
            val tw = text.measureText(label)
            c.drawText(label, x - tw / 2f, y1 + 18f * density, text)
            s += stepSec
        }

        if (n >= 2) {
            val path = Path()
            for (i in 0 until n) {
                val vx = x0 + (x1 - x0) * (i / (n - 1f))
                val v = data[i].coerceIn(0f, 1f)
                val vy = y1 - (v - minV) / (maxV - minV) * (y1 - y0)
                if (i == 0) path.moveTo(vx, vy) else path.lineTo(vx, vy)
            }
            c.drawPath(path, line)
        }

        // 绘制峰值标记
        val nSafe = max(1, n - 1)
        peaks?.forEach { idx ->
            if (idx in 0 until n) {
                val x = x0 + (x1 - x0) * (idx / nSafe.toFloat())
                c.drawLine(x, y0, x, y1, peakPaint)
            }
        }

        // 绘制 BR 文本
        if (bpm != null && bpm.isFinite()) {
            val label = String.format("BR: %.0f/min", bpm)
            val tw = text.measureText(label)
            c.drawText(label, x1 - tw, y0 + 14f * density, text)
        }

        return bmp
    }

    /**
     * 基于简单峰值检测估计呼吸率：
     * - 对输入序列做移动平均平滑（~0.5s 窗口）
     * - 动态阈值：mean + 0.15*std
     * - 峰间最小距离：~0.8s
     */
    fun analyzeBreathing(values: List<Float>, fps: Float): PeakAnalysis {
        if (values.size < 3 || fps <= 0f) return PeakAnalysis(emptyList(), 0f)

        val n = values.size
        val windowHalf = max(1, (fps * 0.25f).toInt())
        val window = windowHalf * 2 + 1

        // 移动平均平滑
        val prefixSum = FloatArray(n + 1)
        for (i in 0 until n) prefixSum[i + 1] = prefixSum[i] + values[i]
        fun avgAt(i: Int): Float {
            val l = max(0, i - windowHalf)
            val r = min(n - 1, i + windowHalf)
            val sum = prefixSum[r + 1] - prefixSum[l]
            val cnt = (r - l + 1).coerceAtLeast(1)
            return sum / cnt
        }
        val smooth = FloatArray(n) { i -> avgAt(i) }

        // 均值与方差
        var mean = 0f
        for (v in smooth) mean += v
        mean /= n
        var varSum = 0f
        for (v in smooth) {
            val d = v - mean
            varSum += d * d
        }
        val std = kotlin.math.sqrt((varSum / n).toDouble()).toFloat()
        val threshold = mean + 0.15f * std

        // 峰值检测
        val minDist = max(3, (fps * 0.8f).toInt())
        val peaks = ArrayList<Int>()
        var last = -minDist
        for (i in 1 until n - 1) {
            val up = smooth[i] >= smooth[i - 1]
            val down = smooth[i] > smooth[i + 1]
            if (up && down && smooth[i] > threshold && i - last >= minDist) {
                peaks.add(i)
                last = i
            }
        }

        val totalSec = n / fps
        val bpm = if (totalSec > 1e-6f) peaks.size * (60f / totalSec) else 0f
        return PeakAnalysis(peaks, bpm)
    }
}


