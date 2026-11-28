package com.example.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.Typeface
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.effects.DoomArcaneConfig
import com.example.effects.DoomLightningGenerator
import kotlin.math.ceil
import kotlin.math.max
import kotlin.random.Random

/**
 * Renders the widget's custom decorative-serif text elements onto 100% transparent ARGB_8888
 * bitmaps for Android RemoteViews:
 *
 * 1. Heading ("DOOMSDAY COUNTDOWN"):
 *    - Custom decorative serif loaded from assets/fonts/cinzel_decorative.ttf
 *    - Dark forged metallic fill + vivid emerald (#00FF66) outline & subtle black grounding shadow
 *    - On tap-triggered one-shot strike: thinner, sharper 3-pass branching emerald lightning arc
 *      and a subtle green glow that fades quickly back to resting state (< 1 second total)
 *
 * 2. Countdown numerals ("DD", "HH", "MM"):
 *    - Custom decorative serif loaded from assets/fonts/cinzel_decorative.ttf
 *    - Subtle black readability shadow + subtle cool-chrome metallic glow + polished silver fill
 *
 * Strictly transparent outside the lettering and effects (no card, box, or border).
 */
object DoomSpellTextRenderer {

  private const val COLOR_BLACK_SHADOW = 0xD9000000.toInt()

  private const val COLOR_SILVER_GLOW = 0x80E6F0FA.toInt()
  private const val COLOR_SILVER_SPECULAR = 0xFFFFFFFF.toInt()
  private const val COLOR_SILVER_UPPER = 0xFFEAF0F7.toInt()
  private const val COLOR_SILVER_BAND = 0xFFC2CCD8.toInt()
  private const val COLOR_SILVER_REFLECT = 0xFFE5ECF4.toInt()
  private const val COLOR_SILVER_BASE = 0xFFAEB9C6.toInt()
  private const val COLOR_STEEL_RIM = 0x731B222C.toInt()

  @Volatile private var cachedDecorativeTypeface: Typeface? = null

  fun loadDecorativeSerifTypeface(context: Context): Typeface {
    cachedDecorativeTypeface?.let { return it }
    val fromAssets =
      runCatching {
          Typeface.createFromAsset(context.assets, DoomArcaneConfig.DECORATIVE_FONT_ASSET_PATH)
        }
        .getOrNull()
    val resolvedBase =
      fromAssets
        ?: runCatching { ResourcesCompat.getFont(context, R.font.cinzel_decorative) }.getOrNull()
        ?: Typeface.SERIF
    val boldTypeface = Typeface.create(resolvedBase, Typeface.BOLD)
    cachedDecorativeTypeface = boldTypeface
    return boldTypeface
  }

  fun renderMetallicNumeralBitmap(
    context: Context,
    text: String,
    textSizeSp: Float = 34f,
  ): Bitmap {
    val scale = context.resources.displayMetrics.density.coerceIn(1.5f, 2.5f)
    val typeface = loadDecorativeSerifTypeface(context)

    val textPaint =
      Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
        this.typeface = typeface
        this.textSize = textSizeSp * scale
        this.textAlign = Paint.Align.CENTER
      }

    val measuredTextWidth = textPaint.measureText(text)
    val fontMetrics = textPaint.fontMetrics
    val textHeight = fontMetrics.descent - fontMetrics.ascent

    val horizontalPad = 12f * scale
    val verticalPad = 9f * scale

    val bitmapWidth =
      ceil((measuredTextWidth + horizontalPad * 2f).toDouble()).toInt().coerceAtLeast(36)
    val bitmapHeight = ceil((textHeight + verticalPad * 2f).toDouble()).toInt().coerceAtLeast(36)

    val bitmap = Bitmap.createBitmap(bitmapWidth, bitmapHeight, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)

    val centerX = bitmapWidth / 2f
    val centerY = bitmapHeight / 2f
    val baselineY = centerY - (fontMetrics.ascent + fontMetrics.descent) / 2f
    val textTop = baselineY + fontMetrics.ascent
    val textBottom = baselineY + fontMetrics.descent

    // 1. Subtle black drop shadow beneath the numeral for legibility over varying wallpapers.
    val shadowPaint =
      Paint(textPaint).apply {
        color = Color.TRANSPARENT
        setShadowLayer(4.5f * scale, 0f, 2.2f * scale, COLOR_BLACK_SHADOW)
      }
    canvas.drawText(text, centerX, baselineY, shadowPaint)

