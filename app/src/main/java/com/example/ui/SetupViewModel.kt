package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.countdown.CountdownCalculator
import com.example.countdown.CountdownState
import com.example.widget.ArrivalOfDoomWidgetProvider
import com.example.widget.WidgetInstallationStatus
import com.example.widget.WidgetStatusInspector
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class SetupUiState(
  val countdown: CountdownState,
  val widgetStatus: WidgetInstallationStatus,
  val pinFeedbackMessageRes: Int? = null,
)

class SetupViewModel(application: Application) : AndroidViewModel(application) {

  private val _uiState =
    MutableStateFlow(
      SetupUiState(
        countdown = CountdownCalculator.calculateRemaining(),
        widgetStatus = WidgetStatusInspector.inspect(application),
      )
    )
  val uiState: StateFlow<SetupUiState> = _uiState.asStateFlow()

  init {
    startForegroundMinuteTicker()
  }

  /**
   * Keeps the minimal setup screen's live preview aligned with minute boundaries while
   * the Activity is active, always recalculating from System.currentTimeMillis().
   */
  private fun startForegroundMinuteTicker() {
    viewModelScope.launch {
      while (isActive) {
        val now = System.currentTimeMillis()
        val countdown = CountdownCalculator.calculateRemaining(now)
        _uiState.update { it.copy(countdown = countdown) }
        if (countdown.isTargetReached) {
          break
        }
        val waitMillis = CountdownCalculator.millisUntilNextMinuteBoundary(now)
        delay(waitMillis)
      }
    }
  }

  fun refreshStatusAndWidgets() {
    val context = getApplication<Application>()
    val now = System.currentTimeMillis()
    ArrivalOfDoomWidgetProvider.updateAllWidgets(context, now)
    _uiState.update {
      it.copy(
        countdown = CountdownCalculator.calculateRemaining(now),
        widgetStatus = WidgetStatusInspector.inspect(context),
      )
    }
  }

  fun requestPinWidget(requestedResId: Int, unsupportedResId: Int) {
    val context = getApplication<Application>()
    val requested = WidgetStatusInspector.requestPinToHomeScreen(context)
    _uiState.update {
      it.copy(
        pinFeedbackMessageRes = if (requested) requestedResId else unsupportedResId,
        widgetStatus = WidgetStatusInspector.inspect(context),
      )
    }
  }
}
