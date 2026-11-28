package com.example.ui

import android.os.SystemClock
import android.provider.Settings
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.countdown.CountdownState
import com.example.effects.DoomArcaneConfig
import com.example.effects.DoomLightningGenerator
import com.example.effects.LightningSegment
import com.example.ui.theme.CinzelDecorativeFontFamily
import com.example.ui.theme.MetallicSilverGlow
import com.example.ui.theme.PolishedSilver
import com.example.ui.theme.PolishedSilverBase
import com.example.ui.theme.PolishedSilverBright
import com.example.ui.theme.PolishedSilverMid
import com.example.ui.theme.ShadowScrim
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

private data class StrikeParticle(
  var x: Float,
  var y: Float,
  var vx: Float,
  var vy: Float,
  var life: Float,
  val maxLife: Float,
  val sizePx: Float,
  val isDebris: Boolean,
)

/**
 * Tap-triggered one-shot Doctor Doom arcane preview stage for the transparent countdown widget.
 *
 * - No infinite loop: completely idle at 0fps until the user taps "DOOMSDAY COUNTDOWN".
 * - Runs a single sharp, thinner 3-pass branching lightning strike with a subtle green glow
 *   that fades quickly—finishing strictly under 1 second (700ms) and stopping immediately.
 * - Occasional cooldown prevents rapid distracting repeats.
 * - Respects Android reduced-motion settings by disabling shake and flash.
 */
