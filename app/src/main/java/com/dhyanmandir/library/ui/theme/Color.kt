package com.dhyanmandir.library.ui.theme

import androidx.compose.ui.graphics.Color

// ==========================================
// Modern Vibrant Color Palette - Light Theme
// ==========================================
val PrimaryBlue = Color(0xFF0D47A1)       // Deep Navy - primary brand
val PrimaryLight = Color(0xFF1565C0)      // Lighter navy for hover states
val PrimaryContainer = Color(0xFFE3F2FD)  // Very light blue container
val OnPrimaryContainer = Color(0xFF002171) // Dark text on container

val SecondaryTeal = Color(0xFF00796B)     // Vibrant Teal - accent
val SecondaryLight = Color(0xFF009688)    // Lighter teal
val SecondaryContainer = Color(0xFFE0F2F1) // Very light teal container
val OnSecondaryContainer = Color(0xFF003634) // Dark text on container

val TertiaryPurple = Color(0xFF6A1B9A)    // Electric Purple - tertiary
val TertiaryContainer = Color(0xFFF3E5F5) // Very light purple container
val OnTertiaryContainer = Color(0xFF311B92) // Dark text on container

val SurfaceLight = Color(0xFFFFFFFF)      // Pure white surface
val BackgroundLight = Color(0xFFFAFAFA)   // Off-white background
val OnSurface = Color(0xFF1C1B1F)         // Near black text on light
val OnSurfaceVariant = Color(0xFF49454F)  // Medium gray text

val OutlineLight = Color(0xFF79747E)      // Border/divider light
val OutlineVariantLight = Color(0xFFCAC4D0) // Subtle border light

// Status colors (kept for business logic)
val ProfitGreen = Color(0xFF2E7D32)
val LossRed = Color(0xFFE53935)
val AmberDue = Color(0xFFFF8F00)
val DueYellow = Color(0xFFFFD600)
val CashBlue = Color(0xFF1E88E5)
val OnlinePurple = Color(0xFF8E24AA)
val PartialDue = Color(0xFFFFA000)
val PaidGreen = Color(0xFF388E3C)

// ==========================================
// Modern Vibrant Color Palette - Dark Theme
// ==========================================
val PrimaryBlueDark = Color(0xFF90CAF9)   // Bright blue for dark mode
val PrimaryLightDark = Color(0xFFBBDEFB)  // Even lighter blue
val PrimaryContainerDark = Color(0xFF1A237E) // Deep navy container
val OnPrimaryContainerDark = Color(0xFFE8EAF6) // Light text on container

val SecondaryTealDark = Color(0xFF4DB6AC) // Vibrant teal for dark
val SecondaryLightDark = Color(0xFF80CBC4) // Lighter teal
val SecondaryContainerDark = Color(0xFF004D40) // Deep teal container
val OnSecondaryContainerDark = Color(0xFFE0F2F1) // Light text on container

val TertiaryPurpleDark = Color(0xFFCE93D8) // Bright purple for dark
val TertiaryContainerDark = Color(0xFF4A148C) // Deep purple container
val OnTertiaryContainerDark = Color(0xFFF3E5F5) // Light text on container

val SurfaceDark = Color(0xFF1A1B2E)       // Dark charcoal surface (not pure black)
val BackgroundDark = Color(0xFF12121A)    // Slightly darker background
val OnSurfaceDark = Color(0xFFE6E1E5)     // Light text on dark
val OnSurfaceVariantDark = Color(0xFFCAC4D0) // Medium light text

val OutlineDark = Color(0xFF938F99)       // Border/divider dark
val OutlineVariantDark = Color(0xFF49454F) // Subtle border dark

// Convenience: alias old green names to new palette for backward compatibility
val GreenPrimary = PrimaryBlue
val GreenPrimaryDark = PrimaryBlueDark
val GreenSecondary = SecondaryTeal
