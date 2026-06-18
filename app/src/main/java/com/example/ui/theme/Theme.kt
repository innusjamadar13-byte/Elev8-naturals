package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme =
  darkColorScheme(
    primary = GoldAccent,
    secondary = LightPrimaryGreen,
    tertiary = GoldAccentLight,
    background = CharcoalGreen,
    surface = CharcoalGreen,
    onPrimary = CharcoalGreen,
    onSecondary = CharcoalGreen,
    onBackground = OffWhiteBg,
    onSurface = OffWhiteBg
  )

private val LightColorScheme =
  lightColorScheme(
    primary = PrimaryGreen,
    secondary = GoldAccent,
    tertiary = LightPrimaryGreen,
    background = OffWhiteBg,
    surface = PureWhite,
    onPrimary = PureWhite,
    onSecondary = CharcoalGreen,
    onBackground = DarkText,
    onSurface = DarkText
  )

@Composable
fun MyApplicationTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  // Disabling dynamic colors to strictly enforce the brand's Green, White & Gold premium palette
  dynamicColor: Boolean = false,
  content: @Composable () -> Unit,
) {
  val colorScheme =
    when {
      dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
        val context = LocalContext.current
        if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
      }

      darkTheme -> DarkColorScheme
      else -> LightColorScheme
    }

  MaterialTheme(colorScheme = colorScheme, typography = Typography, content = content)
}
