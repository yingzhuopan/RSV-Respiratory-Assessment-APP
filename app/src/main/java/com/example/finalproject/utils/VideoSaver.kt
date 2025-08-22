package com.example.finalproject.utils

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaCodecList
import android.media.MediaFormat
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import java.nio.ByteBuffer

class VideoSaver(private val context: Context) {

    data class Spec(
        val width: Int,
        val height: Int,
        val frameRate: Int = 30,
        val bitRate: Int = 4_000_000,
        val iFrameIntervalSec: Int = 1
    )

    fun saveBitmapsToGallery(
        bitmaps: List<Bitmap>,
        spec: Spec,
        timestampsUs: List<Long>? = null,
        displayName: String = "yolov8_output.mp4"
    ): Uri? {
        if (bitmaps.isEmpty()) return null

        // Encoder要求YUV420宽高为偶数，确保偶数尺寸
        val targetWidth = if (spec.width % 2 == 0) spec.width else spec.width - 1
        val targetHeight = if (spec.height % 2 == 0) spec.height else spec.height - 1

        // Pick an AVC encoder and a supported YUV420 input color format
        val encoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
        val caps = encoder.codecInfo.getCapabilitiesForType(MediaFormat.MIMETYPE_VIDEO_AVC)
        val supported = caps.colorFormats.toSet()
        val chosenColorFormat = when {
            supported.contains(MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Planar) -> MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Planar
            supported.contains(MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420SemiPlanar) -> MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420SemiPlanar
            else -> MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible
        }

        val encodeFormat = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, targetWidth, targetHeight).apply {
            setInteger(MediaFormat.KEY_COLOR_FORMAT, chosenColorFormat)
            setInteger(MediaFormat.KEY_BIT_RATE, spec.bitRate)
            setInteger(MediaFormat.KEY_FRAME_RATE, spec.frameRate)
            setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, spec.iFrameIntervalSec)
            // 可选：严格模式要求时间戳递增
            setInteger(MediaFormat.KEY_PRIORITY, 0)
        }

        encoder.configure(encodeFormat, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
        encoder.start()

        val muxerUri = insertEmptyVideo(displayName) ?: return null
        val pfd = context.contentResolver.openFileDescriptor(muxerUri, "rw") ?: return null
        val muxer = android.media.MediaMuxer(
            pfd.fileDescriptor,
            android.media.MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4
        )

        var trackIndex = -1
        val bufferInfo = MediaCodec.BufferInfo()

        val normalizedTimestampsUs: List<Long>? = timestampsUs?.let { ts ->
            if (ts.isEmpty()) null else {
                val base = ts.first()
                ts.map { t -> (t - base).coerceAtLeast(0L) }
            }
        }
        val frameDurationUs = 1_000_000L / spec.frameRate

        for ((index, srcBmp) in bitmaps.withIndex()) {
            val bmp = if (srcBmp.width != targetWidth || srcBmp.height != targetHeight) {
                Bitmap.createScaledBitmap(srcBmp, targetWidth, targetHeight, true)
            } else srcBmp

            val yuv: ByteArray = when (chosenColorFormat) {
                MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Planar -> BitmapYuvConverter.rgbToI420(bmp)
                MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420SemiPlanar -> BitmapYuvConverter.rgbToNV12(bmp)
                else -> BitmapYuvConverter.rgbToI420(bmp)
            }

            var inputIndex = encoder.dequeueInputBuffer(10_000)
            if (inputIndex >= 0) {
                val inputBuffer: ByteBuffer = encoder.getInputBuffer(inputIndex) ?: continue
                inputBuffer.clear()
                inputBuffer.put(yuv)
                var flags = 0
                val pts = normalizedTimestampsUs?.getOrNull(index) ?: (index * frameDurationUs)
                if (index == 0) flags = flags or MediaCodec.BUFFER_FLAG_KEY_FRAME
                encoder.queueInputBuffer(inputIndex, 0, yuv.size, pts, flags)
            }

            while (true) {
                val outputIndex = encoder.dequeueOutputBuffer(bufferInfo, 10_000)
                if (outputIndex == MediaCodec.INFO_TRY_AGAIN_LATER) break
                if (outputIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                    trackIndex = muxer.addTrack(encoder.outputFormat)
                    muxer.start()
                } else if (outputIndex >= 0) {
                    val encodedData = encoder.getOutputBuffer(outputIndex) ?: continue
                    if (bufferInfo.size > 0) {
                        encodedData.position(bufferInfo.offset)
                        encodedData.limit(bufferInfo.offset + bufferInfo.size)
                        muxer.writeSampleData(trackIndex, encodedData, bufferInfo)
                    }
                    encoder.releaseOutputBuffer(outputIndex, false)
                }
            }
        }

        // signal end of stream
        val inputIndex = encoder.dequeueInputBuffer(10_000)
        if (inputIndex >= 0) {
            val eosPts = normalizedTimestampsUs?.lastOrNull() ?: (bitmaps.size * frameDurationUs)
            encoder.queueInputBuffer(inputIndex, 0, 0, eosPts, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
        }

        while (true) {
            val outputIndex = encoder.dequeueOutputBuffer(bufferInfo, 10_000)
            if (outputIndex == MediaCodec.INFO_TRY_AGAIN_LATER) break
            if (outputIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                if (trackIndex == -1) {
                    trackIndex = muxer.addTrack(encoder.outputFormat)
                    muxer.start()
                }
            } else if (outputIndex >= 0) {
                val encodedData = encoder.getOutputBuffer(outputIndex) ?: continue
                if (bufferInfo.size > 0) {
                    encodedData.position(bufferInfo.offset)
                    encodedData.limit(bufferInfo.offset + bufferInfo.size)
                    muxer.writeSampleData(trackIndex, encodedData, bufferInfo)
                }
                encoder.releaseOutputBuffer(outputIndex, false)
                if (bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) break
            }
        }

        muxer.stop()
        muxer.release()
        pfd.close()
        encoder.stop()
        encoder.release()

        // mark file as complete in MediaStore
        markVideoComplete(muxerUri)
        return muxerUri
    }

    private fun insertEmptyVideo(displayName: String): Uri? {
        val values = ContentValues().apply {
            put(MediaStore.Video.Media.DISPLAY_NAME, displayName)
            put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Video.Media.RELATIVE_PATH, Environment.DIRECTORY_MOVIES + "/YOLOv8")
                put(MediaStore.Video.Media.IS_PENDING, 1)
            }
        }
        val resolver = context.contentResolver
        return resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
    }

    private fun markVideoComplete(uri: Uri) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Video.Media.IS_PENDING, 0)
            }
            context.contentResolver.update(uri, values, null, null)
        }
    }
}

