package com.example

import com.example.countdown.CountdownCalculator
import com.example.countdown.CountdownState
import java.util.Calendar
import java.util.GregorianCalendar
import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CountdownCalculatorTest {

  @Test
  fun `target instant matches 17 December 2026 00_00_00 Asia Kolkata`() {
    assertEquals("Asia/Kolkata", CountdownCalculator.TARGET_TIMEZONE_ID)
    assertEquals(5 * 60 * 60 * 1000 + 30 * 60 * 1000, CountdownCalculator.targetTimeZone.rawOffset)

    // 17 Dec 2026 00:00:00 IST == 16 Dec 2026 18:30:00 UTC
    val utcCal =
      GregorianCalendar(TimeZone.getTimeZone("UTC")).apply {
        clear()
        set(2026, Calendar.DECEMBER, 16, 18, 30, 0)
        set(Calendar.MILLISECOND, 0)
      }
    assertEquals(utcCal.timeInMillis, CountdownCalculator.targetEpochMillis)
  }

  @Test
  fun `calculates exact days hours minutes dynamically from timestamp`() {
    // 19 days, 14 hours, 37 minutes, 42 seconds before target
    val offsetMillis =
      (19L * 24L * 60L + 14L * 60L + 37L) * 60_000L + 42_000L
    val nowMillis = CountdownCalculator.targetEpochMillis - offsetMillis

    val result = CountdownCalculator.calculateRemaining(nowMillis)
    assertEquals(19L, result.days)
    assertEquals(14L, result.hours)
    assertEquals(37L, result.minutes)
    assertFalse(result.isTargetReached)
    assertEquals("19", result.formattedDays)
    assertEquals("14", result.formattedHours)
    assertEquals("37", result.formattedMinutes)
  }

  @Test
  fun `zero pads single digit values and preserves multi digit days`() {
    val singleDigitOffset = (5L * 24L * 60L + 4L * 60L + 9L) * 60_000L
    val singleDigitState =
      CountdownCalculator.calculateRemaining(CountdownCalculator.targetEpochMillis - singleDigitOffset)
    assertEquals("05", singleDigitState.formattedDays)
    assertEquals("04", singleDigitState.formattedHours)
    assertEquals("09", singleDigitState.formattedMinutes)

    val tripleDigitOffset = (125L * 24L * 60L + 0L * 60L + 1L) * 60_000L
    val tripleDigitState =
      CountdownCalculator.calculateRemaining(CountdownCalculator.targetEpochMillis - tripleDigitOffset)
    assertEquals("125", tripleDigitState.formattedDays)
    assertEquals("00", tripleDigitState.formattedHours)
    assertEquals("01", tripleDigitState.formattedMinutes)
  }

  @Test
  fun `countdown remains identical across device timezone changes`() {
    val fixedInstant = CountdownCalculator.targetEpochMillis - (10L * 24L * 60L + 3L * 60L + 25L) * 60_000L
    val originalDefault = TimeZone.getDefault()
    try {
      TimeZone.setDefault(TimeZone.getTimeZone("America/Los_Angeles"))
      val pacificResult = CountdownCalculator.calculateRemaining(fixedInstant)

      TimeZone.setDefault(TimeZone.getTimeZone("Asia/Kolkata"))
      val istResult = CountdownCalculator.calculateRemaining(fixedInstant)

      TimeZone.setDefault(TimeZone.getTimeZone("UTC"))
      val utcResult = CountdownCalculator.calculateRemaining(fixedInstant)

      assertEquals(istResult, pacificResult)
      assertEquals(istResult, utcResult)
      assertEquals(10L, istResult.days)
      assertEquals(3L, istResult.hours)
      assertEquals(25L, istResult.minutes)
    } finally {
      TimeZone.setDefault(originalDefault)
    }
  }

  @Test
  fun `returns zero countdown at exact target instant and after target passes`() {
    val atTarget = CountdownCalculator.calculateRemaining(CountdownCalculator.targetEpochMillis)
    assertEquals(CountdownState.ZERO, atTarget)
    assertTrue(atTarget.isTargetReached)
    assertEquals("00", atTarget.formattedDays)
    assertEquals("00", atTarget.formattedHours)
    assertEquals("00", atTarget.formattedMinutes)

    val afterTarget =
      CountdownCalculator.calculateRemaining(CountdownCalculator.targetEpochMillis + 86_400_000L * 10L)
    assertEquals(CountdownState.ZERO, afterTarget)
    assertTrue(afterTarget.isTargetReached)
    assertEquals("00", afterTarget.formattedDays)
    assertEquals("00", afterTarget.formattedHours)
    assertEquals("00", afterTarget.formattedMinutes)
  }

  @Test
  fun `minute boundary delay stays within valid 1s to 60s range`() {
    assertEquals(60_000L, CountdownCalculator.millisUntilNextMinuteBoundary(0L))
    assertEquals(45_000L, CountdownCalculator.millisUntilNextMinuteBoundary(15_000L))
    assertEquals(1_000L, CountdownCalculator.millisUntilNextMinuteBoundary(59_500L))
  }
}
