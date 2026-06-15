package com.receiptscanner.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val Light = lightColorScheme(
    primary = seed,
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFB9F6CA),
    onPrimaryContainer = Color(0xFF002106),
    secondary = Color(0xFF52634E),
    onSecondary = Color(0xFFFFFFFF),
    tertiary = Color(0xFF39656C),
    background = Color(0xFFF7FBF2),
    surface = Color(0xFFF7FBF2),
)

private val Dark = darkColorScheme(
    primary = Color(0xFF9BD29A),
    onPrimary = Color(0xFF00390F),
    primaryContainer = Color(0xFF00531A),
    onPrimaryContainer = Color(0xFFB9F6CA),
    secondary = Color(0xFFB7CCB3),
    onSecondary = Color(0xFF233424),
    tertiary = Color(0xFFA1CED5),
    background = Color(0xFF101510),
    surface = Color(0xFF101510),
)

@Composable
fun ReceiptScannerTheme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    val context = LocalContext.current
    val scheme = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        dark -> Dark
        else -> Light
    }
    MaterialTheme(colorScheme = scheme, typography = Typography, content = content)
}
