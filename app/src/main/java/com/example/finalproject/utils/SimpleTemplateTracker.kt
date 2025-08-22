package com.example.finalproject.utils

import android.graphics.Bitmap
import android.graphics.Rect
import kotlin.math.max
import kotlin.math.min

/**
 * A very light-weight template tracker using SAD (sum of absolute differences).
 * - Initialize with a template region (first frame bbox)
 * - Update searches around previous location within a small radius
 * - Returns new estimated bbox and the (dx, dy) motion
 */
class SimpleTemplateTracker(
    private val searchRadiusPx: Int = 20,
    private val searchStepPx: Int = 4
) {
    private var templateGray: ByteArray? = null
    private var templateWidth: Int = 0
    private var templateHeight: Int = 0
    private var lastRect: Rect? = null

    fun isInitialized(): Boolean = templateGray != null && lastRect != null

    fun initialize(frame: Bitmap, bbox: Rect) {
        val clamped = clampRect(bbox, frame.width, frame.height)
        val gray = extractGray(frame, clamped)
        templateGray = gray
        templateWidth = clamped.width()
        templateHeight = clamped.height()
        lastRect = clamped
    }

    /**
     * Returns Pair(newRect, Pair(dx, dy))
     */
    fun update(frame: Bitmap): Pair<Rect, Pair<Int, Int>>? {
        val currentRect = lastRect ?: return null
        val tpl = templateGray ?: return null

        var bestRect = currentRect
        var bestSad = Long.MAX_VALUE
        var bestDx = 0
        var bestDy = 0

        val centerX = currentRect.centerX()
        val centerY = currentRect.centerY()

        for (dy in -searchRadiusPx..searchRadiusPx step searchStepPx) {
            for (dx in -searchRadiusPx..searchRadiusPx step searchStepPx) {
                val newCx = centerX + dx
                val newCy = centerY + dy
                val candidate = Rect(
                    newCx - templateWidth / 2,
                    newCy - templateHeight / 2,
                    newCx - templateWidth / 2 + templateWidth,
                    newCy - templateHeight / 2 + templateHeight
                )
                val clamped = clampRect(candidate, frame.width, frame.height)
                if (clamped.width() != templateWidth || clamped.height() != templateHeight) continue

                val gray = extractGray(frame, clamped)
                val sad = sad(gray, tpl)
                if (sad < bestSad) {
                    bestSad = sad
                    bestRect = clamped
                    bestDx = clamped.left - currentRect.left
                    bestDy = clamped.top - currentRect.top
                }
            }
        }

        lastRect = bestRect
        // Update template with current best (simple adaptation)
        templateGray = extractGray(frame, bestRect)

        return Pair(bestRect, Pair(bestDx, bestDy))
    }

    private fun clampRect(r: Rect, width: Int, height: Int): Rect {
        val left = max(0, min(r.left, width - 1))
        val top = max(0, min(r.top, height - 1))
        val right = max(left + 1, min(r.right, width))
        val bottom = max(top + 1, min(r.bottom, height))
        return Rect(left, top, right, bottom)
    }

    private fun extractGray(bitmap: Bitmap, rect: Rect): ByteArray {
        val w = rect.width()
        val h = rect.height()
        val pixels = IntArray(w * h)
        bitmap.getPixels(pixels, 0, w, rect.left, rect.top, w, h)
        val gray = ByteArray(w * h)
        var idx = 0
        for (p in pixels) {
            val r = (p shr 16) and 0xff
            val g = (p shr 8) and 0xff
            val b = p and 0xff
            val y = (0.299 * r + 0.587 * g + 0.114 * b).toInt().coerceIn(0, 255)
            gray[idx++] = y.toByte()
        }
        return gray
    }

    private fun sad(a: ByteArray, b: ByteArray): Long {
        var sum = 0L
        val n = min(a.size, b.size)
        for (i in 0 until n) {
            sum += kotlin.math.abs((a[i].toInt() and 0xff) - (b[i].toInt() and 0xff))
        }
        return sum
    }
}


