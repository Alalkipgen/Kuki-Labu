package com.kukilabu.domain

/**
 * The launcher icon picked in Settings › App icon (see docs/DESIGN.md):
 * the Lyre, the app's own icon, or Book & Music, its first logo. [key] is
 * what the phone keeps; a missing or unknown key is the Lyre, so a
 * version that drops an icon falls back to it.
 */
enum class AppIcon(val key: String) {
    LYRE("lyre"),
    BOOK_MUSIC("book_music"),
    ;

    companion object {
        /** The icon a new install shows. */
        val DEFAULT = LYRE

        fun fromKey(key: String?): AppIcon = entries.firstOrNull { it.key == key } ?: DEFAULT
    }
}
