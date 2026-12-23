// NEXUSWAVE-WATCH-ANDROID - the colour themes of the watch: the dark ones of NEXUSWAVE-STUDIO.
// Copyright (C) 2026 JuanenRac (Electro Hobby 3D) <electrohobby3d@gmail.com>. GPL-3.0-or-later.

package nexuswave.watch

/** Colours as 0xAARRGGBB. */
data class WatchTheme(val id: String, val bg: Long, val text: Long, val muted: Long, val accent: Long, val onAccent: Long, val warn: Long, val error: Long)

object WatchThemes {
    val all: List<WatchTheme> = listOf(
        WatchTheme("nexuswave", 0xFF020817, 0xFFF8FAFC, 0xFFB6C2D4, 0xFF38BDF8, 0xFF020817, 0xFFFFC857, 0xFFFF9C9C),
        WatchTheme("silver", 0xFF0F1115, 0xFFF4F6F8, 0xFFBAC2CD, 0xFFD5DCE6, 0xFF101318, 0xFFFFC857, 0xFFFF9C9C),
        WatchTheme("ocean", 0xFF03161C, 0xFFECFBFF, 0xFFA5CDD6, 0xFF4FE0F0, 0xFF03161C, 0xFFFFC857, 0xFFFF9C9C),
        WatchTheme("forest", 0xFF06150D, 0xFFEDFFF3, 0xFFA9D0B7, 0xFF6FE39A, 0xFF06150D, 0xFFFFC857, 0xFFFF9C9C),
        WatchTheme("amber", 0xFF181005, 0xFFFFF8E8, 0xFFDDC79A, 0xFFFFC24B, 0xFF1C1200, 0xFFFFC857, 0xFFFF9C9C),
        WatchTheme("violet", 0xFF100A1F, 0xFFF6F0FF, 0xFFC4B4E6, 0xFFC4A6FF, 0xFF170B30, 0xFFFFC857, 0xFFFF9C9C),
        WatchTheme("ruby", 0xFF1B070C, 0xFFFFF0F2, 0xFFE0B0B9, 0xFFFF97A8, 0xFF2A0610, 0xFFFFC857, 0xFFFF9C9C),
        WatchTheme("graphite", 0xFF111111, 0xFFF2F2F2, 0xFFBDBDBD, 0xFFE6E6E6, 0xFF111111, 0xFFFFC857, 0xFFFF9C9C),
        WatchTheme("contrast-dark", 0xFF000000, 0xFFFFFFFF, 0xFFE6E6E6, 0xFFFFE600, 0xFF000000, 0xFFFFD500, 0xFFFF9D9D),
    )

    /** An unknown or missing choice is the brand theme. */
    fun resolve(id: String?): WatchTheme = all.firstOrNull { it.id == id } ?: all.first()

    fun next(id: String?): WatchTheme = all[(all.indexOf(resolve(id)) + 1) % all.size]
}
