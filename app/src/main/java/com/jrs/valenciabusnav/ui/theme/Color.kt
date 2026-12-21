package com.jrs.valenciabusnav.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// EMT Valencia Palette (Red, Dark Charcoal, Clean White)
val ValenciaPrimary = Color(0xFFD32F2F)       // EMT Red
val ValenciaSecondary = Color(0xFF212529)     // Dark Charcoal
val ValenciaAccentAlert = Color(0xFFE53935)   // Alert Red
val ValenciaBackground = Color(0xFFF8F9FA)    // Light Gray Background
val ValenciaSurface = Color(0xFFFFFFFF)       // White Surface
val ValenciaText = Color(0xFF1A1A1A)          // Dark Text

// Gradients
val HubHeaderGradient = Brush.horizontalGradient(
    colors = listOf(Color(0xFFD32F2F), Color(0xFFE53935), Color(0xFFB71C1C))
)

val HubGoldGradient = Brush.linearGradient(
    colors = listOf(Color(0xFF212529), Color(0xFFD32F2F), Color(0xFF1A1A1A))
)

val HubCardGradient = Brush.verticalGradient(
    colors = listOf(Color(0xFFFFFFFF), Color(0xFFF8F9FA))
)
