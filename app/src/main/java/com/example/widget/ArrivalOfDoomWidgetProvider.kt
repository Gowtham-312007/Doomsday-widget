package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.countdown.CountdownCalculator
import com.example.countdown.CountdownState
import com.example.effects.DoomArcaneConfig
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

/**
 * Standard Android AppWidgetProvider rendering the fully transparent Doomsday Countdown
 * widget using RemoteViews.
 *
 * Strike behavior:
 * - Triggered ONLY when the user taps "DOOMSDAY COUNTDOWN" on the widget (with a short
 *   cooldown so it stays occasional and non-distracting).
 * - Runs a single one-shot sequence strictly under 1 second (700ms total) using goAsync()
 *   with zero background services, zero wake locks, and zero infinite loops.
 * - Immediately stops and returns to the calm resting state as soon as the sequence finishes.
 */
class ArrivalOfDoomWidgetProvider : AppWidgetProvider() {

  override fun onUpdate(
    context: Context,
    appWidgetManager: AppWidgetManager,
    appWidgetIds: IntArray,
  ) {
    updateWidgets(context, appWidgetManager, appWidgetIds)
  }

  override fun onAppWidgetOptionsChanged(
    context: Context,
    appWidgetManager: AppWidgetManager,
    appWidgetId: Int,
    newOptions: Bundle,
  ) {
    updateWidgets(context, appWidgetManager, intArrayOf(appWidgetId))
  }

  override fun onEnabled(context: Context) {
    super.onEnabled(context)
    updateAllWidgets(context)
  }

  override fun onDeleted(context: Context, appWidgetIds: IntArray) {
    super.onDeleted(context, appWidgetIds)
    val remainingIds = getActiveWidgetIds(context)
    if (remainingIds.isEmpty()) {
      WidgetUpdateScheduler.cancelScheduledUpdates(context)
    }
  }

  override fun onDisabled(context: Context) {
    super.onDisabled(context)
    WidgetUpdateScheduler.cancelScheduledUpdates(context)
  }

  override fun onReceive(context: Context, intent: Intent) {
    super.onReceive(context, intent)
    when (intent.action) {
      ACTION_MANUAL_STRIKE -> handleTapTriggeredStrike(context)
      WidgetUpdateScheduler.ACTION_REFRESH_COUNTDOWN,
      Intent.ACTION_TIME_CHANGED,
      Intent.ACTION_TIMEZONE_CHANGED,
      Intent.ACTION_DATE_CHANGED -> updateAllWidgets(context)
    }
  }

  /**
   * Executes a single one-shot (< 1s) lightning strike + quick fading green glow on tap,
   * using BroadcastReceiver.goAsync() without starting any background service or loop.
   */
  private fun handleTapTriggeredStrike(context: Context) {
    val nowElapsed = SystemClock.elapsedRealtime()
    val lastStrike = lastStrikeElapsedMs.get()
    if (nowElapsed - lastStrike < DoomArcaneConfig.STRIKE_COOLDOWN_MS) {
      return
    }
    if (!isStrikeRunning.compareAndSet(false, true)) {
      return
    }
    lastStrikeElapsedMs.set(nowElapsed)

    val appContext = context.applicationContext
    val widgetIds = getActiveWidgetIds(appContext)
    if (widgetIds.isEmpty()) {
      isStrikeRunning.set(false)
      return
    }

    val reducedMotion = isReducedMotionEnabled(appContext)
    val strikeSeed = System.currentTimeMillis()

    if (reducedMotion) {
      // Respect reduced motion: brief subtle green glow only (no flash/bolt), settles at 440ms.
      val pendingResult = goAsync()
      val handler = Handler(Looper.getMainLooper())
      updateAllWidgets(appContext, boltIntensity = 0f, glowIntensity = 0.45f, strikeSeed = strikeSeed)
      handler.postDelayed(
        {
          try {
            updateAllWidgets(appContext, boltIntensity = 0f, glowIntensity = 0f)
          } finally {
            isStrikeRunning.set(false)
            pendingResult?.finish()
          }
        },
        DoomArcaneConfig.WIDGET_STEP_FADE_GLOW_MS,
      )
      return
    }

    val pendingResult = goAsync()
    val handler = Handler(Looper.getMainLooper())

    // t = 0ms: Thinner, sharper lightning strike + subtle green glow
    updateAllWidgets(appContext, boltIntensity = 1.0f, glowIntensity = 1.0f, strikeSeed = strikeSeed)

    // t = 200ms: Quick fading aftershock fork + receding green glow
    handler.postDelayed(
      {
        updateAllWidgets(
          appContext,
          boltIntensity = 0.42f,
          glowIntensity = 0.55f,
          strikeSeed = strikeSeed + 31L,
        )
      },
      DoomArcaneConfig.WIDGET_STEP_AFTERSHOCK_MS,
    )

    // t = 440ms: Bolt gone, subtle green glow fading out quickly
    handler.postDelayed(
      {
        updateAllWidgets(
          appContext,
          boltIntensity = 0f,
          glowIntensity = 0.20f,
          strikeSeed = strikeSeed,
        )
      },
      DoomArcaneConfig.WIDGET_STEP_FADE_GLOW_MS,
    )

    // t = 700ms (< 1s): Animation finishes immediately -> clean resting state, release receiver
    handler.postDelayed(
      {
        try {
          updateAllWidgets(appContext, boltIntensity = 0f, glowIntensity = 0f)
        } finally {
          isStrikeRunning.set(false)
          pendingResult?.finish()
        }
      },
      DoomArcaneConfig.WIDGET_STEP_IDLE_RESET_MS,
    )
  }

