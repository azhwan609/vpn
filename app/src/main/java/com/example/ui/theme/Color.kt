package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// =====================================================================
// OMEGA TITAN — Authoritative Design System Tokens
// Extracted faithfully from the uploaded visual reference image.
// =====================================================================

// Deep dark navy & midnight-purple background spectrum
val OmegaVoidBg = Color(0xFF060412)
val OmegaMidnightBg = Color(0xFF0B0722)
val OmegaDeepIndigo = Color(0xFF130B34)
val OmegaAmbientViolet = Color(0xFF281363)

// Glassmorphism floating card surfaces
val OmegaGlassCard = Color(0xE817122B)       // Primary floating dark glass
val OmegaGlassCardElevated = Color(0xF01F1838)
val OmegaGlassCardSoft = Color(0xCC130E24)
val OmegaGlassInset = Color(0xFF0F0B1F)      // Copyable URI bar / search input
val OmegaGlassBorder = Color(0x28FFFFFF)     // Subtle specular glass hairline
val OmegaGlassBorderViolet = Color(0x558B6EFF)

// Electric violet & purple neon illumination
val OmegaViolet = Color(0xFF5A3BF6)          // Vivid location card & buttons
val OmegaVioletBright = Color(0xFF7B5CFF)    // Glowing power halo / active state
val OmegaVioletDeep = Color(0xFF4227C9)
val OmegaLavenderGlow = Color(0xFFD6CCFF)    // Soft bright mist aura under controls
val OmegaOrchidHighlight = Color(0xFFF3C8FF) // Glossy edge highlight on Pro pill

// Floating frosty light card (Upgrade / Dedicated IP card)
val OmegaPearlWhite = Color(0xFFF7F5FC)
val OmegaPearlMist = Color(0xFFEBE6F7)
val OmegaObsidianText = Color(0xFF141026)
val OmegaSlateText = Color(0xFF5D5678)

// Typography colors
val OmegaTextPrimary = Color(0xFFF8F6FF)
val OmegaTextSecondary = Color(0xFFA9A2C8)
val OmegaTextMuted = Color(0xFF726B94)

// Accents & semantic states
val OmegaCrownGold = Color(0xFFFFD02C)
val OmegaCrownGoldBg = Color(0xFF332908)
val OmegaCrownGoldLightBg = Color(0xFFFFF3C7)
val OmegaSuccess = Color(0xFF2EE6A6)
val OmegaWarning = Color(0xFFFFB547)
val OmegaError = Color(0xFFFF5C7C)
val OmegaInfo = Color(0xFF5CE1FF)

// Preserved legacy aliases (for existing SHIWA secondary screens)
val ShiwaBgDark = OmegaVoidBg
val ShiwaSurfaceDark = OmegaGlassCardSoft
val ShiwaSurfaceElevated = OmegaGlassCardElevated
val ShiwaSurfaceGlass = OmegaGlassCard
val ShiwaBorderDark = OmegaGlassBorder
val ShiwaBorderGlow = OmegaVioletBright

val ShiwaCyan = OmegaVioletBright
val ShiwaCyanLight = OmegaLavenderGlow
val ShiwaCyanDark = OmegaVioletDeep
val ShiwaTeal = OmegaSuccess
val ShiwaTealDark = Color(0xFF1BA97B)

val ShiwaCardActive = Color(0xFF231850)
val ShiwaCardSelectedBorder = OmegaVioletBright

val ShiwaTextPrimary = OmegaTextPrimary
val ShiwaTextSecondary = OmegaTextSecondary
val ShiwaTextMuted = OmegaTextMuted

val ShiwaVipGold = OmegaCrownGold
val ShiwaVipBg = OmegaCrownGoldBg

val ShiwaError = OmegaError
val ShiwaSuccess = OmegaSuccess
