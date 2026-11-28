package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BatterySaver
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.countdown.CountdownState
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.AntiqueGoldSoft
import com.example.ui.theme.BrushedSilverMuted
import com.example.ui.theme.ObsidianGoldOutline
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.PolishedSilver
import com.example.ui.theme.StatusActiveEmerald
import com.example.ui.theme.StatusPendingAmber
import com.example.widget.WidgetInstallationStatus

@Composable
fun SetupScreen(
  uiState: SetupUiState,
  onRefreshStatus: () -> Unit,
  onPinToHomeScreen: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Scaffold(
    modifier = modifier.fillMaxSize(),
    containerColor = ObsidianVoid,
    contentWindowInsets = WindowInsets.safeDrawing,
  ) { innerPadding ->
    Box(
      modifier = Modifier.fillMaxSize().padding(innerPadding),
      contentAlignment = Alignment.TopCenter,
    ) {
      Column(
        modifier =
          Modifier.fillMaxWidth()
            .widthIn(max = 600.dp)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
      ) {
        SetupHeader()

        TransparentWidgetPreviewSection(countdown = uiState.countdown)

        TargetMomentSection(isTargetReached = uiState.countdown.isTargetReached)

        WidgetStatusSection(
          status = uiState.widgetStatus,
          pinFeedbackMessageRes = uiState.pinFeedbackMessageRes,
          onRefreshStatus = onRefreshStatus,
          onPinToHomeScreen = onPinToHomeScreen,
        )

        RealmeFluxThemesSection()

        BatteryOptimizationSection()

        Spacer(modifier = Modifier.height(12.dp))
      }
    }
  }
}

@Composable
private fun SetupHeader() {
  Column(
    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    DoomArcaneHeadingText(
      text = stringResource(R.string.widget_heading),
      fontSizeSp = 21f,
      letterSpacingSp = 2.2f,
      glowIntensity = 0f,
      strikeBoost = 0f,
      modifier = Modifier.testTag("setup_app_title"),
    )
    Spacer(modifier = Modifier.height(4.dp))
    Text(
      text = stringResource(R.string.setup_subtitle),
      style = MaterialTheme.typography.labelSmall,
      color = BrushedSilverMuted,
      letterSpacing = 2.sp,
      textAlign = TextAlign.Center,
    )
  }
}

@Composable
private fun TransparentWidgetPreviewSection(countdown: CountdownState) {
  Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
    SectionLabel(
      icon = Icons.Outlined.Widgets,
      title = stringResource(R.string.preview_section_title),
    )

    DoomArcanePreviewStage(countdown = countdown)

    Text(
      text = stringResource(R.string.preview_transparency_note),
      style = MaterialTheme.typography.bodySmall,
      color = BrushedSilverMuted,
    )
  }
}

@Composable
private fun TargetMomentSection(isTargetReached: Boolean) {
  InfoCard(testTag = "target_date_card") {
    SectionLabel(
      icon = Icons.Outlined.Event,
      title = stringResource(R.string.target_section_title),
    )
    Spacer(modifier = Modifier.height(10.dp))
    Text(
      text = stringResource(R.string.target_date_formatted),
      style = MaterialTheme.typography.titleMedium,
      color = PolishedSilver,
      modifier = Modifier.testTag("target_date_text"),
    )
    Spacer(modifier = Modifier.height(4.dp))
    Text(
      text = stringResource(R.string.target_timezone_label),
      style = MaterialTheme.typography.bodySmall,
      color = AntiqueGoldSoft,
      modifier = Modifier.testTag("target_timezone_text"),
    )
    Spacer(modifier = Modifier.height(8.dp))
    Text(
      text =
        if (isTargetReached) {
          stringResource(R.string.target_reached_banner)
        } else {
          stringResource(R.string.target_dynamic_note)
        },
      style = MaterialTheme.typography.bodySmall,
      color = BrushedSilverMuted,
    )
  }
}

