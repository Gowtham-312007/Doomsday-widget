package com.example.effects

import androidx.compose.ui.graphics.Color

/**
 * Easy-to-edit configuration constants for the Doctor Doom dark-green arcane lightning effect.
 * Shared across the tap-triggered Compose preview and the transparent RemoteViews widget renderer.
 */
object DoomArcaneConfig {
  // Custom decorative serif font bundled in app/src/main/assets/fonts/
  const val DECORATIVE_FONT_ASSET_PATH: String = "fonts/cinzel_decorative.ttf"

  // Preview stage backdrop palette (widget itself stays 100% transparent)
  val BackgroundNearBlack: Color = Color(0xFF050806)
  val VignetteEdge: Color = Color(0xE6020403)
  val MistGreenDeep: Color = Color(0x1E00A844)
  val MistGreenBright: Color = Color(0x1400FF66)

  // Arcane emerald & sharp lightning palette
  const val COLOR_EMERALD_ARCANE_INT: Int = 0xFF00FF66.toInt()
  const val COLOR_EMERALD_GLOW_INT: Int = 0xB800FF66.toInt()
  const val COLOR_EMERALD_WIDE_GLOW_INT: Int = 0x3D00FF66
  const val COLOR_EMERALD_MID_STROKE_INT: Int = 0xE000F060.toInt()
  const val COLOR_CORE_WHITE_GREEN_INT: Int = 0xFAE6FFF0.toInt()

  val EmeraldArcane: Color = Color(0xFF00FF66)
  val EmeraldMidStroke: Color = Color(0xFF1EFF7A)
  val CoreWhiteGreen: Color = Color(0xFFE6FFF0)
  val StrikeGlowFlashTint: Color = Color(0x3600FF66)

  // Dark forged metallic text fill gradient stops
  const val COLOR_DARK_METAL_TOP_INT: Int = 0xFF42524A.toInt()
  const val COLOR_DARK_METAL_UPPER_INT: Int = 0xFF1F2B25.toInt()
  const val COLOR_DARK_METAL_DEEP_INT: Int = 0xFF0A110D.toInt()
  const val COLOR_DARK_METAL_RIM_INT: Int = 0xFF2B3B33.toInt()

  val DarkMetalTop: Color = Color(0xFF42524A)
  val DarkMetalUpper: Color = Color(0xFF1F2B25)
  val DarkMetalDeep: Color = Color(0xFF0A110D)
  val DarkMetalRim: Color = Color(0xFF2B3B33)

  // One-shot tap-triggered strike timings (strictly under 1 second, no infinite loop)
  const val STRIKE_TOTAL_DURATION_MS: Long = 700L
  const val STRIKE_BOLT_DURATION_MS: Long = 260L
  const val STRIKE_GLOW_FADE_MS: Long = 520L
  const val STRIKE_SHAKE_DURATION_MS: Long = 160L

  // Widget one-shot frame step timestamps (all strictly < 1000ms)
  const val WIDGET_STEP_AFTERSHOCK_MS: Long = 200L
  const val WIDGET_STEP_FADE_GLOW_MS: Long = 440L
  const val WIDGET_STEP_IDLE_RESET_MS: Long = 700L

  // Occasional tap cooldown so rapid taps never become continuous or distracting
  const val STRIKE_COOLDOWN_MS: Long = 1_500L

  // Outward burst particle counts on strike
  const val STRIKE_SPARK_COUNT: Int = 18
  const val STRIKE_DEBRIS_COUNT: Int = 8
}