    // 2. Subtle cool-chrome metallic outer glow radiating softly around the digits.
    val glowPaint =
      Paint(textPaint).apply {
        color = COLOR_SILVER_UPPER
        setShadowLayer(6.5f * scale, 0f, 0f, COLOR_SILVER_GLOW)
      }
    canvas.drawText(text, centerX, baselineY, glowPaint)

    // 3. Hairline steel rim for crisp metallic contrast against light backgrounds.
    val rimPaint =
      Paint(textPaint).apply {
        style = Paint.Style.STROKE
        strokeWidth = 0.7f * scale
        strokeJoin = Paint.Join.ROUND
        color = COLOR_STEEL_RIM
      }
    canvas.drawText(text, centerX, baselineY, rimPaint)

    // 4. Polished shiny silver multi-stop metallic gradient fill.
    val fillPaint =
      Paint(textPaint).apply {
        style = Paint.Style.FILL
        shader =
          LinearGradient(
            0f,
            textTop,
            0f,
            textBottom,
            intArrayOf(
              COLOR_SILVER_SPECULAR,
              COLOR_SILVER_UPPER,
              COLOR_SILVER_BAND,
              COLOR_SILVER_REFLECT,
              COLOR_SILVER_BASE,
            ),
            floatArrayOf(0f, 0.34f, 0.54f, 0.78f, 1f),
            Shader.TileMode.CLAMP,
          )
      }
    canvas.drawText(text, centerX, baselineY, fillPaint)

