package com.example.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import com.example.countdown.CountdownCalculator

/**
 * Low-power, non-wakeup, inexact scheduler for best-effort minute refreshes while awake.
 *
 * Uses [AlarmManager.ELAPSED_REALTIME] (never WAKEUP) and [AlarmManager.set] (inexact since
 * API 19), requiring zero permissions and never waking the device from sleep or Doze.
 */
object WidgetUpdateScheduler {
  const val ACTION_REFRESH_COUNTDOWN = "com.example.action.REFRESH_COUNTDOWN"
  private const val REQUEST_CODE_REFRESH = 17122026

  fun scheduleNextInexactUpdate(
    context: Context,
    nowEpochMillis: Long = System.currentTimeMillis(),
    elapsedRealtimeMillis: Long = SystemClock.elapsedRealtime(),
  ) {
    val state = CountdownCalculator.calculateRemaining(nowEpochMillis)
    if (state.isTargetReached) {
      cancelScheduledUpdates(context)
      return
    }

    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
    val delayMillis = CountdownCalculator.millisUntilNextMinuteBoundary(nowEpochMillis)
    val triggerAtElapsed = elapsedRealtimeMillis + delayMillis

    alarmManager.set(
      AlarmManager.ELAPSED_REALTIME,
      triggerAtElapsed,
      buildRefreshPendingIntent(context),
    )
  }

  fun cancelScheduledUpdates(context: Context) {
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
    alarmManager.cancel(buildRefreshPendingIntent(context))
  }

  internal fun buildRefreshPendingIntent(context: Context): PendingIntent {
    val intent =
      Intent(context, ArrivalOfDoomWidgetProvider::class.java).apply {
        action = ACTION_REFRESH_COUNTDOWN
      }
    return PendingIntent.getBroadcast(
      context,
      REQUEST_CODE_REFRESH,
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
  }
}