object BitmapYuvConverter {
    fun rgbToNv21(bitmap: Bitmap): ByteArray {
        val width = bitmap.width
        val height = bitmap.height
        val argb = IntArray(width * height)
        bitmap.getPixels(argb, 0, width, 0, 0, width, height)

        val yuv = ByteArray(width * height * 3 / 2)
        var yIndex = 0
        var uvIndex = width * height

        for (j in 0 until height) {
            for (i in 0 until width) {
                val c = argb[j * width + i]
                val r = (c shr 16) and 0xff
                val g = (c shr 8) and 0xff
                val b = c and 0xff

                val y = (0.299 * r + 0.587 * g + 0.114 * b).toInt()
                val u = (-0.169 * r - 0.331 * g + 0.5 * b + 128).toInt()
                val v = (0.5 * r - 0.419 * g - 0.081 * b + 128).toInt()

                yuv[yIndex++] = y.coerceIn(0, 255).toByte()

                if (j % 2 == 0 && i % 2 == 0) {
                    yuv[uvIndex++] = v.coerceIn(0, 255).toByte()
                    yuv[uvIndex++] = u.coerceIn(0, 255).toByte()
                }
            }
        }
        return yuv
    }

    fun rgbToNV12(bitmap: Bitmap): ByteArray {
        val width = bitmap.width
        val height = bitmap.height
        val argb = IntArray(width * height)
        bitmap.getPixels(argb, 0, width, 0, 0, width, height)

        val yuv = ByteArray(width * height * 3 / 2)
        var yIndex = 0
        var uvIndex = width * height

        for (j in 0 until height) {
            for (i in 0 until width) {
                val c = argb[j * width + i]
                val r = (c shr 16) and 0xff
                val g = (c shr 8) and 0xff
                val b = c and 0xff

                val y = (0.299 * r + 0.587 * g + 0.114 * b).toInt()
                val u = (-0.169 * r - 0.331 * g + 0.5 * b + 128).toInt()
                val v = (0.5 * r - 0.419 * g - 0.081 * b + 128).toInt()

                yuv[yIndex++] = y.coerceIn(0, 255).toByte()

                if (j % 2 == 0 && i % 2 == 0) {
                    yuv[uvIndex++] = u.coerceIn(0, 255).toByte()
                    yuv[uvIndex++] = v.coerceIn(0, 255).toByte()
                }
            }
        }
        return yuv
    }

    fun rgbToI420(bitmap: Bitmap): ByteArray {
        val width = bitmap.width
        val height = bitmap.height
        val argb = IntArray(width * height)
        bitmap.getPixels(argb, 0, width, 0, 0, width, height)

        val yuv = ByteArray(width * height * 3 / 2)
        val frameSize = width * height
        var yIndex = 0
        var uIndex = frameSize
        var vIndex = frameSize + frameSize / 4

        for (j in 0 until height) {
            for (i in 0 until width) {
                val c = argb[j * width + i]
                val r = (c shr 16) and 0xff
                val g = (c shr 8) and 0xff
                val b = c and 0xff

                val y = (0.299 * r + 0.587 * g + 0.114 * b).toInt()
                val u = (-0.169 * r - 0.331 * g + 0.5 * b + 128).toInt()
                val v = (0.5 * r - 0.419 * g - 0.081 * b + 128).toInt()

                yuv[yIndex++] = y.coerceIn(0, 255).toByte()

                if (j % 2 == 0 && i % 2 == 0) {
                    yuv[uIndex++] = u.coerceIn(0, 255).toByte()
                    yuv[vIndex++] = v.coerceIn(0, 255).toByte()
                }
            }
        }
        return yuv
    }
}