    return bitmap
  }

  /**
   * Renders the "DOOMSDAY COUNTDOWN" heading onto a 100% transparent bitmap.
   *
   * @param boltIntensity 0f in resting idle state; 1f on initial strike; ~0.45f on quick aftershock.
   * @param glowIntensity 0f in resting idle state; fades quickly from 1f -> 0.5f -> 0.2f -> 0f.
   */
  fun renderSpellHeadingBitmap(
    context: Context,
    text: String,
    textSizeSp: Float = 13f,
    maxWidthDp: Int = 300,
    seed: Long = 17122026L,
    boltIntensity: Float = 0f,
    glowIntensity: Float = 0f,
  ): Bitmap {
    val scale = context.resources.displayMetrics.density.coerceIn(1.5f, 2.5f)
    val typeface = loadDecorativeSerifTypeface(context)
    val clampedBolt = boltIntensity.coerceIn(0f, 1f)
    val clampedGlow = glowIntensity.coerceIn(0f, 1f)

    val textPaint =
      Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
        this.typeface = typeface
        this.textSize = textSizeSp * scale
        this.letterSpacing = 0.14f
        this.textAlign = Paint.Align.CENTER
      }

    val maxContentWidthPx = max(160f, (maxWidthDp - 16).toFloat()) * scale
    val initialTextWidth = textPaint.measureText(text)
    if (initialTextWidth > maxContentWidthPx && initialTextWidth > 0f) {
      val shrinkRatio = maxContentWidthPx / initialTextWidth
      textPaint.textSize = (textSizeSp * scale * shrinkRatio).coerceAtLeast(9f * scale)
    }

    val measuredTextWidth = textPaint.measureText(text)
    val fontMetrics = textPaint.fontMetrics
    val textHeight = fontMetrics.descent - fontMetrics.ascent

    val horizontalPad = 18f * scale
    val verticalPad = 14f * scale

    val bitmapWidth =
      ceil((measuredTextWidth + horizontalPad * 2f).toDouble()).toInt().coerceAtLeast(64)
    val bitmapHeight = ceil((textHeight + verticalPad * 2f).toDouble()).toInt().coerceAtLeast(36)

    val bitmap = Bitmap.createBitmap(bitmapWidth, bitmapHeight, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)

    val centerX = bitmapWidth / 2f
    val centerY = bitmapHeight / 2f
    val baselineY = centerY - (fontMetrics.ascent + fontMetrics.descent) / 2f
    val textLeft = centerX - measuredTextWidth / 2f
    val textRight = centerX + measuredTextWidth / 2f
    val textTop = baselineY + fontMetrics.ascent
    val textBottom = baselineY + fontMetrics.descent

    // 1. Subtle green glow behind text that intensifies briefly on strike and fades quickly.
    if (clampedGlow > 0.02f) {
      drawQuickFadeGreenGlow(canvas, centerX, centerY, measuredTextWidth, textHeight, clampedGlow)
    }

    // 2. Subtle black drop shadow beneath the text for crisp legibility over varying wallpapers.
    val shadowPaint =
      Paint(textPaint).apply {
        color = Color.TRANSPARENT
        setShadowLayer(4.8f * scale, 0f, 2.0f * scale, COLOR_BLACK_SHADOW)
      }
    canvas.drawText(text, centerX, baselineY, shadowPaint)

    // 3. Restrained emerald (#00FF66) arcane outline aura (brightens momentarily during strike).
    val auraAlpha = (145 + (95 * clampedGlow).toInt()).coerceIn(0, 255)
    val auraColor = Color.argb(auraAlpha, 0, 255, 102)
    val auraPaint =
      Paint(textPaint).apply {
        style = Paint.Style.STROKE
        strokeWidth = (1.6f + 0.7f * clampedGlow) * scale
        strokeJoin = Paint.Join.ROUND
        color = auraColor
        setShadowLayer((5.5f + 5.0f * clampedGlow) * scale, 0f, 0f, auraColor)
      }
    canvas.drawText(text, centerX, baselineY, auraPaint)

    // 4. Dark forged metallic fill inside the letterforms (brief subtle brightening on strike).
    val isBrightened = clampedBolt > 0.55f
    val darkMetalFill =
      Paint(textPaint).apply {
        style = Paint.Style.FILL
        shader =
          LinearGradient(
            0f,
            textTop,
            0f,
            textBottom,
            if (isBrightened) {
              intArrayOf(
                0xFF7BFFB0.toInt(),
                0xFF28593E.toInt(),
                DoomArcaneConfig.COLOR_DARK_METAL_UPPER_INT,
                DoomArcaneConfig.COLOR_DARK_METAL_RIM_INT,
              )
            } else {
              intArrayOf(
                DoomArcaneConfig.COLOR_DARK_METAL_TOP_INT,
                DoomArcaneConfig.COLOR_DARK_METAL_UPPER_INT,
                DoomArcaneConfig.COLOR_DARK_METAL_DEEP_INT,
                DoomArcaneConfig.COLOR_DARK_METAL_RIM_INT,
              )
            },
            floatArrayOf(0f, 0.38f, 0.72f, 1f),
            Shader.TileMode.CLAMP,
          )
      }
    canvas.drawText(text, centerX, baselineY, darkMetalFill)

    // 5. Crisp emerald (#00FF66) glowing outline around each decorative letter.
    val emeraldOutline =
      Paint(textPaint).apply {
        style = Paint.Style.STROKE
        strokeWidth = 0.95f * scale
        strokeJoin = Paint.Join.ROUND
        color =
          if (isBrightened) DoomArcaneConfig.COLOR_CORE_WHITE_GREEN_INT
          else DoomArcaneConfig.COLOR_EMERALD_ARCANE_INT
      }
    canvas.drawText(text, centerX, baselineY, emeraldOutline)

    // 6. Thinner, sharper 3-pass branching lightning strike + tiny sparks ONLY during active strike.
    if (clampedBolt > 0.05f) {
      drawSharpLightningStrike(
        canvas = canvas,
        textLeft = textLeft,
        textRight = textRight,
        centerY = centerY,
        textHeight = textHeight,
        scale = scale,
        intensity = clampedBolt,
        random = Random(seed),
      )
      drawSubtleSparks(
        canvas = canvas,
        textLeft = textLeft,
        textWidth = measuredTextWidth,
        centerY = centerY,
        textHeight = textHeight,
        scale = scale,
        alphaScale = clampedBolt,
      )
    }

    return bitmap
  }

  private fun drawQuickFadeGreenGlow(
    canvas: Canvas,
    centerX: Float,
    centerY: Float,
    textWidth: Float,
    textHeight: Float,
    glowIntensity: Float,
  ) {
    val radiusX = (textWidth * 0.48f).coerceAtLeast(16f)
    val radiusY = (textHeight * 0.85f).coerceAtLeast(10f)
    val innerAlpha = (74 * glowIntensity).toInt().coerceIn(0, 255)
    val midAlpha = (28 * glowIntensity).toInt().coerceIn(0, 255)

    canvas.save()
    canvas.scale(1f, radiusY / radiusX, centerX, centerY)
    val glowPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader =
          RadialGradient(
            centerX,
            centerY,
            radiusX,
            intArrayOf(
              Color.argb(innerAlpha, 0, 255, 102),
              Color.argb(midAlpha, 0, 180, 74),
              Color.TRANSPARENT,
            ),
            floatArrayOf(0f, 0.52f, 1f),
            Shader.TileMode.CLAMP,
          )
      }
    canvas.drawCircle(centerX, centerY, radiusX, glowPaint)
    canvas.restore()
  }

  private fun drawSharpLightningStrike(
    canvas: Canvas,
    textLeft: Float,
    textRight: Float,
    centerY: Float,
    textHeight: Float,
    scale: Float,
    intensity: Float,
    random: Random,
  ) {
    val span = textRight - textLeft
    val boltSegments =
      DoomLightningGenerator.generateBolt(
        startX = textLeft + span * 0.14f,
        startY = centerY - textHeight * 0.52f,
        endX = textLeft + span * 0.86f,
        endY = centerY + textHeight * 0.24f,
        displacement = textHeight * 0.44f,
        generations = 5,
        branchChance = 0.28f,
        maxBranchDepth = 1,
        random = random,
      )

    // Pass 1: Subtle, tighter faint emerald glow
    val wideGlowPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.MITER
        color = Color.argb((64 * intensity).toInt().coerceIn(0, 255), 0, 255, 102)
        maskFilter = BlurMaskFilter(2.1f * scale, BlurMaskFilter.Blur.NORMAL)
      }
    for (seg in boltSegments) {
      wideGlowPaint.strokeWidth = (if (seg.depth == 0) 2.7f else 1.5f) * scale
      canvas.drawLine(seg.x1, seg.y1, seg.x2, seg.y2, wideGlowPaint)
    }

    // Pass 2: Thinner, sharper emerald stroke
    val midGreenPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.BUTT
        strokeJoin = Paint.Join.MITER
        color = Color.argb((225 * intensity).toInt().coerceIn(0, 255), 0, 255, 102)
      }
    for (seg in boltSegments) {
      midGreenPaint.strokeWidth = (if (seg.depth == 0) 1.15f else 0.7f) * scale
      canvas.drawLine(seg.x1, seg.y1, seg.x2, seg.y2, midGreenPaint)
    }

    // Pass 3: Razor-thin white-green incandescent core
    val corePaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.BUTT
        strokeJoin = Paint.Join.MITER
        color = Color.argb((248 * intensity).toInt().coerceIn(0, 255), 230, 255, 240)
      }
    for (seg in boltSegments) {
      corePaint.strokeWidth = (if (seg.depth == 0) 0.52f else 0.34f) * scale
      canvas.drawLine(seg.x1, seg.y1, seg.x2, seg.y2, corePaint)
    }
  }

  private fun drawSubtleSparks(
    canvas: Canvas,
    textLeft: Float,
    textWidth: Float,
    centerY: Float,
    textHeight: Float,
    scale: Float,
    alphaScale: Float,
  ) {
    val stars =
      listOf(
        Triple(0.22f, -0.40f, 2.0f),
        Triple(0.49f, -0.46f, 2.4f),
        Triple(0.73f, 0.38f, 1.9f),
      )

    val haloPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.argb((110 * alphaScale).toInt().coerceIn(0, 255), 0, 255, 102)
        maskFilter = BlurMaskFilter(1.8f * scale, BlurMaskFilter.Blur.NORMAL)
      }
    val starPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.argb((235 * alphaScale).toInt().coerceIn(0, 255), 230, 255, 240)
      }

    for ((xFrac, yFrac, radiusDp) in stars) {
      val sx = textLeft + textWidth * xFrac
      val sy = centerY + textHeight * yFrac
      val r = radiusDp * scale
      canvas.drawCircle(sx, sy, r * 0.75f, haloPaint)

      val starPath =
        Path().apply {
          moveTo(sx, sy - r)
          quadTo(sx, sy, sx + r, sy)
          quadTo(sx, sy, sx, sy + r)
          quadTo(sx, sy, sx - r, sy)
          quadTo(sx, sy, sx, sy - r)
          close()
        }
      canvas.drawPath(starPath, starPaint)
    }
  }
}
