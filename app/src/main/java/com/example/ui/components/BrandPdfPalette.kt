package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import com.example.R

/**
 * Shared Modern Emerald & Slate Light palette + optional Demon Challengers crest
 * renderer for all exported PDF documents.
 */
object BrandPdfPalette {
    // Primary Header Band: Deep Slate with crisp Emerald accent stripe
    val HEADER_SLATE = Color.rgb(18, 30, 46)        // #121E2E
    val EMERALD_DARK = Color.rgb(4, 120, 87)        // #047857
    val EMERALD_PRIMARY = Color.rgb(5, 150, 105)    // #059669
    val EMERALD_BRIGHT = Color.rgb(16, 185, 129)    // #10B981
    val EMERALD_TINT_BG = Color.rgb(209, 250, 229)  // #D1FAE5
    val EMERALD_TINT_INK = Color.rgb(6, 78, 59)     // #064E3B

    // Light Slate Paper Neutrals
    val SURFACE_LIGHT = Color.rgb(248, 250, 252)    // #F8FAFC
    val SURFACE_VARIANT = Color.rgb(241, 245, 249)  // #F1F5F9
    val STROKE_SLATE = Color.rgb(203, 213, 225)     // #CBD5E1
    val INK_PRIMARY = Color.rgb(15, 23, 42)         // #0F172A
    val INK_SECONDARY = Color.rgb(51, 65, 85)       // #334155
    val INK_MUTED = Color.rgb(100, 116, 139)        // #64748B
    val HEADER_SUB_MINT = Color.rgb(209, 250, 229)  // #D1FAE5

    // Notice / Pending Accent
    val AMBER_BG = Color.rgb(254, 243, 199)         // #FEF3C7
    val AMBER_INK = Color.rgb(180, 83, 9)           // #B45309

    /**
     * Draws a sleek Deep Slate PDF header banner with an Emerald accent underline
     * and an optional rounded Demon Challengers crest badge on the right side.
     *
     * Returns the left-most X boundary reserved for text when the badge is drawn,
     * or null if no badge was rendered.
     */
    fun drawHeaderAccentStripe(
        canvas: Canvas,
        pageWidth: Float,
        bannerHeight: Float
    ) {
        val headerPaint = Paint().apply {
            color = HEADER_SLATE
            style = Paint.Style.FILL
        }
        val accentPaint = Paint().apply {
            color = EMERALD_PRIMARY
            style = Paint.Style.FILL
        }
        canvas.drawRect(0f, 0f, pageWidth, bannerHeight, headerPaint)
        canvas.drawRect(0f, bannerHeight - 4f, pageWidth, bannerHeight, accentPaint)
    }

    /**
     * Safely draws the bundled Demon Challengers crest bitmap into PDF headers
     * when running in a full Android environment (no-ops gracefully in JVM fallbacks).
     */
    fun drawBrandCrestBadge(
        canvas: Canvas,
        context: Context?,
        rightX: Float,
        topY: Float,
        size: Float = 52f
    ) {
        if (context == null) return
        val bitmap: Bitmap = runCatching {
            BitmapFactory.decodeResource(context.resources, R.drawable.img_demon_challenger_logo)
        }.getOrNull() ?: return
        runCatching {
            val left = rightX - size
            val rect = RectF(left, topY, rightX, topY + size)
            val borderPaint = Paint().apply {
                color = EMERALD_BRIGHT
                style = Paint.Style.STROKE
                strokeWidth = 1.6f
                isAntiAlias = true
            }
            val bgPaint = Paint().apply {
                color = HEADER_SLATE
                style = Paint.Style.FILL
                isAntiAlias = true
            }
            canvas.drawRoundRect(rect, 8f, 8f, bgPaint)
            val inset = 2f
            canvas.drawBitmap(
                bitmap,
                null,
                RectF(left + inset, topY + inset, rightX - inset, topY + size - inset),
                Paint().apply { isFilterBitmap = true }
            )
            canvas.drawRoundRect(rect, 8f, 8f, borderPaint)
        }
        runCatching { bitmap.recycle() }
    }
}
