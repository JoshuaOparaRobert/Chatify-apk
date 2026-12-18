package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class ChatifyExtras(
    val preset: ChatifyThemePreset,
    val isDark: Boolean,
    val isIosStyle: Boolean,
    val chatBackground: Color,
    val composerBarSurface: Color,
    val bubbleOutgoing: Color,
    val bubbleOutgoingText: Color,
    val bubbleIncoming: Color,
    val bubbleIncomingText: Color,
    val bubbleTimestampOutgoing: Color,
    val bubbleTimestampIncoming: Color,
    val glassPillSurface: Color,
    val glassPillBorder: Color,
    val navBarSurface: Color,
    val subtleDivider: Color,
    val statusRingUnread: Color,
    val statusRingViewed: Color,
    val readTickColor: Color,
    val pendingTickColor: Color,
    val encryptedBadgeBg: Color,
    val encryptedBadgeFg: Color,
    val systemNoticeBg: Color,
    val systemNoticeFg: Color,
    val onlineGreen: Color,
    val showDarkWallpaper: Boolean
)

val LocalChatifyExtras = staticCompositionLocalOf {
    iosLightExtras()
}

private fun iosLightExtras() = ChatifyExtras(
    preset = ChatifyThemePreset.IOS_LIGHT,
    isDark = false,
    isIosStyle = true,
    chatBackground = IosLightChatBg,
    composerBarSurface = Color(0xFFF6F6F6),
    bubbleOutgoing = WhatsAppMintLight,
    bubbleOutgoingText = IosLightTextPrimary,
    bubbleIncoming = Color(0xFFFFFFFF),
    bubbleIncomingText = IosLightTextPrimary,
    bubbleTimestampOutgoing = Color(0xFF5D7A63),
    bubbleTimestampIncoming = IosLightTextSecondary,
    glassPillSurface = Color(0xF0F7F7F7),
    glassPillBorder = Color(0x28000000),
    navBarSurface = Color(0xF5F7F7F7),
    subtleDivider = Color(0x333C3C43),
    statusRingUnread = WhatsAppGreen,
    statusRingViewed = Color(0xFFC7C7CC),
    readTickColor = WhatsAppReadBlueLight,
    pendingTickColor = Color(0xFF8E8E93),
    encryptedBadgeBg = Color(0x1825D366),
    encryptedBadgeFg = Color(0xFF15803D),
    systemNoticeBg = Color(0xFFFFEECD),
    systemNoticeFg = Color(0xFF54656F),
    onlineGreen = WhatsAppGreen,
    showDarkWallpaper = false
)

private fun iosDarkExtras() = ChatifyExtras(
    preset = ChatifyThemePreset.IOS_DARK,
    isDark = true,
    isIosStyle = true,
    chatBackground = IosDarkChatBg,
    composerBarSurface = Color(0xFF161618),
    bubbleOutgoing = WhatsAppTealDark,
    bubbleOutgoingText = IosDarkTextPrimary,
    bubbleIncoming = Color(0xFF1F2C34),
    bubbleIncomingText = IosDarkTextPrimary,
    bubbleTimestampOutgoing = Color(0xFF99BEB7),
    bubbleTimestampIncoming = IosDarkTextSecondary,
    glassPillSurface = Color(0xEE1C1C1E),
    glassPillBorder = Color(0x33FFFFFF),
    navBarSurface = Color(0xF2161618),
    subtleDivider = Color(0x6638383A),
    statusRingUnread = WhatsAppGreen,
    statusRingViewed = Color(0xFF48484A),
    readTickColor = WhatsAppReadBlueDark,
    pendingTickColor = Color(0xFF8696A0),
    encryptedBadgeBg = Color(0x2425D366),
    encryptedBadgeFg = Color(0xFF4ADE80),
    systemNoticeBg = Color(0xFF182229),
    systemNoticeFg = Color(0xFFFFD279),
    onlineGreen = WhatsAppGreen,
    showDarkWallpaper = true
)

