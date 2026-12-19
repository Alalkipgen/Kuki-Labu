package com.kukilabu.ui.settings

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.annotation.RawRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kukilabu.app.R
import com.kukilabu.data.prefs.FontPreset
import com.kukilabu.domain.GitHubReleaseParser
import com.kukilabu.domain.model.BookInfo
import com.kukilabu.ui.theme.AppType
import com.kukilabu.ui.theme.LocalAppIcons
import com.kukilabu.ui.theme.LocalAppStyle
import com.kukilabu.ui.theme.Symbols
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Opens a web page in the browser; a phone without one just does nothing. */
internal fun openWebPage(context: Context, url: String) {
    runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}

/**
 * About: the app icon, name, version and data chips, Credits (a note
 * on where the hymn texts come from, then each book, which opens to its
 * edition note and a See book button that
 * shows the book in the Library), Source code on GitHub, Open-source
 * licences, a footnote and Close.
 */
@Composable
internal fun AboutSheet(
    books: List<BookInfo>,
    versionLabel: String,
    dataVersion: Int,
    importError: String?,
    onOpenBook: (bookId: String) -> Unit,
    onOpenLicences: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val primary = MaterialTheme.colorScheme.primary
    // The first book starts open, as a hint that the rows open.
    val open = remember { mutableStateListOf<String>() }
    var seeded by remember { mutableStateOf(false) }
    if (!seeded && books.isNotEmpty()) {
        open.add(books.first().id)
        seeded = true
    }
    SettingsSheet(header = SheetHeader(stringResource(R.string.settings_about)), onDismiss = onDismiss) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 18.dp, end = 18.dp, bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .padding(top = 6.dp)
                    .size(60.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Brush.verticalGradient(listOf(primary.copy(alpha = 0.82f), primary))),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Symbols.LibraryMusicFilled,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(32.dp),
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.app_name),
                style = AppType.section,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AboutChip(versionLabel, strong = true)
                AboutChip(stringResource(R.string.about_data_version, dataVersion), strong = true)
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AboutChip(stringResource(R.string.about_free), icon = Symbols.FavoriteFilled)
                AboutChip(stringResource(R.string.about_offline), icon = Symbols.CloudOff)
            }
            if (importError != null) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.settings_import_failed, importError),
                    style = AppType.supporting,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            if (books.isNotEmpty()) {
                SheetCaps(
                    stringResource(R.string.settings_credits),
                    Modifier
                        .fillMaxWidth()
                        .padding(start = 6.dp, top = 16.dp, bottom = 7.dp),
                )
                // Where the hymn texts come from and how they were made digital.
                Text(
                    text = stringResource(R.string.about_credits_intro),
                    style = AppType.supporting,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 8.dp, end = 8.dp, bottom = 10.dp),
                )
                SheetCard {
                    books.forEachIndexed { index, book ->
                        if (index > 0) SheetCardDivider()
                        val expanded = book.id in open
                        ExpandableRow(
                            title = book.title,
                            subtitle = pluralStringResource(R.plurals.setlist_hymn_count, book.hymnCount, book.hymnCount),
                            expanded = expanded,
                            onToggle = { if (expanded) open.remove(book.id) else open.add(book.id) },
                            action = {
                                SoftPill(
                                    text = stringResource(R.string.about_see_book),
                                    height = 32.dp,
                                    onClick = { onOpenBook(book.id) },
                                    contentDescription = stringResource(R.string.about_see_book_named, book.title),
                                )
                            },
                        ) {
                            Text(
                                text = book.edition?.takeIf { it.isNotBlank() } ?: rightsLabel(book.rightsStatus),
                                style = AppType.supporting,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            SheetCard(Modifier.padding(top = 10.dp)) {
                SheetLinkRow(
                    icon = GitHubIcon,
                    text = stringResource(R.string.about_source_code),
                    onClick = { openWebPage(context, GitHubReleaseParser.REPO_PAGE_URL) },
                )
                SheetCardDivider()
                SheetLinkRow(
                    icon = Symbols.VerifiedUser,
                    text = stringResource(R.string.about_privacy_policy),
                    onClick = { openWebPage(context, PRIVACY_POLICY_URL) },
                )
                SheetCardDivider()
                SheetLinkRow(
                    icon = Symbols.Description,
                    text = stringResource(R.string.licences_title),
                    onClick = onOpenLicences,
                )
            }
            Text(
                text = stringResource(R.string.about_footnote),
                style = AppType.caption,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 8.dp, end = 8.dp, top = 12.dp),
            )
        }
    }
}