@Composable
fun DoomArcanePreviewStage(
  countdown: CountdownState,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val reducedMotion =
    remember(context) {
      runCatching {
          Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f,
          ) == 0f
        }
        .getOrDefault(false)
    }

  val widgetAccessibilityLabel =
    stringResource(
      R.string.widget_content_description,
      countdown.formattedDays,
      countdown.formattedHours,
      countdown.formattedMinutes,
    )

  var stageSize by remember { mutableStateOf(IntSize.Zero) }
  var strikeTriggerId by remember { mutableIntStateOf(0) }
  var lastTapElapsedMs by remember { mutableLongStateOf(-DoomArcaneConfig.STRIKE_COOLDOWN_MS) }

  var activeBolt by remember { mutableStateOf<List<LightningSegment>>(emptyList()) }
  var boltAlpha by remember { mutableFloatStateOf(0f) }
  var quickGreenGlow by remember { mutableFloatStateOf(0f) }
  var shakeOffsetX by remember { mutableFloatStateOf(0f) }
  var shakeOffsetY by remember { mutableFloatStateOf(0f) }
  var particlesVersion by remember { mutableIntStateOf(0) }
  val strikeParticles = remember { mutableListOf<StrikeParticle>() }
  val rng = remember { Random(System.nanoTime()) }

  // One-shot animation launched ONLY when tapped; terminates cleanly at 700ms (< 1s).
  LaunchedEffect(strikeTriggerId) {
    if (strikeTriggerId == 0 || stageSize.width <= 0 || stageSize.height <= 0) return@LaunchedEffect

    val widthPx = stageSize.width.toFloat()
    val heightPx = stageSize.height.toFloat()
    val targetX = widthPx * (0.28f + rng.nextFloat() * 0.44f)
    val targetY = heightPx * 0.30f
    val startX =
      (targetX + (rng.nextFloat() * 2f - 1f) * widthPx * 0.18f).coerceIn(16f, widthPx - 16f)

    activeBolt =
      DoomLightningGenerator.generateBolt(
        startX = startX,
        startY = 0f,
        endX = targetX,
        endY = targetY,
        displacement = (widthPx * 0.08f).coerceIn(18f, 44f),
        generations = 5,
        branchChance = 0.30f,
        maxBranchDepth = 2,
        random = rng,
      )

    strikeParticles.clear()
    repeat(DoomArcaneConfig.STRIKE_SPARK_COUNT) {
      val angle = rng.nextFloat() * 2f * PI.toFloat()
      val speed = 80f + rng.nextFloat() * 200f
      val life = 0.28f + rng.nextFloat() * 0.34f
      strikeParticles.add(
        StrikeParticle(
          x = targetX,
          y = targetY,
          vx = cos(angle) * speed,
          vy = sin(angle) * speed - 25f,
          life = life,
          maxLife = life,
          sizePx = 1.6f + rng.nextFloat() * 2.0f,
          isDebris = false,
        )
      )
    }
    repeat(DoomArcaneConfig.STRIKE_DEBRIS_COUNT) {
      val angle = rng.nextFloat() * 2f * PI.toFloat()
      val speed = 30f + rng.nextFloat() * 85f
      val life = 0.35f + rng.nextFloat() * 0.30f
      strikeParticles.add(
        StrikeParticle(
          x = targetX + (rng.nextFloat() * 2f - 1f) * 20f,
          y = targetY + (rng.nextFloat() * 2f - 1f) * 8f,
          vx = cos(angle) * speed,
          vy = sin(angle) * speed - 15f,
          life = life,
          maxLife = life,
          sizePx = 2.6f + rng.nextFloat() * 3.0f,
          isDebris = true,
        )
      )
    }

    val totalDurationSec = DoomArcaneConfig.STRIKE_TOTAL_DURATION_MS / 1000f
    val boltDurationSec = DoomArcaneConfig.STRIKE_BOLT_DURATION_MS / 1000f
    val glowFadeSec = DoomArcaneConfig.STRIKE_GLOW_FADE_MS / 1000f
    val shakeDurationSec = DoomArcaneConfig.STRIKE_SHAKE_DURATION_MS / 1000f

    var startNanos = 0L
    var prevNanos = 0L

    while (true) {
      var finished = false
      withFrameNanos { frameNanos ->
        if (startNanos == 0L) {
          startNanos = frameNanos
          prevNanos = frameNanos
        }
        val elapsedSec = (frameNanos - startNanos) / 1_000_000_000f
        val dtSec = ((frameNanos - prevNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
        prevNanos = frameNanos

        if (elapsedSec >= totalDurationSec) {
          finished = true
          return@withFrameNanos
        }

        // Sharp quick bolt fade
        boltAlpha =
          if (elapsedSec < boltDurationSec) {
            (1f - elapsedSec / boltDurationSec).pow(1.4f).coerceIn(0f, 1f)
          } else {
            0f
          }

        // Subtle green glow with fast exponential fade-out
        quickGreenGlow =
          if (elapsedSec < glowFadeSec) {
            (1f - elapsedSec / glowFadeSec).pow(2.0f).coerceIn(0f, 1f)
          } else {
            0f
          }

        // Brief damped micro-shake (disabled if reduced motion is active)
        if (!reducedMotion && elapsedSec < shakeDurationSec) {
          val mag = (1f - elapsedSec / shakeDurationSec) * 4.5f
          shakeOffsetX = (rng.nextFloat() * 2f - 1f) * mag
          shakeOffsetY = (rng.nextFloat() * 2f - 1f) * mag
        } else {
          shakeOffsetX = 0f
          shakeOffsetY = 0f
        }

        val iter = strikeParticles.iterator()
        while (iter.hasNext()) {
          val p = iter.next()
          p.life -= dtSec
          if (p.life <= 0f) {
            iter.remove()
          } else {
            p.x += p.vx * dtSec
            p.y += p.vy * dtSec
            if (p.isDebris) {
              p.vx *= 0.94f
              p.vy = p.vy * 0.94f - 12f * dtSec
            } else {
              p.vx *= 0.92f
              p.vy += 220f * dtSec
            }
          }
        }
        particlesVersion++
      }
      if (finished) break
    }

    // Stop animation immediately and reset cleanly to calm resting state
    activeBolt = emptyList()
    boltAlpha = 0f
    quickGreenGlow = 0f
    shakeOffsetX = 0f
    shakeOffsetY = 0f
    strikeParticles.clear()
    particlesVersion++
  }

  Box(
    modifier =
      modifier
        .fillMaxWidth()
        .heightIn(min = 196.dp)
        .clip(RoundedCornerShape(20.dp))
        .background(DoomArcaneConfig.BackgroundNearBlack)
        .onSizeChanged { stageSize = it }
        .offset { IntOffset(shakeOffsetX.roundToInt(), shakeOffsetY.roundToInt()) }
        .testTag("widget_preview_stage"),
    contentAlignment = Alignment.Center,
  ) {
    // Calm near-black atmospheric backdrop with faint green mist & vignette (0fps when idle)
    Canvas(modifier = Modifier.fillMaxSize()) {
      val w = size.width
      val h = size.height
      if (w <= 0f || h <= 0f) return@Canvas

      drawCircle(
        brush =
          Brush.radialGradient(
            colors = listOf(DoomArcaneConfig.MistGreenDeep, Color.Transparent),
            center = Offset(w * 0.34f, h * 0.85f),
            radius = w * 0.50f,
          ),
        radius = w * 0.50f,
        center = Offset(w * 0.34f, h * 0.85f),
      )

      drawCircle(
        brush =
          Brush.radialGradient(
            colors = listOf(DoomArcaneConfig.MistGreenBright, Color.Transparent),
            center = Offset(w * 0.68f, h * 0.82f),
            radius = w * 0.44f,
          ),
        radius = w * 0.44f,
        center = Offset(w * 0.68f, h * 0.82f),
      )

      // Dark vignette
      drawRect(
        brush =
          Brush.radialGradient(
            colors = listOf(Color.Transparent, DoomArcaneConfig.VignetteEdge),
            center = Offset(w * 0.5f, h * 0.5f),
            radius = (w * 0.68f).coerceAtLeast(h * 0.75f),
          )
      )
    }

    // Transparent Widget Preview Content (no card, no border, 100% transparent root)
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .background(Color.Transparent)
          .padding(horizontal = 16.dp, vertical = 24.dp)
          .semantics(mergeDescendants = true) { contentDescription = widgetAccessibilityLabel }
          .testTag("widget_preview_transparent_root"),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
    ) {
      DoomArcaneHeadingText(
        text = stringResource(R.string.widget_heading),
        fontSizeSp = 14.5f,
        letterSpacingSp = 2.0f,
        glowIntensity = quickGreenGlow,
        strikeBoost = boltAlpha,
        modifier =
          Modifier.heightIn(min = 48.dp)
            .clickable(
              interactionSource = remember { MutableInteractionSource() },
              indication = null,
            ) {
              val nowElapsed = SystemClock.elapsedRealtime()
              if (nowElapsed - lastTapElapsedMs >= DoomArcaneConfig.STRIKE_COOLDOWN_MS) {
                lastTapElapsedMs = nowElapsed
                strikeTriggerId++
              }
            }
            .testTag("preview_widget_heading"),
      )

      Spacer(modifier = Modifier.height(8.dp))

      Row(
        horizontalArrangement = Arrangement.spacedBy(24.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        PreviewMetallicCountdownUnit(
          value = countdown.formattedDays,
          label = stringResource(R.string.widget_label_days),
          valueTag = "preview_days_value",
        )
        PreviewMetallicCountdownUnit(
          value = countdown.formattedHours,
          label = stringResource(R.string.widget_label_hours),
          valueTag = "preview_hours_value",
        )
        PreviewMetallicCountdownUnit(
          value = countdown.formattedMinutes,
          label = stringResource(R.string.widget_label_minutes),
          valueTag = "preview_minutes_value",
        )
      }
    }

    // Foreground Canvas Layer: thinner, sharper 3-pass lightning bolt + quick-fading green glow
    Canvas(modifier = Modifier.fillMaxSize()) {
      @Suppress("UNUSED_VARIABLE")
      val triggerRedraw = particlesVersion

      // Subtle green radial glow that fades quickly after the strike
      if (!reducedMotion && quickGreenGlow > 0.01f) {
        drawCircle(
          brush =
            Brush.radialGradient(
              colors =
                listOf(
                  DoomArcaneConfig.EmeraldArcane.copy(alpha = 0.24f * quickGreenGlow),
                  Color.Transparent,
                ),
              center = Offset(size.width * 0.5f, size.height * 0.30f),
              radius = size.width * 0.45f,
            ),
          radius = size.width * 0.45f,
          center = Offset(size.width * 0.5f, size.height * 0.30f),
        )
      }

      if (activeBolt.isNotEmpty() && boltAlpha > 0.01f) {
        // Pass 1: Subtle tight green outer glow
        for (seg in activeBolt) {
          drawLine(
            color =
              DoomArcaneConfig.EmeraldArcane.copy(
                alpha = (0.24f * boltAlpha * seg.intensity).coerceIn(0f, 1f)
              ),
            start = Offset(seg.x1, seg.y1),
            end = Offset(seg.x2, seg.y2),
            strokeWidth = (if (seg.depth == 0) 5.5.dp else 3.2.dp).toPx(),
            cap = StrokeCap.Round,
          )
        }
        // Pass 2: Thinner, sharper emerald stroke
        for (seg in activeBolt) {
          drawLine(
            color =
              DoomArcaneConfig.EmeraldMidStroke.copy(
                alpha = (0.88f * boltAlpha * seg.intensity).coerceIn(0f, 1f)
              ),
            start = Offset(seg.x1, seg.y1),
            end = Offset(seg.x2, seg.y2),
            strokeWidth = (if (seg.depth == 0) 2.0.dp else 1.1.dp).toPx(),
            cap = StrokeCap.Butt,
          )
        }
        // Pass 3: Razor-thin white-green core
        for (seg in activeBolt) {
          drawLine(
            color =
              DoomArcaneConfig.CoreWhiteGreen.copy(
                alpha = (0.98f * boltAlpha * seg.intensity).coerceIn(0f, 1f)
              ),
            start = Offset(seg.x1, seg.y1),
            end = Offset(seg.x2, seg.y2),
            strokeWidth = (if (seg.depth == 0) 0.85.dp else 0.5.dp).toPx(),
            cap = StrokeCap.Butt,
          )
        }
      }

      // Brief outward sparks & subtle floating debris
      for (p in strikeParticles) {
        val ratio = (p.life / p.maxLife).coerceIn(0f, 1f)
        if (p.isDebris) {
          drawRect(
            color = DoomArcaneConfig.DarkMetalTop.copy(alpha = ratio * 0.75f),
            topLeft = Offset(p.x - p.sizePx * 0.5f, p.y - p.sizePx * 0.5f),
            size = Size(p.sizePx, p.sizePx * 0.7f),
          )
          drawRect(
            color = DoomArcaneConfig.EmeraldArcane.copy(alpha = ratio * 0.65f),
            topLeft = Offset(p.x - p.sizePx * 0.5f, p.y - p.sizePx * 0.5f),
            size = Size(p.sizePx, p.sizePx * 0.7f),
            style = Stroke(width = 0.8f),
          )
        } else {
          drawCircle(
            color = DoomArcaneConfig.EmeraldArcane.copy(alpha = ratio * 0.45f),
            radius = p.sizePx * 1.6f,
            center = Offset(p.x, p.y),
          )
          drawCircle(
            color = DoomArcaneConfig.CoreWhiteGreen.copy(alpha = ratio),
            radius = p.sizePx * 0.65f,
            center = Offset(p.x, p.y),
          )
        }
      }
    }
  }
}

/**
 * Dark forged metallic text fill with an emerald (#00FF66) glowing outline and subtle green glow
 * that surges briefly on strike and fades quickly back to resting state.
 */
@Composable
fun DoomArcaneHeadingText(
  text: String,
  fontSizeSp: Float,
  letterSpacingSp: Float,
  glowIntensity: Float = 0f,
  strikeBoost: Float = 0f,
  modifier: Modifier = Modifier,
) {
  val metallicFillBrush =
    Brush.verticalGradient(
      colors =
        if (strikeBoost > 0.35f) {
          listOf(
            DoomArcaneConfig.CoreWhiteGreen.copy(alpha = (0.35f + strikeBoost * 0.45f).coerceAtMost(0.8f)),
            DoomArcaneConfig.EmeraldArcane.copy(alpha = 0.48f),
            DoomArcaneConfig.DarkMetalUpper,
            DoomArcaneConfig.DarkMetalRim,
          )
        } else {
          listOf(
            DoomArcaneConfig.DarkMetalTop,
            DoomArcaneConfig.DarkMetalUpper,
            DoomArcaneConfig.DarkMetalDeep,
            DoomArcaneConfig.DarkMetalRim,
          )
        }
    )

  Box(
    modifier = modifier.padding(horizontal = 8.dp, vertical = 6.dp),
    contentAlignment = Alignment.Center,
  ) {
    // 1. Subtle black grounding shadow for crisp legibility over varying wallpapers
    Text(
      text = text,
      style =
        TextStyle(
          fontFamily = CinzelDecorativeFontFamily,
          fontWeight = FontWeight.Bold,
          fontSize = fontSizeSp.sp,
          letterSpacing = letterSpacingSp.sp,
          color = Color.Transparent,
          shadow = Shadow(color = ShadowScrim, offset = Offset(0f, 2f), blurRadius = 6f),
        ),
      textAlign = TextAlign.Center,
      maxLines = 1,
    )

    // 2. Subtle emerald (#00FF66) arcane outer glow (surges briefly on tap and fades quickly)
    Text(
      text = text,
      style =
        TextStyle(
          fontFamily = CinzelDecorativeFontFamily,
          fontWeight = FontWeight.Bold,
          fontSize = fontSizeSp.sp,
          letterSpacing = letterSpacingSp.sp,
          color = DoomArcaneConfig.EmeraldArcane.copy(alpha = (0.55f + 0.42f * glowIntensity).coerceIn(0.4f, 1f)),
          shadow =
            Shadow(
              color = DoomArcaneConfig.EmeraldArcane.copy(alpha = (0.50f + 0.45f * glowIntensity).coerceIn(0.4f, 1f)),
              offset = Offset.Zero,
              blurRadius = 10f + glowIntensity * 14f,
            ),
        ),
      textAlign = TextAlign.Center,
      maxLines = 1,
    )

    // 3. Dark forged metallic interior fill
    Text(
      text = text,
      style =
        TextStyle(
          fontFamily = CinzelDecorativeFontFamily,
          fontWeight = FontWeight.Bold,
          fontSize = fontSizeSp.sp,
          letterSpacing = letterSpacingSp.sp,
          brush = metallicFillBrush,
        ),
      textAlign = TextAlign.Center,
      maxLines = 1,
    )

    // 4. Crisp emerald (#00FF66) arcane outline stroke
    Text(
      text = text,
      style =
        TextStyle(
          fontFamily = CinzelDecorativeFontFamily,
          fontWeight = FontWeight.Bold,
          fontSize = fontSizeSp.sp,
          letterSpacing = letterSpacingSp.sp,
          color =
            if (strikeBoost > 0.45f) DoomArcaneConfig.CoreWhiteGreen
            else DoomArcaneConfig.EmeraldArcane,
          drawStyle = Stroke(width = 1.5f),
        ),
      textAlign = TextAlign.Center,
      maxLines = 1,
    )
  }
}

@Composable
private fun PreviewMetallicCountdownUnit(
  value: String,
  label: String,
  valueTag: String,
) {
  val metallicSilverBrush =
    Brush.verticalGradient(
      colors =
        listOf(
          PolishedSilverBright,
          PolishedSilver,
          PolishedSilverMid,
          PolishedSilver,
          PolishedSilverBase,
        )
    )

  Column(horizontalAlignment = Alignment.CenterHorizontally) {
    Box(contentAlignment = Alignment.Center) {
      // Subtle black drop shadow layer for legibility across varying wallpapers
      Text(
        text = value,
        style =
          TextStyle(
            fontFamily = CinzelDecorativeFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 35.sp,
            lineHeight = 38.sp,
            color = Color.Transparent,
            shadow = Shadow(color = ShadowScrim, offset = Offset(0f, 2.5f), blurRadius = 6f),
          ),
      )

      // Subtle cool-chrome metallic outer glow layer
      Text(
        text = value,
        style =
          TextStyle(
            fontFamily = CinzelDecorativeFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 35.sp,
            lineHeight = 38.sp,
            color = PolishedSilver,
            shadow = Shadow(color = MetallicSilverGlow, offset = Offset.Zero, blurRadius = 14f),
          ),
      )

      // Polished shiny silver metallic gradient fill
      Text(
        text = value,
        style =
          TextStyle(
            fontFamily = CinzelDecorativeFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 35.sp,
            lineHeight = 38.sp,
            brush = metallicSilverBrush,
          ),
        modifier = Modifier.testTag(valueTag),
      )
    }
    Spacer(modifier = Modifier.height(2.dp))
    Text(
      text = label,
      style =
        TextStyle(
          fontFamily = CinzelDecorativeFontFamily,
          fontWeight = FontWeight.Bold,
          fontSize = 9.sp,
          letterSpacing = 1.8.sp,
          color = PolishedSilverMid,
          shadow = Shadow(color = ShadowScrim, offset = Offset(0f, 1.5f), blurRadius = 4f),
        ),
    )
  }
}
