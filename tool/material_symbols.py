#!/usr/bin/env python3
"""Write app/src/main/java/com/kukilabu/ui/theme/Symbols.kt.

Every icon pack and the app's own controls draw Material Symbols
Rounded (weight 400, grade 0, optical size 24). This tool downloads each
icon's 24 px SVG from Google Fonts (outlined, or fill1 for a Filled name)
and writes its path into Symbols.kt, so the app needs no icon font and
no network. The icons are Google's, under the Apache License 2.0.

To add an icon: add a line to ICONS, run the tool, commit both files.

Usage:  python3 tool/material_symbols.py
"""
import pathlib
import re
import urllib.request

# (symbol name, filled, mirrored in right-to-left layouts)
ICONS = [
    ("add", 0, 0), ("add_circle", 0, 0), ("album", 0, 0), ("album", 1, 0), ("arrow_back", 0, 1),
    ("arrow_circle_down", 1, 0),
    ("arrow_drop_down", 0, 0), ("arrow_forward", 0, 1), ("auto_stories", 0, 1),
    ("auto_stories", 1, 1), ("backspace", 0, 1), ("book_2", 0, 0), ("book_2", 1, 0),
    ("bookmark", 0, 0), ("bookmark", 1, 0), ("bookmark_added", 0, 0), ("bookmark_added", 1, 0),
    ("bookmark_heart", 0, 0), ("bookmark_heart", 1, 0), ("bookmarks", 0, 0), ("bookmarks", 1, 0),
    ("check", 0, 0), ("check_circle", 1, 0), ("chevron_right", 0, 0), ("church", 0, 0), ("church", 1, 0), ("close", 0, 0),
    ("cloud_done", 1, 0), ("cloud_off", 0, 0), ("collections_bookmark", 0, 0), ("collections_bookmark", 1, 0),
    ("content_copy", 0, 0), ("dashboard", 0, 0), ("dashboard", 1, 0), ("delete", 0, 0),
    ("description", 0, 0), ("download", 0, 0), ("download", 1, 0), ("drag_handle", 0, 0), ("edit", 0, 0),
    ("expand_more", 0, 0), ("explore", 0, 0), ("explore", 1, 0), ("favorite", 0, 0),
    ("favorite", 1, 0), ("find_in_page", 0, 0), ("find_in_page", 1, 0),
    ("format_line_spacing", 0, 0), ("format_size", 0, 0), ("forward_10", 0, 0), ("fullscreen", 0, 0),
    ("fullscreen_exit", 0, 0), ("grid_view", 0, 0), ("grid_view", 1, 0), ("history", 0, 0), ("hourglass_top", 0, 0),
    ("image", 0, 0), ("import_contacts", 0, 0), ("info", 0, 0), ("keyboard_arrow_down", 0, 0), ("keyboard_arrow_right", 0, 1),
    ("keyboard_arrow_up", 0, 0), ("kid_star", 0, 0), ("kid_star", 1, 0), ("library_books", 0, 0),
    ("library_books", 1, 0), ("library_music", 0, 0), ("library_music", 1, 0),
    ("manage_search", 0, 0), ("manage_search", 1, 0), ("menu_book", 0, 1), ("menu_book", 1, 1),
    ("more_vert", 0, 0), ("music_note", 0, 0), ("open_in_new", 0, 1), ("palette", 0, 0),
    ("palette", 1, 0), ("pause", 1, 0), ("piano", 0, 0), ("play_arrow", 1, 0),
    ("playlist_add", 0, 1), ("priority_high", 0, 0), ("queue_music", 0, 1), ("refresh", 0, 0), ("remove", 0, 0),
    ("repeat", 0, 0), ("replay_10", 0, 0), ("restart_alt", 0, 0), ("save", 0, 0), ("saved_search", 0, 0), ("saved_search", 1, 0),
    ("schedule", 0, 0), ("search", 0, 0), ("search", 1, 0), ("search_off", 0, 0), ("settings", 0, 0), ("settings", 1, 0),
    ("settings_backup_restore", 0, 0),
    ("settings_heart", 0, 0), ("settings_heart", 1, 0), ("share", 0, 0), ("skip_next", 1, 0),
    ("skip_previous", 1, 0), ("star", 0, 0), ("star", 1, 0), ("stay_current_portrait", 0, 0),
    ("stop", 1, 0), ("swap_vert", 0, 0), ("sync", 0, 0), ("system_update", 0, 0), ("tag", 0, 0), ("timer", 0, 0), ("today", 0, 0),
    ("touch_app", 0, 0), ("travel_explore", 0, 0), ("travel_explore", 1, 0), ("tune", 0, 0), ("tune", 1, 0), ("upload", 1, 0),
    ("verified_user", 0, 0), ("vibration", 0, 0), ("visibility", 0, 0), ("volunteer_activism", 0, 0),
    ("volunteer_activism", 1, 0), ("warning", 0, 0),
]

URL = "https://fonts.gstatic.com/s/i/short-term/release/materialsymbolsrounded/{}/{}/24px.svg"
OUT = pathlib.Path(__file__).resolve().parent.parent / "app/src/main/java/com/kukilabu/ui/theme/Symbols.kt"

HEADER = '''package com.kukilabu.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/**
 * Material Symbols Rounded (weight 400, grade 0, optical size 24): the
 * icons of every icon pack and of the app's own controls.
 * Outlined, unless the name ends in Filled (a selected tab, a saved
 * favourite, the play controls). Paths are Google's, Apache License 2.0, on the
 * font's 960-unit grid. Written by tool/material_symbols.py; add an icon
 * there, not here.
 */
object Symbols {
'''

FOOTER = '''}

/** One icon at 24 dp; the group moves the font's grid (y from -960 to 0) into view. */
private fun symbol(name: String, path: String, autoMirror: Boolean = false): ImageVector =
    ImageVector.Builder(
        name = "Symbols.$name",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 960f,
        viewportHeight = 960f,
        autoMirror = autoMirror,
    )
        .addGroup(translationY = 960f)
        .addPath(addPathNodes(path), fill = SolidColor(Color.Black))
        .clearGroup()
        .build()
'''


def kotlin_name(name, filled):
    return "".join(part.capitalize() for part in name.split("_")) + ("Filled" if filled else "")


def main():
    lines = [HEADER]
    for name, filled, mirror in ICONS:
        with urllib.request.urlopen(URL.format(name, "fill1" if filled else "default")) as svg:
            text = svg.read().decode()
        assert 'viewBox="0 -960 960 960"' in text and text.count("<path") == 1, name
        path = re.search(r' d="([^"]+)"', text).group(1)
        key = kotlin_name(name, filled)
        args = f'"{key}", "{path}"' + (", autoMirror = true" if mirror else "")
        lines.append(f"    val {key}: ImageVector by lazy {{ symbol({args}) }}\n")
    lines.append(FOOTER)
    OUT.write_text("".join(lines))
    print(f"wrote {len(ICONS)} icons to {OUT.name}")


if __name__ == "__main__":
    main()
