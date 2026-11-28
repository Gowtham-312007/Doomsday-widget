package com.example.countdown

import java.util.Calendar
import java.util.GregorianCalendar
import java.util.Locale
import java.util.TimeZone

/**
 * Immutable snapshot of the remaining countdown in days, hours, and minutes.
 * Seconds are intentionally excluded per specification.
 */
data class CountdownState(
  val days: Long,
  val hours: Long,
  val minutes: Long,
  val isTargetReached: Boolean,
) {
  val formattedDays: String
    get() = String.format(Locale.US, "%02d", days)

  val formattedHours: String
    get() = String.format(Locale.US, "%02d", hours)

  val formattedMinutes: String
    get() = String.format(Locale.US, "%02d", minutes)

  companion object {
    val ZERO = CountdownState(days = 0L, hours = 0L, minutes = 0L, isTargetReached = true)
  }
}

/**
 * Pure, deterministic countdown calculator anchored to the fixed target instant:
 * 17 December 2026, 00:00:00 IST (Asia/Kolkata, UTC+05:30).
 *
 * Always computes remaining time directly from the supplied epoch timestamp rather than
 * decrementing any stored counter, guaranteeing accuracy across reboots, app closure,
 * timezone changes, and delayed background updates.
 */
object CountdownCalculator {
  const val TARGET_TIMEZONE_ID: String = "Asia/Kolkata"
  const val TARGET_YEAR: Int = 2026
  const val TARGET_MONTH_ONE_BASED: Int = 12
  const val TARGET_DAY_OF_MONTH: Int = 17
  const val TARGET_HOUR: Int = 0
  const val TARGET_MINUTE: Int = 0
  const val TARGET_SECOND: Int = 0

  const val MILLIS_PER_MINUTE: Long = 60_000L
  private const val MINUTES_PER_HOUR: Long = 60L
  private const val HOURS_PER_DAY: Long = 24L
  private const val MINUTES_PER_DAY: Long = HOURS_PER_DAY * MINUTES_PER_HOUR

  val targetTimeZone: TimeZone
    get() = TimeZone.getTimeZone(TARGET_TIMEZONE_ID)

  /**
   * Exact UTC epoch millisecond timestamp corresponding to 2026-12-17 00:00:00.000 Asia/Kolkata
   * (equivalent to 2026-12-16 18:30:00.000 UTC).
   */
  val targetEpochMillis: Long by lazy {
    val calendar =
      GregorianCalendar(targetTimeZone).apply {
        isLenient = false
        clear()
        set(
          TARGET_YEAR,
          Calendar.DECEMBER,
          TARGET_DAY_OF_MONTH,
          TARGET_HOUR,
          TARGET_MINUTE,
          TARGET_SECOND,
        )
        set(Calendar.MILLISECOND, 0)
      }
    calendar.timeInMillis
  }

  /**
   * Calculates remaining days, hours, and minutes from [nowEpochMillis] to [targetEpochMillis].
   * Returns 00 days, 00 hours, 00 minutes once the target instant is reached or passed.
   */
  fun calculateRemaining(nowEpochMillis: Long = System.currentTimeMillis()): CountdownState {
    val remainingMillis = targetEpochMillis - nowEpochMillis
    if (remainingMillis <= 0L) {
      return CountdownState.ZERO
    }

    val totalWholeMinutes = remainingMillis / MILLIS_PER_MINUTE
    val days = totalWholeMinutes / MINUTES_PER_DAY
    val hours = (totalWholeMinutes % MINUTES_PER_DAY) / MINUTES_PER_HOUR
    val minutes = totalWholeMinutes % MINUTES_PER_HOUR

    return CountdownState(
      days = days,
      hours = hours,
      minutes = minutes,
      isTargetReached = false,
    )
  }

  /**
   * Computes milliseconds remaining until the next minute boundary so inexact scheduling
   * aligns cleanly with displayed minute transitions.
   */
  fun millisUntilNextMinuteBoundary(nowEpochMillis: Long = System.currentTimeMillis()): Long {
    val remainder = Math.floorMod(nowEpochMillis, MILLIS_PER_MINUTE)
    val delay = MILLIS_PER_MINUTE - remainder
    return delay.coerceIn(1_000L, MILLIS_PER_MINUTE)
  }
}
