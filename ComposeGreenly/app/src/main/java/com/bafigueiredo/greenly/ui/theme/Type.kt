package com.bafigueiredo.greenly.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.bafigueiredo.greenly.R

// Fontes do design: Syne (títulos) e JetBrains Mono (rótulos, números e chips).
val Syne = FontFamily(Font(R.font.syne))
val JetBrainsMono = FontFamily(Font(R.font.jetbrains_mono))

// Tamanhos em `sp`: acompanham o tamanho de fonte escolhido pelo usuário nas configurações.
val GreenlyTypography = Typography(
    headlineLarge = TextStyle(fontFamily = Syne, fontSize = 32.sp, lineHeight = 38.sp),
    headlineMedium = TextStyle(fontFamily = Syne, fontSize = 26.sp, lineHeight = 32.sp),
    titleLarge = TextStyle(fontSize = 22.sp, lineHeight = 28.sp),
    titleMedium = TextStyle(fontFamily = JetBrainsMono, fontSize = 16.sp, lineHeight = 22.sp),
    bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 20.sp),
    labelLarge = TextStyle(fontFamily = JetBrainsMono, fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium),
    labelMedium = TextStyle(fontFamily = JetBrainsMono, fontSize = 12.sp, lineHeight = 16.sp)
)
