package com.example.ui.theme

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// Flagship Midnight Obsidian & Aurora Broadcast Palette
val StadiumBg = Color(0xFF050811)
val StadiumBgDeep = Color(0xFF0B1120)
val StadiumSurface = Color(0xFF0F172A)
val StadiumSurfaceVariant = Color(0xFF162033)
val StadiumSurfaceElevated = Color(0xFF1E293B)
val StadiumGlass = Color(0xD9111A2E)
val StadiumOutline = Color(0xFF2B3A55)
val StadiumOutlineSubtle = Color(0xFF1C273D)

val PitchEmerald = Color(0xFF00F59B)
val PitchEmeraldDeep = Color(0xFF00C978)
val OnPitchEmerald = Color(0xFF002413)
val PitchEmeraldContainer = Color(0xFF083A28)
val OnPitchEmeraldContainer = Color(0xFFA7FFE0)

val FloodlightCyan = Color(0xFF22D3EE)
val ElectricAzure = Color(0xFF3B82F6)
val OnFloodlightCyan = Color(0xFF00222C)
val FloodlightContainer = Color(0xFF0C324A)
val OnFloodlightContainer = Color(0xFFC2F0FF)

val AuroraViolet = Color(0xFF8B5CF6)
val RoyalIndigo = Color(0xFF6366F1)

val TrophyGold = Color(0xFFFFB74D)
val AmberDeep = Color(0xFFF59E0B)
val OnTrophyGold = Color(0xFF2E1A00)
val TrophyGoldContainer = Color(0xFF3F2806)
val OnTrophyGoldContainer = Color(0xFFFFE0B2)

val LiveCrimson = Color(0xFFFF2E5B)
val LiveCoral = Color(0xFFFF6B6B)
val OnLiveCrimson = Color(0xFFFFFFFF)
val LiveCrimsonContainer = Color(0xFF4C0D1E)
val OnLiveCrimsonContainer = Color(0xFFFFD8E1)

val TextPrimary = Color(0xFFF8FAFC)
val TextSecondary = Color(0xFF94A3B8)
val TextMuted = Color(0xFF64748B)

/**
 * Reusable multi-stop gradient tokens for flagship glassmorphic cards, CTAs, and glows.
 */
object AlooshGradients {
    val BackgroundMesh = Brush.verticalGradient(
        colors = listOf(
            StadiumBg,
            StadiumBgDeep,
            Color(0xFF070B16),
        ),
    )

    val PrimaryCta = Brush.horizontalGradient(
        colors = listOf(
            PitchEmerald,
            FloodlightCyan,
        ),
    )

    val PrimaryCtaSubtle = Brush.horizontalGradient(
        colors = listOf(
            PitchEmerald.copy(alpha = 0.22f),
            FloodlightCyan.copy(alpha = 0.18f),
        ),
    )

    val EmeraldCyanBorder = Brush.linearGradient(
        colors = listOf(
            PitchEmerald.copy(alpha = 0.85f),
            FloodlightCyan.copy(alpha = 0.70f),
            AuroraViolet.copy(alpha = 0.55f),
        ),
    )

    val BeinHeroSurface = Brush.linearGradient(
        colors = listOf(
            AuroraViolet.copy(alpha = 0.28f),
            RoyalIndigo.copy(alpha = 0.18f),
            StadiumSurface,
        ),
        start = Offset(0f, 0f),
        end = Offset(900f, 400f),
    )

    val BeinHeroBorder = Brush.horizontalGradient(
        colors = listOf(
            AuroraViolet.copy(alpha = 0.85f),
            FloodlightCyan.copy(alpha = 0.65f),
            PitchEmerald.copy(alpha = 0.65f),
        ),
    )

    val GlassCardSurface = Brush.linearGradient(
        colors = listOf(
            StadiumSurfaceVariant.copy(alpha = 0.88f),
            StadiumSurface.copy(alpha = 0.94f),
        ),
    )

    val ActiveChannelSurface = Brush.linearGradient(
        colors = listOf(
            PitchEmerald.copy(alpha = 0.16f),
            FloodlightCyan.copy(alpha = 0.10f),
            StadiumSurfaceElevated.copy(alpha = 0.96f),
        ),
    )

    val GlassHairlineBorder = Brush.linearGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.18f),
            Color.White.copy(alpha = 0.05f),
        ),
    )

    val LiveBadgeGradient = Brush.horizontalGradient(
        colors = listOf(
            LiveCrimson,
            LiveCoral,
        ),
    )

    val AmberBadgeGradient = Brush.horizontalGradient(
        colors = listOf(
            TrophyGold.copy(alpha = 0.26f),
            AmberDeep.copy(alpha = 0.16f),
        ),
    )

    val InstagramSurface = Brush.linearGradient(
        colors = listOf(
            Color(0xFFF58529).copy(alpha = 0.18f),
            Color(0xFFDD2A7B).copy(alpha = 0.20f),
            Color(0xFF8134AF).copy(alpha = 0.16f),
        ),
    )

    val InstagramBorder = Brush.horizontalGradient(
        colors = listOf(
            Color(0xFFFEDA77).copy(alpha = 0.75f),
            Color(0xFFDD2A7B).copy(alpha = 0.75f),
            Color(0xFF8134AF).copy(alpha = 0.70f),
        ),
    )

    val TelegramSurface = Brush.linearGradient(
        colors = listOf(
            Color(0xFF2AABEE).copy(alpha = 0.22f),
            ElectricAzure.copy(alpha = 0.14f),
        ),
    )

    val TelegramBorder = Brush.horizontalGradient(
        colors = listOf(
            Color(0xFF38BDF8).copy(alpha = 0.80f),
            Color(0xFF229ED9).copy(alpha = 0.65f),
        ),
    )
}