private fun obsidianExtras() = ChatifyExtras(
    preset = ChatifyThemePreset.OBSIDIAN_EMERALD,
    isDark = true,
    isIosStyle = false,
    chatBackground = ObsidianBg,
    composerBarSurface = Color(0xE6101B21),
    bubbleOutgoing = Color(0xFF0E4F3D),
    bubbleOutgoingText = Color(0xFFECFDF5),
    bubbleIncoming = Color(0xFF162229),
    bubbleIncomingText = Color(0xFFE7F2F0),
    bubbleTimestampOutgoing = Color(0xFFA7F3D0).copy(alpha = 0.72f),
    bubbleTimestampIncoming = Color(0xFF8BA3A8),
    glassPillSurface = Color(0xE6101B21),
    glassPillBorder = Color(0x3D10B981),
    navBarSurface = Color(0xEC0D161B),
    subtleDivider = Color(0xFF283A44).copy(alpha = 0.55f),
    statusRingUnread = Color(0xFF10B981),
    statusRingViewed = Color(0xFF334752),
    readTickColor = Color(0xFF38BDF8),
    pendingTickColor = Color(0xFFF59E0B),
    encryptedBadgeBg = Color(0x2410B981),
    encryptedBadgeFg = Color(0xFF34D399),
    systemNoticeBg = Color(0xFF162229),
    systemNoticeFg = Color(0xFFA7F3D0),
    onlineGreen = Color(0xFF10B981),
    showDarkWallpaper = true
)

private fun daylightExtras() = ChatifyExtras(
    preset = ChatifyThemePreset.DAYLIGHT_SAGE,
    isDark = false,
    isIosStyle = false,
    chatBackground = SageBg,
    composerBarSurface = Color(0xF5FFFFFF),
    bubbleOutgoing = Color(0xFF0D9488),
    bubbleOutgoingText = Color(0xFFFFFFFF),
    bubbleIncoming = Color(0xFFFFFFFF),
    bubbleIncomingText = Color(0xFF0F2421),
    bubbleTimestampOutgoing = Color(0xFFFFFFFF).copy(alpha = 0.78f),
    bubbleTimestampIncoming = Color(0xFF4F6B66),
    glassPillSurface = Color(0xEBFFFFFF),
    glassPillBorder = Color(0x400D9488),
    navBarSurface = Color(0xF0FFFFFF),
    subtleDivider = Color(0x1A0F2421),
    statusRingUnread = Color(0xFF0D9488),
    statusRingViewed = Color(0xFFB4C8C1),
    readTickColor = Color(0xFF7DD3FC),
    pendingTickColor = Color(0xFFFBBF24),
    encryptedBadgeBg = Color(0x1A0D9488),
    encryptedBadgeFg = Color(0xFF0F766E),
    systemNoticeBg = Color(0xFFE8F0ED),
    systemNoticeFg = Color(0xFF0F766E),
    onlineGreen = Color(0xFF0D9488),
    showDarkWallpaper = false
)

private fun indigoExtras() = ChatifyExtras(
    preset = ChatifyThemePreset.MIDNIGHT_INDIGO,
    isDark = true,
    isIosStyle = false,
    chatBackground = IndigoBg,
    composerBarSurface = Color(0xE611172D),
    bubbleOutgoing = Color(0xFF3730A3),
    bubbleOutgoingText = Color(0xFFEEF2FF),
    bubbleIncoming = Color(0xFF18203A),
    bubbleIncomingText = Color(0xFFE8EDFF),
    bubbleTimestampOutgoing = Color(0xFFC7D2FE),
    bubbleTimestampIncoming = Color(0xFF939EC4),
    glassPillSurface = Color(0xE611172D),
    glassPillBorder = Color(0x456366F1),
    navBarSurface = Color(0xEC0E1326),
    subtleDivider = Color(0x402F3D66),
    statusRingUnread = Color(0xFF818CF8),
    statusRingViewed = Color(0xFF34416E),
    readTickColor = Color(0xFF38BDF8),
    pendingTickColor = Color(0xFFFBBF24),
    encryptedBadgeBg = Color(0x266366F1),
    encryptedBadgeFg = Color(0xFFA5B4FC),
    systemNoticeBg = Color(0xFF18203A),
    systemNoticeFg = Color(0xFFC7D2FE),
    onlineGreen = Color(0xFF10B981),
    showDarkWallpaper = true
)