@Composable
private fun WidgetStatusSection(
  status: WidgetInstallationStatus,
  pinFeedbackMessageRes: Int?,
  onRefreshStatus: () -> Unit,
  onPinToHomeScreen: () -> Unit,
) {
  val statusText =
    when (status.totalInstances) {
      0 -> stringResource(R.string.status_not_installed)
      1 -> stringResource(R.string.status_installed_singular)
      else -> stringResource(R.string.status_installed_plural, status.totalInstances)
    }

  InfoCard(testTag = "widget_status_card") {
    SectionLabel(
      icon = Icons.Outlined.PhoneAndroid,
      title = stringResource(R.string.status_section_title),
    )
    Spacer(modifier = Modifier.height(12.dp))

    Row(verticalAlignment = Alignment.CenterVertically) {
      Box(
        modifier =
          Modifier.size(10.dp)
            .clip(CircleShape)
            .background(if (status.isInstalled) StatusActiveEmerald else StatusPendingAmber)
      )
      Spacer(modifier = Modifier.width(10.dp))
      Text(
        text = statusText,
        style = MaterialTheme.typography.titleSmall,
        color = PolishedSilver,
        modifier = Modifier.testTag("widget_installed_status_text"),
      )
    }

    if (status.isInstalled) {
      Spacer(modifier = Modifier.height(8.dp))
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (status.homeScreenInstances > 0) {
          StatusPill(text = stringResource(R.string.status_host_home, status.homeScreenInstances))
        }
        if (status.keyguardInstances > 0) {
          StatusPill(text = stringResource(R.string.status_host_keyguard, status.keyguardInstances))
        }
        if (status.unknownHostInstances > 0) {
          StatusPill(
            text = stringResource(R.string.status_host_unknown, status.unknownHostInstances)
          )
        }
      }
    }

    Spacer(modifier = Modifier.height(12.dp))
    HorizontalDivider(color = ObsidianOutline)
    Spacer(modifier = Modifier.height(12.dp))

    CompatibilityRow(
      icon = Icons.Outlined.CheckCircle,
      tint = if (status.providerRegistered) StatusActiveEmerald else StatusPendingAmber,
      text =
        if (status.providerRegistered && status.declaresKeyguardCategory) {
          stringResource(R.string.status_provider_registered)
        } else {
          stringResource(R.string.status_provider_missing)
        },
    )
    Spacer(modifier = Modifier.height(6.dp))
    CompatibilityRow(
      icon = Icons.Outlined.Lock,
      tint = if (status.keyguardInstances > 0) StatusActiveEmerald else BrushedSilverMuted,
      text =
        if (status.keyguardInstances > 0) {
          stringResource(R.string.compat_lock_screen_detected)
        } else {
          stringResource(R.string.compat_lock_screen_not_detected)
        },
    )
    Spacer(modifier = Modifier.height(6.dp))
    CompatibilityRow(
      icon = Icons.Outlined.Info,
      tint = BrushedSilverMuted,
      text =
        stringResource(
          R.string.compat_device_label,
          status.deviceDisplayName,
          stringResource(R.string.compat_android_label, status.androidRelease, status.apiLevel),
        ),
    )

    Spacer(modifier = Modifier.height(8.dp))
    Text(
      text = stringResource(R.string.compat_lock_screen_disclaimer),
      style = MaterialTheme.typography.bodySmall,
      color = BrushedSilverMuted,
    )

    Spacer(modifier = Modifier.height(14.dp))
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      OutlinedButton(
        onClick = onRefreshStatus,
        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("refresh_status_button"),
        border = BorderStroke(1.dp, ObsidianGoldOutline),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = AntiqueGoldSoft),
      ) {
        Icon(
          imageVector = Icons.Outlined.Refresh,
          contentDescription = null,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text = stringResource(R.string.action_refresh_status),
          style = MaterialTheme.typography.labelSmall,
        )
      }

      if (status.pinSupported) {
        Button(
          onClick = onPinToHomeScreen,
          modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("pin_widget_button"),
          colors =
            ButtonDefaults.buttonColors(
              containerColor = AntiqueGold,
              contentColor = ObsidianVoid,
            ),
        ) {
          Icon(
            imageVector = Icons.Outlined.PushPin,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = stringResource(R.string.action_pin_home_widget),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
          )
        }
      }
    }

    if (pinFeedbackMessageRes != null) {
      Spacer(modifier = Modifier.height(8.dp))
      Text(
        text = stringResource(pinFeedbackMessageRes),
        style = MaterialTheme.typography.bodySmall,
        color = AntiqueGoldSoft,
        modifier = Modifier.testTag("pin_feedback_text"),
      )
    }
  }
}

