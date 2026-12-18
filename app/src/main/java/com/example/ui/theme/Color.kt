package com.example.ui.theme

import androidx.compose.ui.graphics.Color

enum class ChatifyThemePreset(
    val id: String,
    val displayName: String,
    val subtitle: String,
    val isDark: Boolean,
    val swatchPrimary: Color,
    val swatchSurface: Color,
    val previewBubbleOut: Color,
    val previewBubbleIn: Color,
    val previewChatBg: Color
) {
    IOS_LIGHT(
        id = "ios_whatsapp_light",
        displayName = "iOS Light",
        subtitle = "Classic soft mint & sandstone",
        isDark = false,
        swatchPrimary = Color(0xFF007AFF),
        swatchSurface = Color(0xFFFFFFFF),
        previewBubbleOut = Color(0xFFD9FDD3),
        previewBubbleIn = Color(0xFFFFFFFF),
        previewChatBg = Color(0xFFEFEAE2)
    ),
    IOS_DARK(
        id = "ios_whatsapp_dark",
        displayName = "iOS Dark",
        subtitle = "True OLED black & pine",
        isDark = true,
        swatchPrimary = Color(0xFF0A84FF),
        swatchSurface = Color(0xFF1C1C1E),
        previewBubbleOut = Color(0xFF005C4B),
        previewBubbleIn = Color(0xFF1F2C34),
        previewChatBg = Color(0xFF0B141A)
    ),
    OBSIDIAN_EMERALD(
        id = "obsidian_emerald",
        displayName = "Obsidian Emerald",
        subtitle = "Deep glass & luminous mint",
        isDark = true,
        swatchPrimary = Color(0xFF10B981),
        swatchSurface = Color(0xFF0A1114),
        previewBubbleOut = Color(0xFF0E4F3D),
        previewBubbleIn = Color(0xFF162229),
        previewChatBg = Color(0xFF080E11)
    ),
    DAYLIGHT_SAGE(
        id = "daylight_sage",
        displayName = "Daylight Sage",
        subtitle = "Crisp parchment & botanical teal",
        isDark = false,
        swatchPrimary = Color(0xFF0D9488),
        swatchSurface = Color(0xFFF6F9F8),
        previewBubbleOut = Color(0xFF0D9488),
        previewBubbleIn = Color(0xFFFFFFFF),
        previewChatBg = Color(0xFFF4F7F6)
    ),
    MIDNIGHT_INDIGO(
        id = "midnight_indigo",
        displayName = "Midnight Indigo",
        subtitle = "Deep slate & electric cyan-violet",
        isDark = true,
        swatchPrimary = Color(0xFF6366F1),
        swatchSurface = Color(0xFF0B0E1A),
        previewBubbleOut = Color(0xFF3730A3),
        previewBubbleIn = Color(0xFF18203A),
        previewChatBg = Color(0xFF070914)
    ),
    ROSE_QUARTZ(
        id = "rose_quartz",
        displayName = "Rose Quartz",
        subtitle = "Warm velvet & dusk coral",
        isDark = true,
        swatchPrimary = Color(0xFFF472B6),
        swatchSurface = Color(0xFF140C12),
        previewBubbleOut = Color(0xFF831843),
        previewBubbleIn = Color(0xFF281722),
        previewChatBg = Color(0xFF10080D)
    );

    companion object {
        fun fromId(id: String?): ChatifyThemePreset =
            entries.firstOrNull { it.id == id } ?: IOS_LIGHT
    }
}

enum class PresenceIndicator(
    val code: String,
    val label: String,
    val color: Color,
    val description: String
) {
    ONLINE("ONLINE", "Available", Color(0xFF25D366), "Ready to chat now"),
    FOCUS("FOCUS", "Focus Mode", Color(0xFF5856D6), "Only urgent calls"),
    AWAY("AWAY", "Stepped Away", Color(0xFFFF9500), "Will reply soon"),
    ENCRYPTED("ENCRYPTED", "Vault Only", Color(0xFF007AFF), "Verified chats only"),
    DO_NOT_DISTURB("DND", "Quiet", Color(0xFFFF3B30), "Notifications muted");

    companion object {
        fun fromCode(code: String?): PresenceIndicator =
            entries.firstOrNull { it.code == code } ?: ONLINE
    }
}

