package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.SetupScreen
import com.example.ui.SetupViewModel
import com.example.ui.theme.ArrivalOfDoomTheme

class MainActivity : ComponentActivity() {

  private val viewModel: SetupViewModel by viewModels()

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
      navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
    )

    setContent {
      ArrivalOfDoomTheme {
        val uiState by viewModel.uiState.collectAsStateWithLifecycle()
        SetupScreen(
          uiState = uiState,
          onRefreshStatus = { viewModel.refreshStatusAndWidgets() },
          onPinToHomeScreen = {
            viewModel.requestPinWidget(
              requestedResId = R.string.pin_requested_note,
              unsupportedResId = R.string.pin_not_supported_note,
            )
          },
        )
      }
    }
  }

  override fun onResume() {
    super.onResume()
    viewModel.refreshStatusAndWidgets()
  }
}
