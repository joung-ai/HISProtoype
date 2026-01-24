package com.neurohis.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * NeuroHIS Clinical Color Palette
 * 
 * Designed for:
 * - High contrast for critical alerts
 * - Low-light clinical environments (dark mode optimized)
 * - Reducing eye strain during long documentation sessions
 * - Modern glassmorphism and gradient effects
 */

// Primary - Deep Medical Blue (Trust, Professionalism)
val Primary = Color(0xFF1565C0)
val PrimaryLight = Color(0xFF5E92F3)
val PrimaryDark = Color(0xFF003C8F)
val OnPrimary = Color(0xFFFFFFFF)

// Secondary - Teal (Healthcare, Vitality)
val Secondary = Color(0xFF00897B)
val SecondaryLight = Color(0xFF4EBAAA)
val SecondaryDark = Color(0xFF005B4F)
val OnSecondary = Color(0xFFFFFFFF)

// Tertiary - Purple (AI/Intelligence indicators)
val Tertiary = Color(0xFF7C4DFF)
val TertiaryLight = Color(0xFFB47CFF)
val TertiaryDark = Color(0xFF3F1DCB)
val OnTertiary = Color(0xFFFFFFFF)

// Background & Surface (Dark Mode Optimized)
val Background = Color(0xFF0D1117)
val BackgroundLight = Color(0xFFF8FAFC)
val Surface = Color(0xFF161B22)
val SurfaceLight = Color(0xFFFFFFFF)
val SurfaceVariant = Color(0xFF21262D)
val SurfaceVariantLight = Color(0xFFF1F5F9)
val OnBackground = Color(0xFFE6EDF3)
val OnBackgroundLight = Color(0xFF1E293B)
val OnSurface = Color(0xFFE6EDF3)
val OnSurfaceLight = Color(0xFF1E293B)

// ===== NEW: Gradient & Glassmorphism Colors =====

// Gradient pairs for backgrounds
val GradientPrimaryStart = Color(0xFF1565C0)
val GradientPrimaryEnd = Color(0xFF0D47A1)
val GradientAccentStart = Color(0xFF667eea)
val GradientAccentEnd = Color(0xFF764ba2)
val GradientTealStart = Color(0xFF00897B)
val GradientTealEnd = Color(0xFF004D40)

// Glassmorphism
val GlassWhite = Color(0xFFFFFFFF).copy(alpha = 0.15f)
val GlassBorder = Color(0xFFFFFFFF).copy(alpha = 0.25f)
val GlassBlur = Color(0xFFFFFFFF).copy(alpha = 0.08f)
val GlassLight = Color(0xFFFFFFFF).copy(alpha = 0.9f)
val GlassLightBorder = Color(0xFF1565C0).copy(alpha = 0.15f)

// Accent hover/focus states
val AccentHover = Color(0xFF2196F3).copy(alpha = 0.12f)
val AccentFocus = Color(0xFF1565C0).copy(alpha = 0.20f)
val AccentPressed = Color(0xFF1565C0).copy(alpha = 0.30f)

// Shimmer animation
val ShimmerBase = Color(0xFFE0E0E0)
val ShimmerHighlight = Color(0xFFF5F5F5)