@Composable
private fun RealmeFluxThemesSection() {
  InfoCard(testTag = "realme_instructions_card") {
    SectionLabel(
      icon = Icons.Outlined.Lock,
      title = stringResource(R.string.realme_section_title),
    )
    Spacer(modifier = Modifier.height(12.dp))

    InstructionStep(
      title = stringResource(R.string.realme_step_1_title),
      body = stringResource(R.string.realme_step_1_body),
    )
    Spacer(modifier = Modifier.height(10.dp))
    InstructionStep(
      title = stringResource(R.string.realme_step_2_title),
      body = stringResource(R.string.realme_step_2_body),
    )
    Spacer(modifier = Modifier.height(10.dp))
    InstructionStep(
      title = stringResource(R.string.realme_step_3_title),
      body = stringResource(R.string.realme_step_3_body),
    )

    Spacer(modifier = Modifier.height(12.dp))
    HorizontalDivider(color = ObsidianOutline)
    Spacer(modifier = Modifier.height(10.dp))

    Text(
      text = stringResource(R.string.realme_no_overlay_note),
      style = MaterialTheme.typography.bodySmall,
      color = AntiqueGoldSoft,
    )
  }
}

@Composable
private fun BatteryOptimizationSection() {
  InfoCard(testTag = "battery_limitations_card") {
    SectionLabel(
      icon = Icons.Outlined.BatterySaver,
      title = stringResource(R.string.battery_section_title),
    )
    Spacer(modifier = Modifier.height(10.dp))
    Text(
      text = stringResource(R.string.battery_note_body),
      style = MaterialTheme.typography.bodySmall,
      color = BrushedSilverMuted,
    )
  }
}

@Composable
private fun InfoCard(
  testTag: String,
  content: @Composable () -> Unit,
) {
  Card(
    modifier = Modifier.fillMaxWidth().testTag(testTag),
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
    border = BorderStroke(1.dp, ObsidianOutline),
  ) {
    Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) { content() }
  }
}

@Composable
private fun SectionLabel(icon: ImageVector, title: String) {
  Row(verticalAlignment = Alignment.CenterVertically) {
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint = AntiqueGold,
      modifier = Modifier.size(18.dp),
    )
    Spacer(modifier = Modifier.width(8.dp))
    Text(
      text = title.uppercase(),
      style = MaterialTheme.typography.labelMedium,
      color = AntiqueGold,
    )
  }
}

@Composable
private fun CompatibilityRow(icon: ImageVector, tint: Color, text: String) {
  Row(verticalAlignment = Alignment.Top) {
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint = tint,
      modifier = Modifier.padding(top = 1.dp).size(16.dp),
    )
    Spacer(modifier = Modifier.width(8.dp))
    Text(
      text = text,
      style = MaterialTheme.typography.bodySmall,
      color = PolishedSilver,
    )
  }
}

@Composable
private fun InstructionStep(title: String, body: String) {
  Column {
    Text(
      text = title,
      style = MaterialTheme.typography.titleSmall,
      color = PolishedSilver,
    )
    Spacer(modifier = Modifier.height(2.dp))
    Text(
      text = body,
      style = MaterialTheme.typography.bodySmall,
      color = BrushedSilverMuted,
    )
  }
}

@Composable
private fun StatusPill(text: String) {
  Surface(
    shape = RoundedCornerShape(50),
    color = ObsidianSurfaceElevated,
    border = BorderStroke(1.dp, ObsidianGoldOutline),
  ) {
    Text(
      text = text,
      style = MaterialTheme.typography.labelSmall,
      color = AntiqueGoldSoft,
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
    )
  }
}