@Composable
private fun rightsLabel(status: String): String = stringResource(
    R.string.credits_rights,
    when (status) {
        "public-domain" -> stringResource(R.string.rights_public_domain)
        "permission" -> stringResource(R.string.rights_permission)
        "owner-decision" -> stringResource(R.string.rights_owner_decision)
        else -> stringResource(R.string.rights_unsettled)
    },
)

/** A 31 dp chip of the About hero: bold accent text ("v0.1.0"), or an icon and plain text ("Free"). */
@Composable
private fun AboutChip(text: String, strong: Boolean = false, icon: ImageVector? = null) {
    val style = LocalAppStyle.current
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier = Modifier
            .heightIn(min = 31.dp)
            .clip(shape)
            .background(style.cardBg)
            .border(1.dp, style.cardBorder, shape)
            .padding(horizontal = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
        }
        Text(
            text = text,
            style = if (strong) AppType.label else AppType.supporting,
            color = if (strong) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
        )
    }
}

/**
 * A licence text bundled in the app (res/raw), so it reads offline. Its
 * sheet title is the short name, so it fits one line at double font size
 * (D-78); the rows that open it keep the full name.
 */
internal enum class LicenceText(@RawRes val raw: Int, @StringRes val title: Int, @StringRes val fullName: Int) {
    APACHE(R.raw.apache_2_0, R.string.licence_apache_short, R.string.licence_apache),
    OFL(R.raw.ofl_1_1, R.string.licence_ofl_short, R.string.licence_ofl),
    MIT(R.raw.mit, R.string.licence_mit_short, R.string.licence_mit),
}

/**
 * The privacy policy: `site/privacy.html`, published with GitHub Pages by the Website workflow —
 * the same page Google's sign-in consent screen links to.
 */
internal const val PRIVACY_POLICY_URL = "https://alalkipgen.github.io/Kuki-Labu/privacy.html"

/** A library the app ships, its copyright line and its licence (Apache 2.0 unless the line says otherwise). */
private data class LibraryCredit(
    val name: String,
    val copyright: String,
    val licence: LicenceText = LicenceText.APACHE,
)

private val LibraryCredits = listOf(
    LibraryCredit("Jetpack Compose · Material 3", "Copyright The Android Open Source Project."),
    LibraryCredit(
        "AndroidX · Room · DataStore · WorkManager",
        "Activity, Lifecycle, Navigation, Room, SQLite (bundled driver), DataStore, WorkManager — Copyright The " +
            "Android Open Source Project. SQLite itself is in the public domain.",
    ),
    LibraryCredit(
        "Google Play services (sign-in for Drive sync)",
        "play-services-auth — Copyright Google LLC, under the Android Software Development Kit License " +
            "(developer.android.com/studio/terms), not Apache 2.0.",
    ),
    LibraryCredit("Haze (glass blur)", "Copyright Chris Banes."),
    LibraryCredit("Material Symbols (icons)", "Material Symbols Rounded, drawn as vectors — Copyright Google LLC."),
    LibraryCredit(
        "Fluent UI System Icons (chorus icon)",
        "Music Note 2, drawn as a vector — Copyright (c) 2020 Microsoft Corporation.",
        LicenceText.MIT,
    ),
    LibraryCredit(
        "Kotlin · kotlinx.serialization",
        "Kotlin standard library, kotlinx.coroutines and kotlinx.serialization — Copyright JetBrains s.r.o. and " +
            "Kotlin contributors.",
    ),
)

/** Every font family the app carries: the fonts of the font picker (Inter is the default). */
internal val BundledFontFamilies: List<String> = FontPreset.entries.map { it.label }

/**
 * Open-source licences (D-49), opened from About: the app (Apache 2.0),
 * the 20 font families (SIL OFL 1.1) and the libraries (Apache 2.0, the
 * Fluent chorus icon MIT).
 * Read licence shows the full text from inside the app, so it works
 * offline; ← goes back to the list, or to About from the list.
 */
