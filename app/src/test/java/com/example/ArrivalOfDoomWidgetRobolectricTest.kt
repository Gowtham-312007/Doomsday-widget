package com.example

import android.app.AlarmManager
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.ColorDrawable
import android.view.View
import android.view.ViewGroup
import android.widget.AnalogClock
import android.widget.Chronometer
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextClock
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.test.core.app.ApplicationProvider
import com.example.countdown.CountdownCalculator
import com.example.countdown.CountdownState
import com.example.widget.ArrivalOfDoomWidgetProvider
import com.example.widget.DoomSpellTextRenderer
import com.example.widget.WidgetUpdateScheduler
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ArrivalOfDoomWidgetRobolectricTest {

  private val context: Context
    get() = ApplicationProvider.getApplicationContext()

  private fun collectAllViews(root: View): List<View> {
    val views = mutableListOf(root)
    if (root is ViewGroup) {
      for (i in 0 until root.childCount) {
        views.addAll(collectAllViews(root.getChildAt(i)))
      }
    }
    return views
  }

  @Test
  fun `widget renders heading spell artwork numerals labels and colors correctly`() {
    val state = CountdownState(days = 20L, hours = 7L, minutes = 42L, isTargetReached = false)
    val remoteViews = ArrivalOfDoomWidgetProvider.buildRemoteViews(context, state)
    val parent = FrameLayout(context)
    val inflated = remoteViews.apply(context, parent)

    val heading = inflated.findViewById<TextView>(R.id.widget_heading)
    val headingSpell = inflated.findViewById<ImageView>(R.id.widget_heading_spell)
    val daysValue = inflated.findViewById<TextView>(R.id.widget_days_value)
    val hoursValue = inflated.findViewById<TextView>(R.id.widget_hours_value)
    val minutesValue = inflated.findViewById<TextView>(R.id.widget_minutes_value)
    val daysLabel = inflated.findViewById<TextView>(R.id.widget_days_label)
    val hoursLabel = inflated.findViewById<TextView>(R.id.widget_hours_label)
    val minutesLabel = inflated.findViewById<TextView>(R.id.widget_minutes_label)

    assertEquals("DOOMSDAY COUNTDOWN", heading.text.toString())
    assertEquals(View.VISIBLE, headingSpell.visibility)
    assertEquals("DOOMSDAY COUNTDOWN", headingSpell.contentDescription.toString())
    assertTrue("Spell heading should render a transparent bitmap", headingSpell.drawable is BitmapDrawable)

    assertEquals("20", daysValue.text.toString())
    assertEquals("07", hoursValue.text.toString())
    assertEquals("42", minutesValue.text.toString())
    assertEquals("DAYS", daysLabel.text.toString())
    assertEquals("HOURS", hoursLabel.text.toString())
    assertEquals("MINUTES", minutesLabel.text.toString())

    val expectedEmerald = ContextCompat.getColor(context, R.color.widget_emerald_green)
    val expectedSilver = ContextCompat.getColor(context, R.color.widget_polished_silver)
    assertEquals(expectedEmerald, heading.currentTextColor)
    assertEquals(expectedSilver, daysValue.currentTextColor)
    assertEquals(expectedSilver, hoursValue.currentTextColor)
    assertEquals(expectedSilver, minutesValue.currentTextColor)
  }

  @Test
  fun `widget numerals and labels apply subtle black text shadows for wallpaper legibility`() {
    val state = CountdownState(days = 15L, hours = 8L, minutes = 30L, isTargetReached = false)
    val remoteViews = ArrivalOfDoomWidgetProvider.buildRemoteViews(context, state)
    val inflated = remoteViews.apply(context, FrameLayout(context))

    val expectedShadowColor = ContextCompat.getColor(context, R.color.widget_text_shadow)
    assertEquals(0, Color.red(expectedShadowColor))
    assertEquals(0, Color.green(expectedShadowColor))
    assertEquals(0, Color.blue(expectedShadowColor))
    assertTrue("Shadow alpha must be non-zero", Color.alpha(expectedShadowColor) > 0)

    val numeralIds =
      listOf(R.id.widget_days_value, R.id.widget_hours_value, R.id.widget_minutes_value)
    for (id in numeralIds) {
      val tv = inflated.findViewById<TextView>(id)
      assertEquals(expectedShadowColor, tv.shadowColor)
      assertTrue("Numeral shadow radius must be positive", tv.shadowRadius > 0f)
      assertTrue("Numeral shadow vertical offset must be positive", tv.shadowDy > 0f)
    }

    val labelIds =
      listOf(R.id.widget_days_label, R.id.widget_hours_label, R.id.widget_minutes_label)
    for (id in labelIds) {
      val tv = inflated.findViewById<TextView>(id)
      assertEquals(expectedShadowColor, tv.shadowColor)
      assertTrue("Label shadow radius must be positive", tv.shadowRadius > 0f)
      assertTrue("Label shadow vertical offset must be positive", tv.shadowDy > 0f)
    }
  }

  @Test
  fun `doom magic spell heading bitmap has transparent corners and valid dimensions`() {
    val bitmap =
      DoomSpellTextRenderer.renderSpellHeadingBitmap(
        context = context,
        text = "DOOMSDAY COUNTDOWN",
        textSizeSp = 13f,
        maxWidthDp = 280,
      )

    assertTrue("Bitmap width must be positive", bitmap.width > 0)
    assertTrue("Bitmap height must be positive", bitmap.height > 0)
    assertEquals(0, Color.alpha(bitmap.getPixel(0, 0)))
    assertEquals(0, Color.alpha(bitmap.getPixel(bitmap.width - 1, 0)))
    assertEquals(0, Color.alpha(bitmap.getPixel(0, bitmap.height - 1)))
    assertEquals(0, Color.alpha(bitmap.getPixel(bitmap.width - 1, bitmap.height - 1)))
  }

  @Test
  fun `custom decorative serif font is bundled in assets fonts folder and loads cleanly`() {
    context.assets.open(com.example.effects.DoomArcaneConfig.DECORATIVE_FONT_ASSET_PATH).use { stream ->
      val bytes = stream.readBytes()
      assertTrue("Bundled TTF font asset must be non-empty", bytes.size > 1024)
    }
    val typeface = DoomSpellTextRenderer.loadDecorativeSerifTypeface(context)
    assertNotNull("Decorative serif Typeface must resolve cleanly", typeface)
  }

  @Test
  fun `metallic glow numerals bind transparent bitmaps with transparent corners`() {
    val state = CountdownState(days = 20L, hours = 7L, minutes = 42L, isTargetReached = false)
    val remoteViews = ArrivalOfDoomWidgetProvider.buildRemoteViews(context, state)
    val inflated = remoteViews.apply(context, FrameLayout(context))

    val glowChecks =
      listOf(
        R.id.widget_days_glow to "20",
        R.id.widget_hours_glow to "07",
        R.id.widget_minutes_glow to "42",
      )
    for ((id, expectedText) in glowChecks) {
      val imageView = inflated.findViewById<ImageView>(id)
      assertEquals(View.VISIBLE, imageView.visibility)
      assertEquals(expectedText, imageView.contentDescription.toString())
      assertTrue("Expected BitmapDrawable for metallic numeral", imageView.drawable is BitmapDrawable)
      val bmp = (imageView.drawable as BitmapDrawable).bitmap
      assertTrue(bmp.width > 0 && bmp.height > 0)
      assertEquals(0, Color.alpha(bmp.getPixel(0, 0)))
      assertEquals(0, Color.alpha(bmp.getPixel(bmp.width - 1, 0)))
      assertEquals(0, Color.alpha(bmp.getPixel(0, bmp.height - 1)))
      assertEquals(0, Color.alpha(bmp.getPixel(bmp.width - 1, bmp.height - 1)))
    }
  }

  @Test
  fun `widget uses tap-only sub-second strike with no infinite ViewFlipper and no background services`() {
    val state = CountdownState(days = 20L, hours = 7L, minutes = 42L, isTargetReached = false)
    val remoteViews = ArrivalOfDoomWidgetProvider.buildRemoteViews(context, state)
    val inflated = remoteViews.apply(context, FrameLayout(context))

    val allViews = collectAllViews(inflated)
    for (view in allViews) {
      assertFalse(
        "Widget must not contain an infinite-loop ViewFlipper",
        view is android.widget.ViewFlipper,
      )
    }

    assertTrue(
      "One-shot strike duration must stay strictly under 1 second",
      com.example.effects.DoomArcaneConfig.STRIKE_TOTAL_DURATION_MS < 1_000L,
    )
    assertTrue(
      "Widget strike reset step must stay strictly under 1 second",
      com.example.effects.DoomArcaneConfig.WIDGET_STEP_IDLE_RESET_MS < 1_000L,
    )

    // Verify strike frame bitmap stays 100% transparent at corners
    val strikeBitmap =
      DoomSpellTextRenderer.renderSpellHeadingBitmap(
        context = context,
        text = "DOOMSDAY COUNTDOWN",
        boltIntensity = 1.0f,
        glowIntensity = 1.0f,
      )
    assertEquals(0, Color.alpha(strikeBitmap.getPixel(0, 0)))
    assertEquals(0, Color.alpha(strikeBitmap.getPixel(strikeBitmap.width - 1, strikeBitmap.height - 1)))

    // Verify zero background services are declared in the manifest
    val packageInfo =
      context.packageManager.getPackageInfo(
        context.packageName,
        PackageManager.GET_SERVICES,
      )
    assertTrue(
      "App must declare zero background services",
      packageInfo.services.isNullOrEmpty(),
    )
  }

  @Test
  fun `widget renders 00 days 00 hours 00 minutes when target is reached`() {
    val remoteViews = ArrivalOfDoomWidgetProvider.buildRemoteViews(context, CountdownState.ZERO)
    val inflated = remoteViews.apply(context, FrameLayout(context))

    assertEquals("00", inflated.findViewById<TextView>(R.id.widget_days_value).text.toString())
    assertEquals("00", inflated.findViewById<TextView>(R.id.widget_hours_value).text.toString())
    assertEquals("00", inflated.findViewById<TextView>(R.id.widget_minutes_value).text.toString())
  }

  @Test
  fun `widget background is 100 percent transparent across entire view hierarchy`() {
    val state = CountdownState(days = 12L, hours = 3L, minutes = 45L, isTargetReached = false)
    val remoteViews = ArrivalOfDoomWidgetProvider.buildRemoteViews(context, state)
    val inflated = remoteViews.apply(context, FrameLayout(context))

    val allViews = collectAllViews(inflated)
    assertTrue("Widget must contain rendered views", allViews.isNotEmpty())

    for (view in allViews) {
      val bg = view.background
      if (bg != null) {
        assertTrue(
          "Expected only transparent ColorDrawable, found ${bg::class.java.simpleName} on $view",
          bg is ColorDrawable,
        )
        assertEquals(
          "Background must be fully transparent on $view",
          Color.TRANSPARENT,
          (bg as ColorDrawable).color,
        )
      }
    }
  }

  @Test
  @Suppress("DEPRECATION")
  fun `widget contains no duplicate clock date or seconds elements`() {
    val state = CountdownState(days = 10L, hours = 11L, minutes = 12L, isTargetReached = false)
    val remoteViews = ArrivalOfDoomWidgetProvider.buildRemoteViews(context, state)
    val inflated = remoteViews.apply(context, FrameLayout(context))

    val allViews = collectAllViews(inflated)
    for (view in allViews) {
      assertFalse("Widget must not contain TextClock", view is TextClock)
      assertFalse("Widget must not contain AnalogClock", view is AnalogClock)
      assertFalse("Widget must not contain Chronometer", view is Chronometer)
    }

    val textViews = allViews.filterIsInstance<TextView>()
    // Exactly 7 TextViews in layout: 1 fallback heading + 3 values + 3 labels (DAYS, HOURS, MINUTES)
    assertEquals(7, textViews.size)
    val allText = textViews.joinToString(" ") { it.text.toString() }.uppercase()
    assertFalse("Seconds must not be displayed", allText.contains("SEC"))
    assertFalse("Clock AM/PM must not be displayed", allText.contains("AM") || allText.contains("PM"))
    assertFalse("Date text must not be displayed on widget", allText.contains("2026"))
  }

  @Test
  fun `app requests zero unnecessary permissions`() {
    val packageInfo =
      context.packageManager.getPackageInfo(
        context.packageName,
        PackageManager.GET_PERMISSIONS,
      )
    val requestedPermissions = packageInfo.requestedPermissions?.toList().orEmpty()

    val forbiddenPermissions =
      listOf(
        "android.permission.INTERNET",
        "android.permission.ACCESS_NETWORK_STATE",
        "android.permission.WAKE_LOCK",
        "android.permission.SCHEDULE_EXACT_ALARM",
        "android.permission.USE_EXACT_ALARM",
        "android.permission.FOREGROUND_SERVICE",
        "android.permission.SYSTEM_ALERT_WINDOW",
        "android.permission.BIND_ACCESSIBILITY_SERVICE",
        "android.permission.RECEIVE_BOOT_COMPLETED",
      )

    for (forbidden in forbiddenPermissions) {
      assertFalse(
        "App must not request forbidden permission $forbidden",
        requestedPermissions.contains(forbidden),
      )
    }
    val nonInternalPermissions =
      requestedPermissions.filterNot {
        it == "${context.packageName}.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION"
      }
    assertTrue(
      "App must request zero Android or external permissions, found: $nonInternalPermissions",
      nonInternalPermissions.isEmpty(),
    )
  }

  @Test
  @Suppress("DEPRECATION")
  fun `scheduler uses non wakeup inexact ELAPSED_REALTIME alarm and cancels after target`() {
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    val shadowAlarmManager = Shadows.shadowOf(alarmManager)

    val beforeTarget = CountdownCalculator.targetEpochMillis - 120_000L
    WidgetUpdateScheduler.scheduleNextInexactUpdate(
      context = context,
      nowEpochMillis = beforeTarget,
      elapsedRealtimeMillis = 10_000L,
    )

    val scheduled = shadowAlarmManager.scheduledAlarms.firstOrNull()
    assertNotNull("Expected an inexact alarm to be scheduled before target", scheduled)
    assertEquals(AlarmManager.ELAPSED_REALTIME, scheduled!!.type)

    // Once target is reached, alarm should be cancelled and no new alarm scheduled
    WidgetUpdateScheduler.scheduleNextInexactUpdate(
      context = context,
      nowEpochMillis = CountdownCalculator.targetEpochMillis + 1_000L,
      elapsedRealtimeMillis = 20_000L,
    )
    assertTrue("No alarm should remain scheduled after target is reached", shadowAlarmManager.scheduledAlarms.isEmpty())
  }

  @Test
  fun `widget provider xml declares home_screen and keyguard categories and resizable mode`() {
    val parser = context.resources.getXml(R.xml.arrival_of_doom_widget_info)
    var foundProviderTag = false
    var widgetCategory: String? = null
    var resizeMode: String? = null
    var initialLayout: String? = null
    var initialKeyguardLayout: String? = null

    while (parser.eventType != org.xmlpull.v1.XmlPullParser.END_DOCUMENT) {
      if (parser.eventType == org.xmlpull.v1.XmlPullParser.START_TAG && parser.name == "appwidget-provider") {
        foundProviderTag = true
        for (i in 0 until parser.attributeCount) {
          when (parser.getAttributeName(i)) {
            "widgetCategory" -> widgetCategory = parser.getAttributeValue(i)
            "resizeMode" -> resizeMode = parser.getAttributeValue(i)
            "initialLayout" -> initialLayout = parser.getAttributeValue(i)
            "initialKeyguardLayout" -> initialKeyguardLayout = parser.getAttributeValue(i)
          }
        }
      }
      parser.next()
    }

    assertTrue("appwidget-provider tag must exist", foundProviderTag)
    assertNotNull("widgetCategory must be declared", widgetCategory)
    assertNotNull("resizeMode must be declared", resizeMode)
    assertNotNull("initialLayout must be declared", initialLayout)
    assertNotNull("initialKeyguardLayout must be declared", initialKeyguardLayout)
    // home_screen (1) | keyguard (2) == 3 ("0x3")
    val categoryMask = java.lang.Integer.decode(widgetCategory!!)
    assertTrue("Must include WIDGET_CATEGORY_HOME_SCREEN (1)", (categoryMask and 1) != 0)
    assertTrue("Must include WIDGET_CATEGORY_KEYGUARD (2)", (categoryMask and 2) != 0)
    // horizontal (1) | vertical (2) == 3 ("0x3")
    val resizeMask = java.lang.Integer.decode(resizeMode!!)
    assertTrue("Must support horizontal resizing", (resizeMask and 1) != 0)
    assertTrue("Must support vertical resizing", (resizeMask and 2) != 0)
  }
}