private fun roseExtras() = ChatifyExtras(
    preset = ChatifyThemePreset.ROSE_QUARTZ,
    isDark = true,
    isIosStyle = false,
    chatBackground = RoseBg,
    composerBarSurface = Color(0xE61E111A),
    bubbleOutgoing = Color(0xFF831843),
    bubbleOutgoingText = Color(0xFFFDF2F8),
    bubbleIncoming = Color(0xFF281722),
    bubbleIncomingText = Color(0xFFFAEBF3),
    bubbleTimestampOutgoing = Color(0xFFFBCFE8),
    bubbleTimestampIncoming = Color(0xFFB995A8),
    glassPillSurface = Color(0xE61E111A),
    glassPillBorder = Color(0x45F472B6),
    navBarSurface = Color(0xEC180D15),
    subtleDivider = Color(0x454B2E40),
    statusRingUnread = Color(0xFFF472B6),
    statusRingViewed = Color(0xFF543547),
    readTickColor = Color(0xFF7DD3FC),
    pendingTickColor = Color(0xFFFBBF24),
    encryptedBadgeBg = Color(0x26F472B6),
    encryptedBadgeFg = Color(0xFFF9A8D4),
    systemNoticeBg = Color(0xFF281722),
    systemNoticeFg = Color(0xFFF9A8D4),
    onlineGreen = Color(0xFF10B981),
    showDarkWallpaper = true
)

