package app.calmly.study.ui.theme

import androidx.compose.ui.graphics.Color

// Soft playful pastel Gen-Z tones (light & dark pair helpers)
object CalmlyPastels {
    val LavenderBg = Color(0xFFF3F0FF)
    val LavenderCard = Color(0xFFE7E1FF)
    val LavenderAccent = Color(0xFF6C56DA)

    val MintBg = Color(0xFFEAF8F2)
    val MintCard = Color(0xFFD5F2E6)
    val MintAccent = Color(0xFF288A69)

    val PeachBg = Color(0xFFFFF2EC)
    val PeachCard = Color(0xFFFFDFD3)
    val PeachAccent = Color(0xFFC96441)

    val ButterBg = Color(0xFFFFF9E8)
    val ButterCard = Color(0xFFFFEEBD)
    val ButterAccent = Color(0xFFAA7C16)

    val DarkLavenderCard = Color(0xFF2E2845)
    val DarkMintCard = Color(0xFF1F3830)
    val DarkPeachCard = Color(0xFF3C2923)
    val DarkButterCard = Color(0xFF39311D)

    fun cardTint(index: Int, dark: Boolean): Color {
        val i = ((index % 4) + 4) % 4
        return if (dark) {
            when (i) {
                0 -> DarkLavenderCard
                1 -> DarkMintCard
                2 -> DarkPeachCard
                else -> DarkButterCard
            }
        } else {
            when (i) {
                0 -> LavenderCard
                1 -> MintCard
                2 -> PeachCard
                else -> ButterCard
            }
        }
    }

    fun accentFor(index: Int): Color {
        return when (((index % 4) + 4) % 4) {
            0 -> LavenderAccent
            1 -> MintAccent
            2 -> PeachAccent
            else -> ButterAccent
        }
    }

    val paletteNames = listOf("Lavender", "Mint", "Peach", "Butter")
}

val InkLight = Color(0xFF23202E)
val InkMutedLight = Color(0xFF69617D)
val SurfaceLight = Color(0xFFFCFBFF)

val InkDark = Color(0xFFF3F0FF)
val InkMutedDark = Color(0xFFB9B1D1)
val SurfaceDark = Color(0xFF15131F)
val SurfaceContainerDark = Color(0xFF211E2E)