  companion object {
    const val ACTION_MANUAL_STRIKE = "com.example.action.MANUAL_LIGHTNING_STRIKE"
    private const val REQUEST_CODE_OPEN_APP = 17122027
    private const val REQUEST_CODE_MANUAL_STRIKE = 17122028

    private val isStrikeRunning = AtomicBoolean(false)
    private val lastStrikeElapsedMs = AtomicLong(-DoomArcaneConfig.STRIKE_COOLDOWN_MS)

    internal fun resetStrikeCooldownForTests() {
      isStrikeRunning.set(false)
      lastStrikeElapsedMs.set(-DoomArcaneConfig.STRIKE_COOLDOWN_MS)
    }

    fun getActiveWidgetIds(context: Context): IntArray {
      val manager = AppWidgetManager.getInstance(context)
      val component = ComponentName(context, ArrivalOfDoomWidgetProvider::class.java)
      return manager.getAppWidgetIds(component)
    }

    fun updateAllWidgets(
      context: Context,
      nowEpochMillis: Long = System.currentTimeMillis(),
      boltIntensity: Float = 0f,
      glowIntensity: Float = 0f,
      strikeSeed: Long = 17122026L,
    ) {
      val manager = AppWidgetManager.getInstance(context)
      val widgetIds = getActiveWidgetIds(context)
      if (widgetIds.isEmpty()) {
        WidgetUpdateScheduler.cancelScheduledUpdates(context)
        return
      }
      updateWidgets(context, manager, widgetIds, nowEpochMillis, boltIntensity, glowIntensity, strikeSeed)
    }

    fun updateWidgets(
      context: Context,
      appWidgetManager: AppWidgetManager,
      appWidgetIds: IntArray,
      nowEpochMillis: Long = System.currentTimeMillis(),
      boltIntensity: Float = 0f,
      glowIntensity: Float = 0f,
      strikeSeed: Long = 17122026L,
    ) {
      if (appWidgetIds.isEmpty()) {
        WidgetUpdateScheduler.cancelScheduledUpdates(context)
        return
      }

      val countdown = CountdownCalculator.calculateRemaining(nowEpochMillis)
      for (appWidgetId in appWidgetIds) {
        val options = appWidgetManager.getAppWidgetOptions(appWidgetId)
        val minWidthDp = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 240)
        val views =
          buildRemoteViews(
            context = context,
            countdown = countdown,
            minWidthDp = minWidthDp,
            boltIntensity = boltIntensity,
            glowIntensity = glowIntensity,
            strikeSeed = strikeSeed,
          )
        appWidgetManager.updateAppWidget(appWidgetId, views)
      }

      if (countdown.isTargetReached) {
        WidgetUpdateScheduler.cancelScheduledUpdates(context)
      } else {
        WidgetUpdateScheduler.scheduleNextInexactUpdate(context, nowEpochMillis)
      }
    }