private val ChatifyShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun ChatifyTheme(
    preset: ChatifyThemePreset = ChatifyThemePreset.IOS_LIGHT,
    content: @Composable () -> Unit
) {
    val colorScheme = when (preset) {
        ChatifyThemePreset.IOS_LIGHT -> lightColorScheme(
            primary = IosBlueLight,
            onPrimary = Color.White,
            primaryContainer = Color(0xFFD9FDD3),
            onPrimaryContainer = Color(0xFF111B21),
            secondary = WhatsAppGreen,
            onSecondary = Color.White,
            secondaryContainer = Color(0xFFE5F2FF),
            onSecondaryContainer = Color(0xFF0055B3),
            tertiary = Color(0xFFFF9500),
            background = IosLightBg,
            onBackground = IosLightTextPrimary,
            surface = IosLightCard,
            onSurface = IosLightTextPrimary,
            surfaceVariant = IosLightInputBg,
            onSurfaceVariant = IosLightTextSecondary,
            surfaceContainerLowest = Color(0xFFFFFFFF),
            surfaceContainerLow = Color(0xFFFAFAFC),
            surfaceContainer = IosLightGroupedBg,
            surfaceContainerHigh = IosLightInputBg,
            surfaceContainerHighest = Color(0xFFE5E5EA),
            outline = IosLightSeparator,
            outlineVariant = Color(0xFFE5E5EA),
            error = RedDestructive,
            onError = Color.White
        )

        ChatifyThemePreset.IOS_DARK -> darkColorScheme(
            primary = IosBlueDark,
            onPrimary = Color.White,
            primaryContainer = WhatsAppTealDark,
            onPrimaryContainer = IosDarkTextPrimary,
            secondary = WhatsAppGreen,
            onSecondary = Color(0xFF042612),
            secondaryContainer = Color(0xFF18344B),
            onSecondaryContainer = Color(0xFF9ACBFF),
            tertiary = Color(0xFFFF9F0A),
            background = IosDarkBg,
            onBackground = IosDarkTextPrimary,
            surface = IosDarkCard,
            onSurface = IosDarkTextPrimary,
            surfaceVariant = IosDarkSurfaceHigh,
            onSurfaceVariant = IosDarkTextSecondary,
            surfaceContainerLowest = IosDarkBg,
            surfaceContainerLow = Color(0xFF121214),
            surfaceContainer = IosDarkCard,
            surfaceContainerHigh = IosDarkSurfaceHigh,
            surfaceContainerHighest = IosDarkSurfaceHighest,
            outline = IosDarkSeparator,
            outlineVariant = Color(0xFF2C2C2E),
            error = Color(0xFFFF453A),
            onError = Color.White
        )

        ChatifyThemePreset.OBSIDIAN_EMERALD -> darkColorScheme(
            primary = EmeraldGlow,
            onPrimary = Color(0xFF022C22),
            primaryContainer = Color(0xFF0B3B2E),
            onPrimaryContainer = Color(0xFFA7F3D0),
            secondary = CyanAccent,
            onSecondary = Color(0xFF083344),
            secondaryContainer = Color(0xFF102E38),
            onSecondaryContainer = Color(0xFFA5F3FC),
            tertiary = AmberPending,
            background = ObsidianBg,
            onBackground = ObsidianTextPrimary,
            surface = ObsidianSurface,
            onSurface = ObsidianTextPrimary,
            surfaceVariant = ObsidianSurfaceHigh,
            onSurfaceVariant = ObsidianTextSecondary,
            surfaceContainerLowest = ObsidianBg,
            surfaceContainerLow = ObsidianSurface,
            surfaceContainer = ObsidianSurfaceHigh,
            surfaceContainerHigh = ObsidianSurfaceHighest,
            surfaceContainerHighest = Color(0xFF24343E),
            outline = ObsidianOutline,
            outlineVariant = Color(0xFF1D2C34),
            error = RedDestructive,
            onError = Color.White
        )

        ChatifyThemePreset.DAYLIGHT_SAGE -> lightColorScheme(
            primary = Color(0xFF0D9488),
            onPrimary = Color.White,
            primaryContainer = Color(0xFFCCFBF1),
            onPrimaryContainer = Color(0xFF115E59),
            secondary = Color(0xFF0284C7),
            onSecondary = Color.White,
            secondaryContainer = Color(0xFFE0F2FE),
            onSecondaryContainer = Color(0xFF0C4A6E),
            tertiary = Color(0xFFD97706),
            background = SageBg,
            onBackground = SageTextPrimary,
            surface = SageSurface,
            onSurface = SageTextPrimary,
            surfaceVariant = SageSurfaceHigh,
            onSurfaceVariant = SageTextSecondary,
            surfaceContainerLowest = SageSurface,
            surfaceContainerLow = SageBg,
            surfaceContainer = SageSurfaceHigh,
            surfaceContainerHigh = SageSurfaceHighest,
            surfaceContainerHighest = Color(0xFFCFDDD8),
            outline = SageOutline,
            outlineVariant = Color(0xFFD7E4DF),
            error = Color(0xFFDC2626),
            onError = Color.White
        )

        ChatifyThemePreset.MIDNIGHT_INDIGO -> darkColorScheme(
            primary = Color(0xFF818CF8),
            onPrimary = Color(0xFF1E1B4B),
            primaryContainer = Color(0xFF282B5E),
            onPrimaryContainer = Color(0xFFE0E7FF),
            secondary = Color(0xFF38BDF8),
            onSecondary = Color(0xFF082F49),
            secondaryContainer = Color(0xFF142B49),
            onSecondaryContainer = Color(0xFFBAE6FD),
            tertiary = AmberPending,
            background = IndigoBg,
            onBackground = IndigoTextPrimary,
            surface = IndigoSurface,
            onSurface = IndigoTextPrimary,
            surfaceVariant = IndigoSurfaceHigh,
            onSurfaceVariant = IndigoTextSecondary,
            surfaceContainerLowest = IndigoBg,
            surfaceContainerLow = IndigoSurface,
            surfaceContainer = IndigoSurfaceHigh,
            surfaceContainerHigh = IndigoSurfaceHighest,
            surfaceContainerHighest = Color(0xFF2B3860),
            outline = IndigoOutline,
            outlineVariant = Color(0xFF1D2745),
            error = RedDestructive,
            onError = Color.White
        )

        ChatifyThemePreset.ROSE_QUARTZ -> darkColorScheme(
            primary = Color(0xFFF472B6),
            onPrimary = Color(0xFF4A0A26),
            primaryContainer = Color(0xFF4A1833),
            onPrimaryContainer = Color(0xFFFCE7F3),
            secondary = Color(0xFFFB7185),
            onSecondary = Color(0xFF4C0519),
            secondaryContainer = Color(0xFF3D1924),
            onSecondaryContainer = Color(0xFFFFE4E6),
            tertiary = Color(0xFFFBBF24),
            background = RoseBg,
            onBackground = RoseTextPrimary,
            surface = RoseSurface,
            onSurface = RoseTextPrimary,
            surfaceVariant = RoseSurfaceHigh,
            onSurfaceVariant = RoseTextSecondary,
            surfaceContainerLowest = RoseBg,
            surfaceContainerLow = RoseSurface,
            surfaceContainer = RoseSurfaceHigh,
            surfaceContainerHigh = RoseSurfaceHighest,
            surfaceContainerHighest = Color(0xFF422737),
            outline = RoseOutline,
            outlineVariant = Color(0xFF331D2A),
            error = Color(0xFFFB7185),
            onError = Color(0xFF4C0519)
        )
    }

    val extras = when (preset) {
        ChatifyThemePreset.IOS_LIGHT -> iosLightExtras()
        ChatifyThemePreset.IOS_DARK -> iosDarkExtras()
        ChatifyThemePreset.OBSIDIAN_EMERALD -> obsidianExtras()
        ChatifyThemePreset.DAYLIGHT_SAGE -> daylightExtras()
        ChatifyThemePreset.MIDNIGHT_INDIGO -> indigoExtras()
        ChatifyThemePreset.ROSE_QUARTZ -> roseExtras()
    }

    CompositionLocalProvider(LocalChatifyExtras provides extras) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = ChatifyShapes,
            content = content
        )
    }
}
