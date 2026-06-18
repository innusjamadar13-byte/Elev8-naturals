package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.screens.Elev8MainAppShell
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.Elev8ViewModel

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      MyApplicationTheme {
        val viewModel: Elev8ViewModel = viewModel()
        Elev8MainAppShell(viewModel)
      }
    }
  }
}