    fun buildRemoteViews(
      context: Context,
      countdown: CountdownState,
      minWidthDp: Int = 240,
      boltIntensity: Float = 0f,
      glowIntensity: Float = 0f,
      strikeSeed: Long = 17122026L,
    ): RemoteViews {
      val views = RemoteViews(context.packageName, R.layout.widget_arrival_of_doom)

      val headingText = context.getString(R.string.widget_heading)
      views.setTextViewText(R.id.widget_heading, headingText)
      views.setTextViewText(R.id.widget_days_value, countdown.formattedDays)
      views.setTextViewText(R.id.widget_hours_value, countdown.formattedHours)
      views.setTextViewText(R.id.widget_minutes_value, countdown.formattedMinutes)
      views.setTextViewText(R.id.widget_days_label, context.getString(R.string.widget_label_days))
      views.setTextViewText(R.id.widget_hours_label, context.getString(R.string.widget_label_hours))
      views.setTextViewText(
        R.id.widget_minutes_label,
        context.getString(R.string.widget_label_minutes),
      )

      // Scale typography gracefully when resized horizontally on home or lock screen.
      val (headingSp, valueSp, labelSp) =
        when {
          minWidthDp in 1..209 -> Triple(11f, 26f, 8f)
          minWidthDp >= 320 -> Triple(15f, 40f, 10f)
          else -> Triple(13f, 34f, 9f)
        }
      views.setTextViewTextSize(R.id.widget_heading, TypedValue.COMPLEX_UNIT_SP, headingSp)
      views.setTextViewTextSize(R.id.widget_days_value, TypedValue.COMPLEX_UNIT_SP, valueSp)
      views.setTextViewTextSize(R.id.widget_hours_value, TypedValue.COMPLEX_UNIT_SP, valueSp)
      views.setTextViewTextSize(R.id.widget_minutes_value, TypedValue.COMPLEX_UNIT_SP, valueSp)
      views.setTextViewTextSize(R.id.widget_days_label, TypedValue.COMPLEX_UNIT_SP, labelSp)
      views.setTextViewTextSize(R.id.widget_hours_label, TypedValue.COMPLEX_UNIT_SP, labelSp)
      views.setTextViewTextSize(R.id.widget_minutes_label, TypedValue.COMPLEX_UNIT_SP, labelSp)

      // Render dark-metallic #00FF66 outlined decorative serif heading onto a transparent bitmap.
      val spellBitmap =
        runCatching {
            DoomSpellTextRenderer.renderSpellHeadingBitmap(
              context = context,
              text = headingText,
              textSizeSp = headingSp,
              maxWidthDp = minWidthDp.coerceAtLeast(180),
              seed = strikeSeed,
              boltIntensity = boltIntensity,
              glowIntensity = glowIntensity,
            )
          }
          .getOrNull()
      if (spellBitmap != null) {
        views.setImageViewBitmap(R.id.widget_heading_spell, spellBitmap)
        views.setContentDescription(R.id.widget_heading_spell, headingText)
        views.setViewVisibility(R.id.widget_heading_spell, View.VISIBLE)
        views.setViewVisibility(R.id.widget_heading, View.GONE)
      } else {
        views.setViewVisibility(R.id.widget_heading_spell, View.GONE)
        views.setViewVisibility(R.id.widget_heading, View.VISIBLE)
      }

      bindMetallicNumeral(
        context = context,
        views = views,
        valueText = countdown.formattedDays,
        textSizeSp = valueSp,
        imageViewId = R.id.widget_days_glow,
        fallbackTextViewId = R.id.widget_days_value,
      )
      bindMetallicNumeral(
        context = context,
        views = views,
        valueText = countdown.formattedHours,
        textSizeSp = valueSp,
        imageViewId = R.id.widget_hours_glow,
        fallbackTextViewId = R.id.widget_hours_value,
      )
      bindMetallicNumeral(
        context = context,
        views = views,
        valueText = countdown.formattedMinutes,
        textSizeSp = valueSp,
        imageViewId = R.id.widget_minutes_glow,
        fallbackTextViewId = R.id.widget_minutes_value,
      )

      views.setContentDescription(
        R.id.widget_root,
        context.getString(
          R.string.widget_content_description,
          countdown.formattedDays,
          countdown.formattedHours,
          countdown.formattedMinutes,
        ),
      )

      // Tapping the heading triggers a single sub-second lightning strike on the widget.
      val manualStrikeIntent =
        Intent(context, ArrivalOfDoomWidgetProvider::class.java).apply {
          action = ACTION_MANUAL_STRIKE
        }
      val manualStrikePendingIntent =
        PendingIntent.getBroadcast(
          context,
          REQUEST_CODE_MANUAL_STRIKE,
          manualStrikeIntent,
          PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
      views.setOnClickPendingIntent(R.id.widget_heading_container, manualStrikePendingIntent)

      // Tapping the countdown numbers opens the minimal setup screen.
      val openAppIntent =
        Intent(context, MainActivity::class.java).apply {
          flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
      val openAppPendingIntent =
        PendingIntent.getActivity(
          context,
          REQUEST_CODE_OPEN_APP,
          openAppIntent,
          PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
      views.setOnClickPendingIntent(R.id.widget_countdown_row, openAppPendingIntent)

      return views
    }

    private fun isReducedMotionEnabled(context: Context): Boolean {
      return runCatching {
          Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f,
          ) == 0f
        }
        .getOrDefault(false)
    }

    private fun bindMetallicNumeral(
      context: Context,
      views: RemoteViews,
      valueText: String,
      textSizeSp: Float,
      imageViewId: Int,
      fallbackTextViewId: Int,
    ) {
      val bitmap =
        runCatching {
            DoomSpellTextRenderer.renderMetallicNumeralBitmap(
              context = context,
              text = valueText,
              textSizeSp = textSizeSp,
            )
          }
          .getOrNull()
      if (bitmap != null) {
        views.setImageViewBitmap(imageViewId, bitmap)
        views.setContentDescription(imageViewId, valueText)
        views.setViewVisibility(imageViewId, View.VISIBLE)
        views.setViewVisibility(fallbackTextViewId, View.GONE)
      } else {
        views.setViewVisibility(imageViewId, View.GONE)
        views.setViewVisibility(fallbackTextViewId, View.VISIBLE)
      }
    }
  }
}