@Composable
internal fun LicencesSheet(
    onBackToAbout: () -> Unit,
    onDismiss: () -> Unit,
) {
    var reading by rememberSaveable { mutableStateOf<LicenceText?>(null) }
    val fontsOpen = remember { mutableStateOf(true) }
    val libsOpen = remember { mutableStateListOf<String>() }
    val current = reading
    val header = if (current == null) {
        SheetHeader(
            title = stringResource(R.string.licences_sheet_title),
            onBack = onBackToAbout,
            backDescription = stringResource(R.string.licences_back_to_about),
        )
    } else {
        SheetHeader(
            title = stringResource(current.title),
            onBack = { reading = null },
            backDescription = stringResource(R.string.licences_back_to_list),
        )
    }
    SettingsSheet(header = header, onDismiss = onDismiss) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 18.dp, end = 18.dp, bottom = 24.dp),
        ) {
            if (current != null) {
                LicenceBody(current)
            } else {
                SheetCaption(stringResource(R.string.licences_intro), Modifier.padding(horizontal = 4.dp))

                SheetCaps(stringResource(R.string.licences_app), Modifier.padding(start = 6.dp, top = 16.dp, bottom = 7.dp), accent = true)
                SheetCard {
                    LicenceLinkRow(
                        title = stringResource(R.string.licences_app_name),
                        subtitle = stringResource(R.string.licence_apache),
                        onClick = { reading = LicenceText.APACHE },
                    )
                }

                SheetCaps(stringResource(R.string.licences_fonts), Modifier.padding(start = 6.dp, top = 16.dp, bottom = 7.dp), accent = true)
                SheetCard {
                    ExpandableRow(
                        title = stringResource(R.string.licences_font_families, BundledFontFamilies.size),
                        subtitle = stringResource(R.string.licence_ofl),
                        expanded = fontsOpen.value,
                        onToggle = { fontsOpen.value = !fontsOpen.value },
                    ) {
                        val shown = 8
                        Text(
                            text = stringResource(
                                R.string.licences_font_list,
                                BundledFontFamilies.take(shown).joinToString(", "),
                                BundledFontFamilies.size - shown,
                            ),
                            style = AppType.supporting,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(10.dp))
                        SoftPill(
                            text = stringResource(R.string.licences_read),
                            height = 32.dp,
                            onClick = { reading = LicenceText.OFL },
                        )
                    }
                }

                SheetCaps(stringResource(R.string.licences_libraries), Modifier.padding(start = 6.dp, top = 16.dp, bottom = 7.dp), accent = true)
                SheetCard {
                    LibraryCredits.forEachIndexed { index, lib ->
                        if (index > 0) SheetCardDivider()
                        val expanded = lib.name in libsOpen
                        ExpandableRow(
                            title = lib.name,
                            subtitle = stringResource(lib.licence.fullName),
                            expanded = expanded,
                            onToggle = { if (expanded) libsOpen.remove(lib.name) else libsOpen.add(lib.name) },
                        ) {
                            Text(
                                text = lib.copyright + " " + stringResource(
                                    if (lib.licence == LicenceText.MIT) R.string.licences_mit_note else R.string.licences_apache_note,
                                ),
                                style = AppType.supporting,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(Modifier.height(10.dp))
                            SoftPill(
                                text = stringResource(R.string.licences_read),
                                height = 32.dp,
                                onClick = { reading = lib.licence },
                            )
                        }
                    }
                }
            }
        }
    }
}

/** The licence's full text, read from res/raw off the main thread. */
@Composable
private fun LicenceBody(licence: LicenceText) {
    val resources = LocalResources.current
    val text by produceState<String?>(initialValue = null, licence) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                resources.openRawResource(licence.raw).bufferedReader().use { it.readText() }
            }.getOrNull()
        }
    }
    SheetCard {
        val body = text
        if (body == null) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .padding(32.dp),
                contentAlignment = Alignment.Center,
            ) { CircularProgressIndicator(Modifier.size(28.dp), strokeWidth = 3.dp) }
        } else {
            Text(
                text = body.trim(),
                style = AppType.supporting,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(16.dp),
            )
        }
    }
}

/** A card row that opens something: bold title, muted subtitle, chevron ("Kuki Labu app · Apache License 2.0"). */
@Composable
private fun LicenceLinkRow(title: String, subtitle: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 58.dp)
            .padding(start = 16.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = AppType.rowTitleStrong, color = MaterialTheme.colorScheme.onSurface)
            Text(subtitle, style = AppType.supporting, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(
            imageVector = LocalAppIcons.current.chevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(22.dp),
        )
    }
}
