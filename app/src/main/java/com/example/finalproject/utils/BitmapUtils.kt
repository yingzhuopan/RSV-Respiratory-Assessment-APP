package com.example.finalproject.utils

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Rect

object BitmapUtils {
    fun composeBitmaps(base: Bitmap, overlay: Bitmap?): Bitmap {
        if (overlay == null) return base.copy(Bitmap.Config.ARGB_8888, true)
        val output = Bitmap.createBitmap(base.width, base.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        canvas.drawBitmap(base, 0f, 0f, null)
        canvas.drawBitmap(overlay, 0f, 0f, null)
        return output
    }

    fun translateBitmap(src: Bitmap, dx: Int, dy: Int, width: Int, height: Int): Bitmap {
        val output = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        canvas.drawBitmap(src, dx.toFloat(), dy.toFloat(), null)
        return output
    }

    fun composeBitmapAt(base: Bitmap, overlay: Bitmap?, left: Int, top: Int): Bitmap {
        if (overlay == null) return base.copy(Bitmap.Config.ARGB_8888, true)
        val output = Bitmap.createBitmap(base.width, base.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        canvas.drawBitmap(base, 0f, 0f, null)
        canvas.drawBitmap(overlay, left.toFloat(), top.toFloat(), null)
        return output
    }

    fun cropBitmap(src: Bitmap?, rect: Rect): Bitmap? {
        if (src == null) return null
        val r = Rect(
            rect.left.coerceAtLeast(0),
            rect.top.coerceAtLeast(0),
            rect.right.coerceAtMost(src.width),
            rect.bottom.coerceAtMost(src.height)
        )
        if (r.width() <= 0 || r.height() <= 0) return null
        return Bitmap.createBitmap(src, r.left, r.top, r.width(), r.height())
    }
}