// Brand & semantic accent tokens
val IosBlueLight = Color(0xFF007AFF)
val IosBlueDark = Color(0xFF0A84FF)
val WhatsAppGreen = Color(0xFF25D366)
val WhatsAppTealDark = Color(0xFF005C4B)
val WhatsAppMintLight = Color(0xFFD9FDD3)
val WhatsAppReadBlueLight = Color(0xFF34B7F1)
val WhatsAppReadBlueDark = Color(0xFF53BDEB)
val EmeraldGlow = Color(0xFF10B981)
val EmeraldDeep = Color(0xFF064E3B)
val CyanAccent = Color(0xFF06B6D4)
val AmberPending = Color(0xFFF59E0B)
val RedDestructive = Color(0xFFFF3B30)
val ReadTickBlue = Color(0xFF34B7F1)

// iOS WhatsApp Light
val IosLightBg = Color(0xFFFFFFFF)
val IosLightGroupedBg = Color(0xFFF2F2F7)
val IosLightCard = Color(0xFFFFFFFF)
val IosLightInputBg = Color(0xFFEFEFF4)
val IosLightSeparator = Color(0xFFC6C6C8)
val IosLightTextPrimary = Color(0xFF111B21)
val IosLightTextSecondary = Color(0xFF667781)
val IosLightChatBg = Color(0xFFEFEAE2)

// iOS WhatsApp Dark
val IosDarkBg = Color(0xFF000000)
val IosDarkCard = Color(0xFF1C1C1E)
val IosDarkSurfaceHigh = Color(0xFF2C2C2E)
val IosDarkSurfaceHighest = Color(0xFF3A3A3C)
val IosDarkSeparator = Color(0xFF38383A)
val IosDarkTextPrimary = Color(0xFFE9EDEF)
val IosDarkTextSecondary = Color(0xFF8696A0)
val IosDarkChatBg = Color(0xFF0B141A)

// Obsidian Emerald (dark)
val ObsidianBg = Color(0xFF080E11)
val ObsidianSurface = Color(0xFF0F171C)
val ObsidianSurfaceHigh = Color(0xFF162127)
val ObsidianSurfaceHighest = Color(0xFF1E2C34)
val ObsidianOutline = Color(0xFF283A44)
val ObsidianTextPrimary = Color(0xFFEBF4F2)
val ObsidianTextSecondary = Color(0xFF8BA3A8)

// Daylight Sage (light)
val SageBg = Color(0xFFF4F7F6)
val SageSurface = Color(0xFFFFFFFF)
val SageSurfaceHigh = Color(0xFFE8F0ED)
val SageSurfaceHighest = Color(0xFFDBE6E2)
val SageOutline = Color(0xFFC2D4CD)
val SageTextPrimary = Color(0xFF0F2421)
val SageTextSecondary = Color(0xFF4F6B66)

// Midnight Indigo (dark)
val IndigoBg = Color(0xFF070914)
val IndigoSurface = Color(0xFF101528)
val IndigoSurfaceHigh = Color(0xFF18203A)
val IndigoSurfaceHighest = Color(0xFF222D4E)
val IndigoOutline = Color(0xFF2F3D66)
val IndigoTextPrimary = Color(0xFFEEF1FF)
val IndigoTextSecondary = Color(0xFF939EC4)

// Rose Quartz (dark)
val RoseBg = Color(0xFF10080D)
val RoseSurface = Color(0xFF1B1017)
val RoseSurfaceHigh = Color(0xFF271721)
val RoseSurfaceHighest = Color(0xFF35202D)
val RoseOutline = Color(0xFF4B2E40)
val RoseTextPrimary = Color(0xFFFDF0F6)
val RoseTextSecondary = Color(0xFFB995A8)
