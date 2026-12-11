package com.sidequests.app.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

enum class AppThemeId(
    val displayName: String,
    val isDark: Boolean,
    val previewBg: Color,
    val previewSurface: Color,
    val previewAccent: Color
) {
    IOS_LIQUID(
        displayName = "iOS Glass",
        isDark = false,
        previewBg = Color(0xFFEAF1FB),
        previewSurface = Color(0xFFFFFFFF),
        previewAccent = Color(0xFF007AFF)
    ),
    OBSIDIAN_INDIGO(
        displayName = "Obsidiana",
        isDark = true,
        previewBg = Color(0xFF0D0F14),
        previewSurface = Color(0xFF151821),
        previewAccent = Color(0xFF8B9DFF)
    ),
    ESPRESSO_CREMA(
        displayName = "Espresso",
        isDark = true,
        previewBg = Color(0xFF171210),
        previewSurface = Color(0xFF221B18),
        previewAccent = Color(0xFFD7A87E)
    ),
    LATTE_ARENA(
        displayName = "Latte Arena",
        isDark = false,
        previewBg = Color(0xFFF6EFE6),
        previewSurface = Color(0xFFFFFBF6),
        previewAccent = Color(0xFF8C5A3C)
    ),
    PASTEL_LAVANDA(
        displayName = "Pastel Lavanda",
        isDark = false,
        previewBg = Color(0xFFF4F1FA),
        previewSurface = Color(0xFFFFFFFF),
        previewAccent = Color(0xFF8673C2)
    ),
    PASTEL_MATCHA(
        displayName = "Pastel Matcha",
        isDark = false,
        previewBg = Color(0xFFF1F7F3),
        previewSurface = Color(0xFFFFFFFF),
        previewAccent = Color(0xFF5D9B79)
    ),
    PASTEL_MELOCOTON(
        displayName = "Pastel Melocotón",
        isDark = false,
        previewBg = Color(0xFFFDF3F0),
        previewSurface = Color(0xFFFFFFFF),
        previewAccent = Color(0xFFD47B6A)
    ),
    BOSQUE_NOCTURNO(
        displayName = "Bosque",
        isDark = true,
        previewBg = Color(0xFF0F1613),
        previewSurface = Color(0xFF17211C),
        previewAccent = Color(0xFF74C69D)
    ),
    NORD_OCEAN(
        displayName = "Nord Océano",
        isDark = true,
        previewBg = Color(0xFF121822),
        previewSurface = Color(0xFF1A2230),
        previewAccent = Color(0xFF72B4E8)
    )
}

