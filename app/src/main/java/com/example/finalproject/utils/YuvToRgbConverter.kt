package com.example.finalproject.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageFormat
import android.media.Image
import android.renderscript.Allocation
import android.renderscript.Element
import android.renderscript.RenderScript
import android.renderscript.ScriptIntrinsicYuvToRGB
import android.renderscript.Type

@Suppress("DEPRECATION")
class YuvToRgbConverter(context: Context) {
    private val rs = RenderScript.create(context)
    private val scriptYuvToRgb = ScriptIntrinsicYuvToRGB.create(rs, Element.U8_4(rs))
    private var yuvType: Type? = null
    private var rgbaType: Type? = null
    private var inputAlloc: Allocation? = null
    private var outputAlloc: Allocation? = null

    fun yuvToRgb(image: Image, output: Bitmap) {
        val yuvBytes = imageToByteArray(image)
        if (yuvType == null || yuvType?.count != yuvBytes.size) {
            yuvType = Type.Builder(rs, Element.U8(rs)).setX(yuvBytes.size).create()
            inputAlloc = Allocation.createTyped(rs, yuvType, Allocation.USAGE_SCRIPT)
        }
        if (rgbaType == null || rgbaType?.x != output.width || rgbaType?.y != output.height) {
            rgbaType = Type.Builder(rs, Element.RGBA_8888(rs)).setX(output.width).setY(output.height).create()
            outputAlloc = Allocation.createTyped(rs, rgbaType, Allocation.USAGE_SCRIPT)
        }
        inputAlloc?.copyFrom(yuvBytes)
        scriptYuvToRgb.setInput(inputAlloc)
        scriptYuvToRgb.forEach(outputAlloc)
        outputAlloc?.copyTo(output)
    }

    private fun imageToByteArray(image: Image): ByteArray {
        require(image.format == ImageFormat.YUV_420_888)
        val yBuffer = image.planes[0].buffer
        val uBuffer = image.planes[1].buffer
        val vBuffer = image.planes[2].buffer

        val ySize = yBuffer.remaining()
        val uSize = uBuffer.remaining()
        val vSize = vBuffer.remaining()

        val nv21 = ByteArray(ySize + uSize + vSize)
        yBuffer.get(nv21, 0, ySize)
        vBuffer.get(nv21, ySize, vSize)
        uBuffer.get(nv21, ySize + vSize, uSize)
        return nv21
    }
}


