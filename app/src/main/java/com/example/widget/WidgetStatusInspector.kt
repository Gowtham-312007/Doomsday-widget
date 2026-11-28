package com.example.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.content.Context
import android.os.Build

data class WidgetInstallationStatus(
  val totalInstances: Int,
  val homeScreenInstances: Int,
  val keyguardInstances: Int,
  val unknownHostInstances: Int,
  val providerRegistered: Boolean,
  val declaresHomeScreenCategory: Boolean,
  val declaresKeyguardCategory: Boolean,
  val pinSupported: Boolean,
  val deviceDisplayName: String,
  val androidRelease: String,
  val apiLevel: Int,
) {
  val isInstalled: Boolean
    get() = totalInstances > 0
}

/**
 * Inspects Android's [AppWidgetManager] to detect whether Arrival of Doom is registered,
 * actively placed, and bound to Home Screen or Lock Screen (keyguard) hosts where Android
 * permits host-category detection.
 */
object WidgetStatusInspector {

  fun inspect(context: Context): WidgetInstallationStatus {
    val appWidgetManager = AppWidgetManager.getInstance(context)
    val componentName = ComponentName(context, ArrivalOfDoomWidgetProvider::class.java)
    val widgetIds = appWidgetManager.getAppWidgetIds(componentName)

    var homeCount = 0
    var keyguardCount = 0
    var unknownCount = 0

    for (widgetId in widgetIds) {
      val options = appWidgetManager.getAppWidgetOptions(widgetId)
      val hostCategory =
        options.getInt(
          AppWidgetManager.OPTION_APPWIDGET_HOST_CATEGORY,
          AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN,
        )
      when {
        (hostCategory and AppWidgetProviderInfo.WIDGET_CATEGORY_KEYGUARD) != 0 -> keyguardCount++
        (hostCategory and AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN) != 0 -> homeCount++
        else -> unknownCount++
      }
    }

    val providerInfo =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        appWidgetManager
          .getInstalledProvidersForPackage(context.packageName, null)
          .firstOrNull { it.provider == componentName }
      } else {
        appWidgetManager.installedProviders.firstOrNull { it.provider == componentName }
      }

    val categoryFlags = providerInfo?.widgetCategory ?: 0
    val declaresHome = (categoryFlags and AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN) != 0
    val declaresKeyguard = (categoryFlags and AppWidgetProviderInfo.WIDGET_CATEGORY_KEYGUARD) != 0

    val pinSupported =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        runCatching { appWidgetManager.isRequestPinAppWidgetSupported }.getOrDefault(false)
      } else {
        false
      }

    val manufacturer = Build.MANUFACTURER.orEmpty().trim()
    val model = Build.MODEL.orEmpty().trim()
    val displayName =
      if (model.startsWith(manufacturer, ignoreCase = true) || manufacturer.isEmpty()) {
        model.ifEmpty { "Android Device" }
      } else {
        "$manufacturer $model"
      }

    return WidgetInstallationStatus(
      totalInstances = widgetIds.size,
      homeScreenInstances = homeCount,
      keyguardInstances = keyguardCount,
      unknownHostInstances = unknownCount,
      providerRegistered = providerInfo != null,
      declaresHomeScreenCategory = declaresHome,
      declaresKeyguardCategory = declaresKeyguard,
      pinSupported = pinSupported,
      deviceDisplayName = displayName,
      androidRelease = Build.VERSION.RELEASE ?: "Unknown",
      apiLevel = Build.VERSION.SDK_INT,
    )
  }

  fun requestPinToHomeScreen(context: Context): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
    val appWidgetManager = AppWidgetManager.getInstance(context)
    if (!appWidgetManager.isRequestPinAppWidgetSupported) return false
    val provider = ComponentName(context, ArrivalOfDoomWidgetProvider::class.java)
    return appWidgetManager.requestPinAppWidget(provider, null, null)
  }
}