fun AppThemeId.toColorScheme(): ColorScheme = when (this) {
    AppThemeId.IOS_LIQUID -> lightColorScheme(
        primary = Color(0xFF007AFF),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFD6EAFF),
        onPrimaryContainer = Color(0xFF002B5C),
        secondary = Color(0xFF32ADE6),
        onSecondary = Color(0xFFFFFFFF),
        tertiary = Color(0xFFAF52DE),
        background = Color(0xFFEAF1FB),
        onBackground = Color(0xFF0F172A),
        surface = Color(0xFFFFFFFF),
        onSurface = Color(0xFF0F172A),
        surfaceVariant = Color(0xFFDCE6F5),
        onSurfaceVariant = Color(0xFF526077),
        outline = Color(0xFFC8D6EA)
    )

    AppThemeId.OBSIDIAN_INDIGO -> darkColorScheme(
        primary = Color(0xFF8B9DFF),
        onPrimary = Color(0xFF0E1329),
        primaryContainer = Color(0xFF232B4D),
        onPrimaryContainer = Color(0xFFDCE1FF),
        secondary = Color(0xFF4FD1C5),
        onSecondary = Color(0xFF062522),
        background = Color(0xFF0D0F14),
        onBackground = Color(0xFFF2F4F8),
        surface = Color(0xFF151821),
        onSurface = Color(0xFFF2F4F8),
        surfaceVariant = Color(0xFF1E222E),
        onSurfaceVariant = Color(0xFF9CA3B5),
        outline = Color(0xFF2B3142)
    )

    AppThemeId.ESPRESSO_CREMA -> darkColorScheme(
        primary = Color(0xFFD7A87E),
        onPrimary = Color(0xFF28190E),
        primaryContainer = Color(0xFF3E2B20),
        onPrimaryContainer = Color(0xFFF6DFC9),
        secondary = Color(0xFFA3B18A),
        onSecondary = Color(0xFF1A2212),
        background = Color(0xFF171210),
        onBackground = Color(0xFFF3EBE4),
        surface = Color(0xFF221B18),
        onSurface = Color(0xFFF3EBE4),
        surfaceVariant = Color(0xFF2E2521),
        onSurfaceVariant = Color(0xFFB5A499),
        outline = Color(0xFF42362F)
    )

    AppThemeId.LATTE_ARENA -> lightColorScheme(
        primary = Color(0xFF8C5A3C),
        onPrimary = Color(0xFFFFFBF6),
        primaryContainer = Color(0xFFEAD7C5),
        onPrimaryContainer = Color(0xFF3A2112),
        secondary = Color(0xFF6B7F5E),
        onSecondary = Color(0xFFFFFFFF),
        background = Color(0xFFF6EFE6),
        onBackground = Color(0xFF2B211A),
        surface = Color(0xFFFFFBF6),
        onSurface = Color(0xFF2B211A),
        surfaceVariant = Color(0xFFEDE2D4),
        onSurfaceVariant = Color(0xFF736255),
        outline = Color(0xFFDCD0C1)
    )

    AppThemeId.PASTEL_LAVANDA -> lightColorScheme(
        primary = Color(0xFF8673C2),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFE6DFF7),
        onPrimaryContainer = Color(0xFF2D234A),
        secondary = Color(0xFF6FB8A6),
        onSecondary = Color(0xFFFFFFFF),
        background = Color(0xFFF4F1FA),
        onBackground = Color(0xFF242033),
        surface = Color(0xFFFFFFFF),
        onSurface = Color(0xFF242033),
        surfaceVariant = Color(0xFFEAE4F5),
        onSurfaceVariant = Color(0xFF69627D),
        outline = Color(0xFFDDD6EC)
    )

    AppThemeId.PASTEL_MATCHA -> lightColorScheme(
        primary = Color(0xFF5D9B79),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFD8EFE1),
        onPrimaryContainer = Color(0xFF183827),
        secondary = Color(0xFFD99379),
        onSecondary = Color(0xFFFFFFFF),
        background = Color(0xFFF1F7F3),
        onBackground = Color(0xFF1B2921),
        surface = Color(0xFFFFFFFF),
        onSurface = Color(0xFF1B2921),
        surfaceVariant = Color(0xFFE2EDE6),
        onSurfaceVariant = Color(0xFF5A6E62),
        outline = Color(0xFFD1E0D7)
    )

    AppThemeId.PASTEL_MELOCOTON -> lightColorScheme(
        primary = Color(0xFFD47B6A),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFF9E0DA),
        onPrimaryContainer = Color(0xFF472019),
        secondary = Color(0xFF7FA3A6),
        onSecondary = Color(0xFFFFFFFF),
        background = Color(0xFFFDF3F0),
        onBackground = Color(0xFF2E201D),
        surface = Color(0xFFFFFFFF),
        onSurface = Color(0xFF2E201D),
        surfaceVariant = Color(0xFFF5E5E0),
        onSurfaceVariant = Color(0xFF7D6560),
        outline = Color(0xFFEAD5CF)
    )

    AppThemeId.BOSQUE_NOCTURNO -> darkColorScheme(
        primary = Color(0xFF74C69D),
        onPrimary = Color(0xFF0A2417),
        primaryContainer = Color(0xFF1F3B2D),
        onPrimaryContainer = Color(0xFFD8F3DC),
        secondary = Color(0xFFB7E4C7),
        onSecondary = Color(0xFF0E261A),
        background = Color(0xFF0F1613),
        onBackground = Color(0xFFEBF3EE),
        surface = Color(0xFF17211C),
        onSurface = Color(0xFFEBF3EE),
        surfaceVariant = Color(0xFF212F28),
        onSurfaceVariant = Color(0xFF93A89C),
        outline = Color(0xFF2D4036)
    )

    AppThemeId.NORD_OCEAN -> darkColorScheme(
        primary = Color(0xFF72B4E8),
        onPrimary = Color(0xFF0B1F30),
        primaryContainer = Color(0xFF20364D),
        onPrimaryContainer = Color(0xFFD7ECFF),
        secondary = Color(0xFF88C0D0),
        onSecondary = Color(0xFF0E2329),
        background = Color(0xFF121822),
        onBackground = Color(0xFFEDF2F7),
        surface = Color(0xFF1A2230),
        onSurface = Color(0xFFEDF2F7),
        surfaceVariant = Color(0xFF242E40),
        onSurfaceVariant = Color(0xFF96A5BA),
        outline = Color(0xFF313E54)
    )
}
