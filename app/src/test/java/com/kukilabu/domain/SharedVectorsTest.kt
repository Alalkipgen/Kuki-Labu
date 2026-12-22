package com.kukilabu.domain

import java.io.File
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import com.kukilabu.ui.theme.shapes
import com.kukilabu.domain.model.EntryKey
import com.kukilabu.domain.model.BookInfo
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.junit.Assert.assertEquals
import org.junit.Test

/** Shared vectors: synthetic cases are evaluated by Kotlin, then checked or regenerated. */
class SharedVectorsTest {

    private fun book(id: String, title: String) = BookInfo(id, title, null, "synthetic", 0)
    private fun bookJson(value: BookInfo) = buildJsonObject { put("id", value.id); put("title", value.title) }
    private fun rankCase(name: String, id: String, title: String): JsonObject = buildJsonObject {
        val value = book(id, title)
        put("name", name); put("call", "rank"); put("input", bookJson(value)); put("expect", BookOrder.rank(value))
    }
    private fun swipeFollow(name: String, offset: Float, delta: Float, prev: Boolean, next: Boolean, width: Float) = buildJsonObject {
        put("name", name); put("call", "follow")
        put("input", buildJsonObject { put("offset", offset); put("delta", delta); put("canPrev", prev); put("canNext", next); put("width", width) })
        put("expect", PageSwipe.follow(offset, delta, prev, next, width))
    }
    private fun swipeSettle(name: String, offset: Float, velocity: Float, prev: Boolean, next: Boolean, width: Float, fling: Float) = buildJsonObject {
        put("name", name); put("call", "settle")
        put("input", buildJsonObject { put("offset", offset); put("velocity", velocity); put("canPrev", prev); put("canNext", next); put("width", width); put("flingSpeed", fling) })
        put("expect", PageSwipe.settle(offset, velocity, prev, next, width, fling))
    }
    @Test fun pageSwipe() {
        val cases = listOf(
            swipeFollow("next neighbour follows", 0f, -30f, true, true, 100f),
            swipeFollow("previous neighbour follows", 0f, 30f, true, true, 100f),
            swipeFollow("missing next resists", 0f, -10f, true, false, 100f),
            swipeFollow("missing previous resists", 0f, 10f, false, true, 100f),
            swipeFollow("missing neighbour stretch limit", 0f, -100f, true, false, 100f),
            swipeFollow("return toward centre", -8f, 4f, true, false, 100f),
            swipeFollow("cross centre to available neighbour", -8f, 12f, true, false, 100f),
            swipeFollow("return to zero", -8f, 8f, true, false, 100f),
            swipeSettle("no movement", 0f, 1000f, true, true, 100f, 500f),
            swipeSettle("invalid width", -50f, -1000f, true, true, 0f, 500f),
            swipeSettle("below fraction returns", -34f, 0f, true, true, 100f, 500f),
            swipeSettle("fraction boundary next", -35f, 0f, true, true, 100f, 500f),
            swipeSettle("fraction boundary previous", 35f, 0f, true, true, 100f, 500f),
            swipeSettle("fling in direction", -10f, -500f, true, true, 100f, 500f),
            swipeSettle("opposing fling ignored", -10f, 500f, true, true, 100f, 500f),
            swipeSettle("missing next blocks turn", -50f, -700f, true, false, 100f, 500f),
            swipeSettle("missing previous blocks turn", 50f, 700f, false, true, 100f, 500f),
        )
        val vector = file("page-swipe", "PageSwipe", "pageSwipe", cases)
        check("page-swipe", JsonObject(vector + ("generator" to JsonPrimitive("SharedVectorsTest.pageSwipe"))))
    }

    private fun readingSpacingCase(name: String, value: Float) = buildJsonObject {
        put("name", name); put("call", "lineSpacing"); put("input", buildJsonObject { put("multiplier", value) })
        put("expect", ReadingFormat.lineSpacing(value))
    }
    private fun readingInputCase(name: String, value: String) = buildJsonObject {
        put("name", name); put("call", "acceptsTextSizeInput"); put("input", buildJsonObject { put("value", value) })
        put("expect", ReadingFormat.acceptsTextSizeInput(value))
    }
    private fun readingSizeCase(name: String, value: String, low: Int, high: Int) = buildJsonObject {
        put("name", name); put("call", "parseTextSize")
        put("input", buildJsonObject { put("value", value); put("low", low); put("high", high) })
        put("expect", ReadingFormat.parseTextSize(value, low..high)?.let(::JsonPrimitive) ?: kotlinx.serialization.json.JsonNull)
    }
    @Test fun readingFormat() {
        val cases = listOf(
            readingSpacingCase("one decimal", 1.3f), readingSpacingCase("round half", 1.25f),
            readingSpacingCase("round down", 1.24f), readingSpacingCase("large", 10.0f),
            readingInputCase("empty accepted", ""), readingInputCase("two digits", "42"),
            readingInputCase("too many digits", "123"), readingInputCase("non ASCII digit", "١"),
            readingInputCase("space rejected", " 2"), readingInputCase("minus rejected", "-2"),
            readingSizeCase("minimum", "14", 14, 40), readingSizeCase("maximum", "40", 14, 40),
            readingSizeCase("outside range", "41", 14, 40), readingSizeCase("trimmed and signed", " +20 ", 14, 40),
            readingSizeCase("not integer", "20.0", 14, 40), readingSizeCase("overflow", "999999999999", 14, 40),
            readingSizeCase("Arabic-Indic digits", "١٤", 14, 40), readingSizeCase("fullwidth digits", "２１", 14, 40),
            readingSizeCase("mixed digit scripts with sign", "+٢0", 14, 40),
        )
        val vector = file("reading-format", "ReadingFormat", "readingFormat", cases)
        check("reading-format", JsonObject(vector + ("generator" to JsonPrimitive("SharedVectorsTest.readingFormat"))))
    }

    @Test fun bookOrder() {
        val input = listOf(book("other-b", "Zor"), book("lachom-x", "Qux"), book("other-a", "Alpha"), book("houbung-x", "X"), book("other-c", "Ladeilhen example"))
        val sorted = buildJsonObject {
            put("name", "leading books then title"); put("call", "sorted")
            put("input", buildJsonObject { put("books", JsonArray(input.map(::bookJson))) })
            put("expect", JsonArray(BookOrder.sorted(input).map(::bookJson)))
        }
        check("book-order", file("book-order", "BookOrder", "bookOrder", listOf(
            rankCase("known id ignoring case", "HOUBUNG-x", "Qux"),
            rankCase("known title prefix", "other", "Ladeilhen example"),
            rankCase("third known", "lachom", "Qux"),
            rankCase("unknown", "unknown", "Zor"), sorted,
        )))
    }

    private val json = Json { prettyPrint = true; prettyPrintIndent = "  " }
    private val root = File(requireNotNull(System.getProperty("kukilabu.vectorsRoot")))
    private val update = System.getProperty("kukilabu.updateVectors") == "true"
    private fun strings(values: List<String>) = JsonArray(values.map(::JsonPrimitive))
    private fun obj(values: Map<String, String>) = JsonObject(values.mapValues { JsonPrimitive(it.value) })

    private fun file(name: String, source: String, twin: String, cases: List<JsonObject>) = buildJsonObject {
        put("schema", 1)
        put("name", name)
        put("source", "app/src/main/java/com/kukilabu/domain/$source.kt")
        put("twin", "src/domain/$twin.ts")
        put("generator", "SharedVectorsTest.${when (name) { "repeat-marks" -> "repeatMarks"; "number-jump" -> "numberJump"; "book-short-name" -> "bookShortName"; "book-order" -> "bookOrder"; "bar-labels" -> "barLabels"; "search-rank" -> "searchRank"; else -> name }}")
        put("cases", JsonArray(cases))
    }

    private fun check(name: String, vector: JsonObject) {
        val path = File(root, "fixtures/test-vectors/$name.json")
        val expected = json.encodeToString(JsonObject.serializer(), vector) + "\n"
        if (update) {
            path.parentFile.mkdirs()
            path.writeText(expected, Charsets.UTF_8)
        } else {
            assertEquals("Shared vectors: regenerate $name with -PupdateVectors=true", expected, path.readText(Charsets.UTF_8))
        }
    }

    private fun norm(name: String, raw: String, variants: Map<String, String> = emptyMap(), call: String = "text"): JsonObject {
        val actual = when (call) {
            "text" -> JsonPrimitive(Normalize.text(raw, variants))
            "tokens" -> strings(Normalize.tokens(raw, variants))
            else -> error("Unknown normalization call")
        }
        return buildJsonObject {
            put("name", name); put("call", call)
            put("input", buildJsonObject { put("raw", raw); put("variants", obj(variants)) })
            put("expect", actual)
        }
    }

    private fun setlistParse(name: String, raw: String): JsonObject = buildJsonObject {
        put("name", name); put("call", "parse")
        put("input", buildJsonObject { put("raw", raw) })
        put("expect", when (val result = SetlistShare.parse(raw)) {
            is SetlistShare.Decoded.Ok -> buildJsonObject {
                put("kind", "ok"); put("name", result.name)
                put("keys", JsonArray(result.keys.map { buildJsonObject { put("bookId", it.bookId); put("number", it.number) } }))
            }
            SetlistShare.Decoded.NotASetlist -> buildJsonObject { put("kind", "notASetlist") }
            SetlistShare.Decoded.TooLarge -> buildJsonObject { put("kind", "tooLarge") }
        })
    }

    @Test fun setlistShare() {
        val keys = listOf(EntryKey("synthetic", 3), EntryKey("other", 7))
        val encoded = SetlistShare.encode("Qux", keys)
        val encodeCase = buildJsonObject {
            put("name", "encode entries"); put("call", "encode")
            put("input", buildJsonObject { put("name", "Qux"); put("keys", JsonArray(keys.map { buildJsonObject { put("bookId", it.bookId); put("number", it.number) } })) })
            put("expect", encoded)
        }
        val vector = file("setlist-share", "SetlistShare", "setlistShare", listOf(
            encodeCase,
            setlistParse("round trip", encoded),
            setlistParse("trim and deduplicate", """{"name":"  Qux  ","entries":[{"book":" synthetic ","number":3},{"book":"synthetic","number":3},{"book":" ","number":4},{"book":"synthetic","number":0}]}"""),
            setlistParse("unknown fields", """{"name":"Zor","extra":1,"entries":[]}"""),
            setlistParse("blank name", """{"name":"  ","entries":[]}"""),
            setlistParse("missing entries", """{"name":"Qux"}"""),
            setlistParse("invalid JSON", "{"),
        ))
        check("setlist-share", JsonObject(vector + ("generator" to JsonPrimitive("SharedVectorsTest.setlistShare"))))
    }


    private fun noSpaceTextCase(name: String, call: String, raw: String): JsonObject = buildJsonObject {
        put("name", name); put("call", call); put("input", buildJsonObject { put("raw", raw) })
        val value = when (call) { "compact" -> NoSpaceSearch.compact(raw); "compactQuery" -> NoSpaceSearch.compactQuery(raw); else -> error("Unknown call") }
        put("expect", value?.let(::JsonPrimitive) ?: kotlinx.serialization.json.JsonNull)
    }
    private fun noSpaceSnippetCase(name: String, lines: List<String>, query: String, variants: Map<String, String> = emptyMap()): JsonObject = buildJsonObject {
        put("name", name); put("call", "snippet")
        put("input", buildJsonObject { put("lines", strings(lines)); put("query", query); put("variants", obj(variants)) })
        val result = NoSpaceSearch.snippet(lines, query, variants)
        put("expect", result?.let { found -> buildJsonObject {
            put("line", found.line)
            put("spans", JsonArray(found.spans.map { JsonArray(listOf(JsonPrimitive(it.first), JsonPrimitive(it.last))) }))
        } } ?: kotlinx.serialization.json.JsonNull)
    }
    private fun noSpaceEntryCase(name: String, lines: List<String>, variants: Map<String, String>): JsonObject = buildJsonObject {
        put("name", name); put("call", "entryOf")
        put("input", buildJsonObject { put("lines", strings(lines)); put("variants", obj(variants)) })
        val summary = com.kukilabu.domain.model.HymnSummary("synthetic", "synthetic", 3, "Qux", "Zor")
        put("expect", strings(NoSpaceSearch.entryOf(summary, lines, variants).compactLines))
    }
    private fun noSpaceMatchesCase(name: String, query: String, book: String?, excluded: Set<EntryKey>): JsonObject = buildJsonObject {
        val entries = listOf(
            NoSpaceSearch.Entry(com.kukilabu.domain.model.HymnSummary("same", "a", 1, "Qux", "Zor"), listOf("quxzor")),
            NoSpaceSearch.Entry(com.kukilabu.domain.model.HymnSummary("same", "b", 2, "Qux", "Zor"), listOf("fooquxzor")),
            NoSpaceSearch.Entry(com.kukilabu.domain.model.HymnSummary("other", "a", 3, "Qux", "Zor"), listOf("qux", "zor")),
        )
        fun keyJson(key: EntryKey) = buildJsonObject { put("bookId", key.bookId); put("number", key.number) }
        put("name", name); put("call", "matches")
        put("input", buildJsonObject {
            put("entries", JsonArray(entries.map { e -> buildJsonObject {
                put("id", e.summary.id); put("key", keyJson(e.key)); put("compactLines", strings(e.compactLines))
            } }))
            put("query", query); put("book", book?.let(::JsonPrimitive) ?: kotlinx.serialization.json.JsonNull)
            put("exclude", JsonArray(excluded.map(::keyJson)))
        })
        put("expect", JsonArray(NoSpaceSearch.matches(entries, query, book, excluded).map { keyJson(it.key) }))
    }
    @Test fun noSpaceSearch() {
        val vector = file("no-space-search", "NoSpaceSearch", "noSpaceSearch", listOf(
            noSpaceTextCase("compact removes spaces only", "compact", "qux zor-vim"),
            noSpaceTextCase("empty query", "compactQuery", " "),
            noSpaceTextCase("short query", "compactQuery", "q u x"),
            noSpaceTextCase("bare digits", "compactQuery", "123 4"),
            noSpaceTextCase("words joined", "compactQuery", "qux zor"),
            noSpaceTextCase("mixed digits and letters", "compactQuery", "q123"),
            noSpaceEntryCase("normalize and omit empty lines", listOf("Qux Zor", "!!!", "Vim"), emptyMap()),
            noSpaceEntryCase("normalize spelling variant", listOf("qax zor"), mapOf("a" to "u")),
            noSpaceMatchesCase("matching entries preserve book identity", "quxzor", null, emptySet()),
            noSpaceMatchesCase("book filter", "quxzor", "a", emptySet()),
            noSpaceMatchesCase("exclude one book-number key", "quxzor", null, setOf(EntryKey("a", 1))),
            noSpaceSnippetCase("punctuation inside match", listOf("Qux-zor vim"), "quxzor"),
            noSpaceSnippetCase("first matching line wins", listOf("foo", "qux zor", "quxzor"), "qux zor"),
            noSpaceSnippetCase("no match across lines", listOf("qux", "zor"), "quxzor"),
            noSpaceSnippetCase("case and apostrophe", listOf("Qux’zor"), "qux'zor"),
            noSpaceSnippetCase("spelling variant no highlight", listOf("qaxzor"), "quxzor", mapOf("a" to "u")),
            noSpaceSnippetCase("short query cannot match", listOf("qux zor"), "qux"),
        ))
        check("no-space-search", JsonObject(vector + ("generator" to JsonPrimitive("SharedVectorsTest.noSpaceSearch"))))
    }

    private fun snippetResult(result: Snippet.Result?): kotlinx.serialization.json.JsonElement = result?.let { value ->
        buildJsonObject {
            put("line", value.line)
            put("spans", JsonArray(value.spans.map { buildJsonObject { put("start", it.first); put("endExclusive", it.last + 1) } }))
        }
    } ?: kotlinx.serialization.json.JsonNull
    private fun snippetFind(name: String, lines: List<String>, query: String, variants: Map<String, String> = emptyMap()) = buildJsonObject {
        put("name", name); put("call", "find")
        put("input", buildJsonObject { put("lines", strings(lines)); put("query", query); put("variants", obj(variants)) })
        put("expect", snippetResult(Snippet.find(lines, query, variants)))
    }
    private fun snippetWindow(name: String, line: String, spans: List<IntRange>, lead: Int) = buildJsonObject {
        put("name", name); put("call", "window")
        put("input", buildJsonObject { put("line", line); put("lead", lead); put("spans", JsonArray(spans.map { buildJsonObject { put("start", it.first); put("endExclusive", it.last + 1) } })) })
        put("expect", snippetResult(Snippet.window(line, spans, lead)))
    }
    @Test fun snippet() {
        val cases = listOf(
            snippetFind("short query rejected", listOf("qux zor"), "qu"),
            snippetFind("no matching lines", listOf("qux zor"), "vim"),
            snippetFind("whole phrase takes priority", listOf("zor here", "qux zor next"), "qux zor"),
            snippetFind("first matching line", listOf("qux one", "qux two"), "qux"),
            snippetFind("fallback to token", listOf("qux one", "zor two"), "qux zor"),
            snippetFind("all matching occurrences", listOf("qux QUX qux"), "qux"),
            snippetFind("apostrophe styles", listOf("QUX’ZOR"), "qux'zor"),
            snippetFind("variant fallback", listOf("qax zor"), "qux", mapOf("a" to "u")),
            snippetFind("multiple token spans", listOf("qux x zor"), "qux zor"),
            snippetWindow("empty spans unchanged", "qux zor", emptyList(), 18),
            snippetWindow("early span unchanged", "qux zor", listOf(0..2), 18),
            snippetWindow("late span window at word", "one two three four five six seven qux", listOf(33..35), 8),
            snippetWindow("late span window without spaces", "abcdefghijklmnopqrstuvwxyzqux", listOf(26..28), 5),
        )
        check("snippet", file("snippet", "Snippet", "snippet", cases))
    }

    @Test fun normalize() = check("normalize", file("normalize", "Normalize", "normalize", listOf(
        norm("case and punctuation", "  QUX! ZOR, 42  "),
        norm("apostrophe folding", "Qux’zor ‘vimʼ"),
        norm("variants longest first", "ch ch c", linkedMapOf("c" to "x", "ch" to "q")),
        norm("spacing", "qux\t\nzor   vim"),
        norm("unicode and symbols", "ÉLAN ١ ² _ 😀"),
        norm("empty", "!!!"),
        norm("tokens", "Qux---ZOR  42", call = "tokens"),
    )))

    private fun chordLine(line: ChordPro.Line?): kotlinx.serialization.json.JsonElement = line?.let { value ->
        buildJsonObject {
            put("text", value.text)
            put("marks", JsonArray(value.marks.map { buildJsonObject { put("index", it.index); put("chord", it.chord) } }))
        }
    } ?: kotlinx.serialization.json.JsonNull

    private fun chordCase(name: String, call: String, raw: String): JsonObject = buildJsonObject {
        put("name", name); put("call", call); put("input", buildJsonObject { put("raw", raw) })
        put("expect", when (call) {
            "isChord" -> JsonPrimitive(ChordPro.isChord(raw))
            "isKey" -> JsonPrimitive(ChordPro.isKey(raw))
            "parse" -> chordLine(ChordPro.parse(raw))
            "words" -> ChordPro.parse(raw)?.let { parsed -> JsonArray(ChordPro.words(parsed).map { word -> JsonArray(word.map { piece -> buildJsonObject { put("chord", piece.chord?.let(::JsonPrimitive) ?: kotlinx.serialization.json.JsonNull); put("text", piece.text) } }) }) } ?: kotlinx.serialization.json.JsonNull
            else -> error("Unknown ChordPro call")
        })
    }
    private fun recentCase(name: String, call: String, current: List<String>, value: String = "", previous: List<String> = emptyList()) = buildJsonObject {
        put("name", name); put("call", call)
        put("input", buildJsonObject { put("current", strings(current)); put("value", value); put("previous", strings(previous)) })
        val result = when (call) {
            "record" -> RecentSearches.record(current, value)
            "remove" -> RecentSearches.remove(current, value)
            "restore" -> RecentSearches.restore(current, previous)
            else -> error("Unknown recent searches call")
        }
        put("expect", strings(result))
    }
    @Test fun recentSearches() {
        val longList = (1..12).map { "query$it" }
        val cases = listOf(
            recentCase("add first", "record", emptyList(), "qux"),
            recentCase("trim and collapse spaces", "record", listOf("zor"), "  qux\t zor  "),
            recentCase("blank leaves list unchanged", "record", listOf("qux", "zor"), "  "),
            recentCase("existing moves to front ignoring case", "record", listOf("qux", "ZOR"), "zor"),
            recentCase("new record is capped", "record", longList, "new"),
            recentCase("remove ignoring case", "remove", listOf("qux", "ZOR", "zor"), "zor"),
            recentCase("remove missing", "remove", listOf("qux"), "vim"),
            recentCase("restore current before previous", "restore", listOf("qux"), previous = listOf("zor", "vim")),
            recentCase("restore ignores existing case", "restore", listOf("QUX"), previous = listOf("qux", "zor")),
            recentCase("restore retains duplicates within previous", "restore", emptyList(), previous = listOf("qux", "QUX")),
            recentCase("restore capped", "restore", listOf("new"), previous = longList),
            recentCase("Turkish case comparison", "record", listOf("I"), "ı"),
            recentCase("nonbreaking spaces", "record", emptyList(), "qux zor"),
        )
        val vector = file("recent-searches", "RecentSearches", "recentSearches", cases)
        check("recent-searches", JsonObject(vector + ("generator" to JsonPrimitive("SharedVectorsTest.recentSearches"))))
    }

    @Test fun chordPro() {
        val vector = file("chordpro", "ChordPro", "chordPro", listOf(
        chordCase("valid slash chord", "isChord", "D/F#"),
        chordCase("invalid chord", "isChord", "H7"),
        chordCase("valid minor key", "isKey", "F#m"),
        chordCase("invalid key extension", "isKey", "C7"),
        chordCase("two marks", "parse", "[C]qux [G7]zor"),
        chordCase("multiple marks at position", "parse", "[C][G]qux"),
        chordCase("unclosed mark", "parse", "qux [C"),
        chordCase("closing bracket", "parse", "qux]"),
        chordCase("invalid marker", "parse", "qux [no]zor"),
        chordCase("unicode index uses UTF16", "parse", "😀[C]qux"),
        chordCase("word pieces", "words", "q[C]ux  [G]zor"),
        chordCase("chord at end", "words", "qux[C]"),
        chordCase("joined chords", "words", "[C][G]qux"),
    ))
        check("chordpro", JsonObject(vector + ("generator" to JsonPrimitive("SharedVectorsTest.chordPro"))))
    }

    private fun parse(line: String): JsonObject {
        val parsed = RepeatMarks.parse(line)
        return buildJsonObject {
            put("pieces", JsonArray(parsed.pieces.map { piece ->
                when (piece) {
                    is RepeatMarks.Piece.Words -> buildJsonObject { put("type", "words"); put("text", piece.text) }
                    is RepeatMarks.Piece.Repeat -> buildJsonObject { put("type", "repeat"); put("times", piece.times) }
                }
            }))
            put("opensGroup", parsed.opensGroup)
            put("groupTimes", parsed.groupTimes?.let(::JsonPrimitive) ?: kotlinx.serialization.json.JsonNull)
            put("hasMarks", parsed.hasMarks)
        }
    }

    private fun lineCase(name: String, line: String, call: String): JsonObject = buildJsonObject {
        put("name", name); put("call", call)
        put("input", buildJsonObject { put("line", line) })
        put("expect", when (call) {
            "parse" -> parse(line)
            "strip" -> JsonPrimitive(RepeatMarks.strip(line))
            else -> error("Unknown repeat-mark call")
        })
    }

    private fun stanzaCase(name: String, lines: List<String>, call: String): JsonObject = buildJsonObject {
        put("name", name); put("call", call)
        put("input", buildJsonObject { put("lines", strings(lines)) })
        put("expect", when (call) {
            "groups" -> JsonArray(RepeatMarks.groups(lines).map { (range, times) ->
                buildJsonObject { put("first", range.first); put("last", range.last); put("times", times) }
            })
            "groupParts" -> strings(RepeatMarks.groupParts(lines).map { it.name })
            else -> error("Unknown repeat-group call")
        })
    }

    @Test fun repeatMarks() = check("repeat-marks", file("repeat-marks", "RepeatMarks", "repeatMarks", listOf(
        lineCase("plain", "qux zor", "parse"),
        lineCase("two marks and punctuation", "qux (3), zor (2).", "parse"),
        lineCase("group opens", "{qux zor", "parse"),
        lineCase("group closes with inner mark", "qux (2).} (3)", "parse"),
        lineCase("invalid mark stays text", "qux(2) zor (10)", "parse"),
        lineCase("empty line", "", "parse"),
        lineCase("strip marks", "{qux (2), zor} (3)", "strip"),
        stanzaCase("group range", listOf("qux", "{zor", "vim} (3)"), "groups"),
        stanzaCase("group parts and lone close", listOf("qux", "{zor", "vim} (3)", "zut} (2)"), "groupParts"),
    )))
    private fun jumpCase(name: String, raw: String): JsonObject = buildJsonObject {
        val target = NumberJump.parse(raw)
        put("name", name); put("call", "parse")
        put("input", buildJsonObject { put("raw", raw) })
        put("expect", target?.let {
            buildJsonObject {
                put("bookCode", it.bookCode?.let(::JsonPrimitive) ?: kotlinx.serialization.json.JsonNull)
                put("number", it.number)
            }
        } ?: kotlinx.serialization.json.JsonNull)
    }

    private fun historyDayCase(name: String, viewedAt: Long, today: Long, yesterday: Long) = buildJsonObject {
        put("name", name); put("call", "dayOf")
        put("input", buildJsonObject { put("viewedAt", viewedAt); put("today", today); put("yesterday", yesterday) })
        put("expect", HistoryDays.dayOf(viewedAt, today, yesterday).name)
    }
    private fun historyGroupCase(name: String, items: List<com.kukilabu.domain.model.HistoryItem>, today: Long, yesterday: Long) = buildJsonObject {
        fun item(value: com.kukilabu.domain.model.HistoryItem) = buildJsonObject {
            put("bookId", value.key.bookId); put("number", value.key.number); put("viewedAt", value.viewedAt)
        }
        put("name", name); put("call", "group")
        put("input", buildJsonObject { put("items", JsonArray(items.map(::item))); put("today", today); put("yesterday", yesterday) })
        put("expect", JsonArray(HistoryDays.group(items, today, yesterday).map { (day, entries) ->
            buildJsonObject { put("day", day.name); put("items", JsonArray(entries.map(::item))) }
        }))
    }
    @Test fun historyDays() {
        fun entry(book: String, number: Int, time: Long) = com.kukilabu.domain.model.HistoryItem(EntryKey(book, number), time)
        val cases = listOf(
            historyDayCase("today boundary", 2000, 2000, 1000),
            historyDayCase("future is today", 3000, 2000, 1000),
            historyDayCase("just before today", 1999, 2000, 1000),
            historyDayCase("yesterday boundary", 1000, 2000, 1000),
            historyDayCase("just before yesterday", 999, 2000, 1000),
            historyDayCase("negative epochs", -20, -10, -30),
            historyGroupCase("empty groups omitted", emptyList(), 2000, 1000),
            historyGroupCase("groups are ordered but items stay in input order", listOf(entry("a", 1, 999), entry("b", 1, 2001), entry("a", 2, 1000), entry("b", 2, 2100)), 2000, 1000),
            historyGroupCase("same number in distinct books", listOf(entry("a", 1, 2001), entry("b", 1, 2002)), 2000, 1000),
        )
        val vector = file("history-days", "HistoryDays", "historyDays", cases)
        check("history-days", JsonObject(vector + ("generator" to JsonPrimitive("SharedVectorsTest.historyDays"))))
    }

    private fun dailyStep(name: String, size: Long) = buildJsonObject {
        put("name", name); put("call", "stepFor")
        put("input", buildJsonObject { put("size", size) }); put("expect", DailyHymn.stepFor(size))
    }
    private fun dailyPick(name: String, day: Long, entries: List<EntryKey>) = buildJsonObject {
        fun entryJson(key: EntryKey) = buildJsonObject { put("bookId", key.bookId); put("number", key.number) }
        put("name", name); put("call", "pick")
        put("input", buildJsonObject { put("epochDay", day.toString()); put("entries", JsonArray(entries.map(::entryJson))) })
        put("expect", DailyHymn.pick(day, entries)?.let(::entryJson) ?: kotlinx.serialization.json.JsonNull)
    }
    @Test fun dailyHymn() {
        val entries = listOf(EntryKey("zeta", 3), EntryKey("alpha", 5), EntryKey("alpha", 1), EntryKey("beta", 2))
        val cases = listOf(
            dailyStep("single item", 1), dailyStep("even count", 4), dailyStep("coprime count", 755),
            dailyStep("multiple factors", 756), dailyStep("prime factor", 11), dailyStep("large count", 100000),
            dailyPick("empty list", 0, emptyList()), dailyPick("single entry", -1, entries.take(1)),
            dailyPick("zero day sorts entries", 0, entries), dailyPick("first day", 1, entries),
            dailyPick("negative day", -1, entries), dailyPick("negative cycle", -9, entries),
            dailyPick("positive cycle", 9, entries), dailyPick("long minimum", Long.MIN_VALUE, entries),
            dailyPick("long maximum", Long.MAX_VALUE, entries)
        )
        val vector = file("daily-hymn", "DailyHymn", "dailyHymn", cases)
        check("daily-hymn", JsonObject(vector + ("generator" to JsonPrimitive("SharedVectorsTest.dailyHymn"))))
    }

    private fun orderKey(key: EntryKey) = buildJsonObject { put("bookId", key.bookId); put("number", key.number) }
    private fun orderKeys(keys: List<EntryKey>) = JsonArray(keys.map(::orderKey))
    private fun orderInts(values: List<Int>) = JsonArray(values.map(::JsonPrimitive))
    @Test fun setlistOrder() {
        val a = EntryKey("alpha", 1); val b = EntryKey("beta", 1); val c = EntryKey("alpha", 2)
        fun position(name: String, values: List<Int>) = buildJsonObject {
            put("name", name); put("call", "nextPosition"); put("input", buildJsonObject { put("positions", orderInts(values)) })
            put("expect", SetlistOrder.nextPosition(values))
        }
        fun sequence(name: String, count: Int) = buildJsonObject {
            put("name", name); put("call", "resequenced"); put("input", buildJsonObject { put("count", count) })
            put("expect", orderInts(SetlistOrder.resequenced(count)))
        }
        fun move(name: String, from: Int, to: Int) = buildJsonObject {
            val entries = listOf(a, b, c); put("name", name); put("call", "moved")
            put("input", buildJsonObject { put("entries", orderKeys(entries)); put("from", from); put("to", to) })
            put("expect", orderKeys(SetlistOrder.moved(entries, from, to)))
        }
        fun reorder(name: String, current: List<EntryKey>, wanted: List<EntryKey>) = buildJsonObject {
            put("name", name); put("call", "reordered")
            put("input", buildJsonObject { put("current", orderKeys(current)); put("wanted", orderKeys(wanted)) })
            put("expect", orderKeys(SetlistOrder.reordered(current, wanted)))
        }
        fun restore(name: String, current: List<EntryKey>, item: EntryKey, index: Int) = buildJsonObject {
            put("name", name); put("call", "restored")
            put("input", buildJsonObject { put("current", orderKeys(current)); put("item", orderKey(item)); put("index", index) })
            put("expect", orderKeys(SetlistOrder.restored(current, item, index)))
        }
        val cases = listOf(
            position("empty", emptyList()), position("gaps", listOf(0, 4, 2)), position("negative positions", listOf(-4, -2)),
            position("integer overflow", listOf(Int.MAX_VALUE)), sequence("negative count", -1), sequence("empty count", 0),
            sequence("three entries", 3), move("first to last", 0, 2), move("last to first", 2, 0),
            move("unchanged", 1, 1), move("invalid source", -1, 1), move("invalid destination", 0, 3),
            reorder("reorder and keep omitted", listOf(a,b,c), listOf(c,a)),
            reorder("ignore unknown and duplicate", listOf(a,b), listOf(c,b,b)),
            reorder("preserve duplicate current tail", listOf(a,a,b), emptyList()),
            restore("insert in middle", listOf(a,c), b, 1), restore("clamp negative", listOf(a), b, -5),
            restore("clamp past end", listOf(a), b, 5), restore("already present", listOf(a,b), b, 0)
        )
        val vector = file("setlist-order", "SetlistOrder", "setlistOrder", cases)
        check("setlist-order", JsonObject(vector + ("generator" to JsonPrimitive("SharedVectorsTest.setlistOrder"))))
    }

    private fun runKey(key: EntryKey?) = key?.let(::orderKey) ?: kotlinx.serialization.json.JsonNull
    private fun runCase(name: String, entries: List<EntryKey>, current: EntryKey) = buildJsonObject {
        val state = SetlistRun.state(entries, current)
        put("name", name); put("call", "state")
        put("input", buildJsonObject { put("entries", orderKeys(entries)); put("current", orderKey(current)) })
        put("expect", buildJsonObject {
            put("position", state.position); put("total", state.total)
            put("previous", runKey(state.previous)); put("current", runKey(state.current)); put("next", runKey(state.next))
            put("hasPrevious", state.hasPrevious); put("hasNext", state.hasNext)
        })
    }
    @Test fun setlistRun() {
        val a = EntryKey("alpha", 1); val b = EntryKey("beta", 1); val c = EntryKey("alpha", 2)
        val cases = listOf(
            runCase("empty list", emptyList(), a), runCase("missing current", listOf(a, b), c),
            runCase("single entry", listOf(a), a), runCase("first entry", listOf(a, b, c), a),
            runCase("middle entry", listOf(a, b, c), b), runCase("last entry", listOf(a, b, c), c),
            runCase("duplicate uses first occurrence", listOf(a, b, a), a),
            runCase("duplicate as next", listOf(a, a), a),
            runCase("same number different book", listOf(a, b), b),
            runCase("same book different number", listOf(a, c), c)
        )
        val vector = file("setlist-run", "SetlistRun", "setlistRun", cases)
        check("setlist-run", JsonObject(vector + ("generator" to JsonPrimitive("SharedVectorsTest.setlistRun"))))
    }

    private fun shareEntry(verses: List<List<String>>, chorus: List<String>?, repeat: Boolean) =
        com.kukilabu.domain.model.HymnEntry("synthetic", 7, com.kukilabu.domain.model.HymnText(
            id = "synthetic", workTitle = "Sample title", tune = null, meter = null, scripture = null,
            topics = emptyList(), writer = null, composer = null, title = "Sample title", firstLine = "",
            verses = verses, chorus = chorus, chorusAfterEachVerse = repeat, solfa = null,
            source = "synthetic", proofread = 0, status = "synthetic"))
    private fun shareLines(lines: List<List<String>>) = JsonArray(lines.map(::strings))
    private fun shareNullable(value: String?) = value?.let(::JsonPrimitive) ?: kotlinx.serialization.json.JsonNull
    private fun shareCase(
        name: String, call: String, verses: List<List<String>>, chorus: List<String>? = null,
        repeat: Boolean = false, label: String? = null, book: String? = null, lines: List<String> = emptyList()
    ) = buildJsonObject {
        val entry = shareEntry(verses, chorus, repeat)
        put("name", name); put("call", call)
        put("input", buildJsonObject {
            put("number", entry.number); put("title", entry.text.title); put("verses", shareLines(verses))
            put("chorus", chorus?.let(::strings) ?: kotlinx.serialization.json.JsonNull); put("repeatChorus", repeat)
            put("label", shareNullable(label)); put("bookTitle", shareNullable(book)); put("lines", strings(lines))
        })
        put("expect", when (call) {
            "hymn" -> JsonPrimitive(ShareText.hymn(entry))
            "fullHymn" -> JsonPrimitive(ShareText.fullHymn(entry, label))
            "section" -> JsonPrimitive(ShareText.section(entry, book, label, lines))
            "sections" -> JsonArray(ShareText.sections(entry).map { section -> buildJsonObject {
                put("verse", section.verse?.let(::JsonPrimitive) ?: kotlinx.serialization.json.JsonNull)
                put("lines", strings(section.lines))
            } })
            else -> error("Unknown share call")
        })
    }
    @Test fun shareText() {
        val verses = listOf(listOf("alpha line", "beta line"), listOf("gamma line"))
        val chorus = listOf("delta line", "epsilon line")
        val cases = listOf(
            shareCase("first stanza only", "hymn", verses, chorus),
            shareCase("empty verses", "hymn", emptyList(), chorus),
            shareCase("empty first stanza", "hymn", listOf(emptyList(), listOf("gamma line"))),
            shareCase("full chorus once", "fullHymn", verses, chorus, label = "Refrain"),
            shareCase("full chorus repeated", "fullHymn", verses, chorus, repeat = true, label = "Refrain"),
            shareCase("full without chorus", "fullHymn", verses),
            shareCase("chorus only", "fullHymn", emptyList(), chorus, label = "Refrain"),
            shareCase("empty stanza and blank label", "fullHymn", listOf(emptyList(), listOf("gamma line")), chorus, label = " "),
            shareCase("section with context", "section", verses, book = "Sample book", label = "Part 2", lines = listOf("gamma line", "delta line")),
            shareCase("section no context", "section", verses, book = " ", label = "", lines = listOf("alpha line")),
            shareCase("section no lines", "section", verses, label = "Part"),
            shareCase("sections omit empty and insert chorus", "sections", listOf(listOf("alpha line"), emptyList(), listOf("gamma line")), chorus, repeat = true),
            shareCase("sections chorus only", "sections", emptyList(), chorus),
            shareCase("sections empty", "sections", emptyList(), emptyList())
        )
        val vector = file("share-text", "ShareText", "shareText", cases)
        check("share-text", JsonObject(vector + ("generator" to JsonPrimitive("SharedVectorsTest.shareText"))))
    }

    private fun solfaCase(name: String, call: String, raw: String) = buildJsonObject {
        put("name", name); put("call", call); put("input", buildJsonObject { put("raw", raw) })
        put("expect", when (call) {
            "display" -> JsonPrimitive(SolfaLine.display(raw))
            "parse" -> SolfaLine.parse(raw)?.let { parsed -> buildJsonObject {
                put("key", parsed.key)
                put("start", parsed.start?.let(::JsonPrimitive) ?: kotlinx.serialization.json.JsonNull)
            } } ?: kotlinx.serialization.json.JsonNull
            else -> error("Unknown solfa call")
        })
    }
    @Test fun solfaLine() {
        val inputs = listOf(
            "plain key" to "Doh is C", "starting note" to "Doh is C m",
            "unicode flat" to "Doh is E♭. m", "ascii flat" to "Doh is Bb d",
            "ascii sharp" to "Doh is F# m", "unicode sharp" to "Doh is A♯: s",
            "lowercase key" to "Doh is g. sₗ", "trailing punctuation" to "Doh is E♭. s.;",
            "flat followed by letter" to "Doh is Bbass", "prefix text" to "synthetic: Doh is G.d.",
            "blank" to " ", "unrelated" to "Example 123", "incorrect prefix" to "Dod is G.",
            "case sensitive prefix" to "doh is G", "spacing" to "Doh\t is  D ; s :  ",
            "key with period" to "Doh is B."
        )
        val cases = inputs.flatMap { (name, raw) -> listOf(solfaCase("$name parse", "parse", raw), solfaCase("$name display", "display", raw)) }
        val vector = file("solfa-line", "SolfaLine", "solfaLine", cases)
        check("solfa-line", JsonObject(vector + ("generator" to JsonPrimitive("SharedVectorsTest.solfaLine"))))
    }

    private fun rowSummary(id: String, book: String, number: Int) =
        com.kukilabu.domain.model.HymnSummary(id, book, number, "Sample $id", "Placeholder $id")
    private fun rowSummaryJson(value: com.kukilabu.domain.model.HymnSummary) = buildJsonObject {
        put("id", value.id); put("bookId", value.bookId); put("number", value.number)
        put("title", value.title); put("firstLine", value.firstLine)
    }
    private fun rowCase(name: String, keys: List<EntryKey>, summaries: Map<EntryKey, com.kukilabu.domain.model.HymnSummary>) = buildJsonObject {
        put("name", name); put("call", "resolve")
        put("input", buildJsonObject {
            put("keys", orderKeys(keys))
            put("summaries", JsonArray(summaries.map { (key, value) -> buildJsonObject {
                put("key", orderKey(key)); put("summary", rowSummaryJson(value))
            } }))
        })
        put("expect", JsonArray(EntryRows.resolve(keys, summaries).map { row -> buildJsonObject {
            put("key", orderKey(row.key)); put("summary", row.summary?.let(::rowSummaryJson) ?: kotlinx.serialization.json.JsonNull)
        } }))
    }
    @Test fun entryRows() {
        val a = EntryKey("alpha", 1); val b = EntryKey("beta", 1); val c = EntryKey("alpha", 2)
        val sa = rowSummary("a", "alpha", 1); val sb = rowSummary("b", "beta", 1)
        val cases = listOf(
            rowCase("empty", emptyList(), emptyMap()),
            rowCase("all missing", listOf(a, b), emptyMap()),
            rowCase("preserve key order", listOf(b, a), mapOf(a to sa, b to sb)),
            rowCase("missing between resolved", listOf(a, c, b), mapOf(a to sa, b to sb)),
            rowCase("duplicate key", listOf(a, a, b), mapOf(a to sa)),
            rowCase("unrequested summary", listOf(a), mapOf(b to sb)),
            rowCase("lookup uses map key", listOf(a), mapOf(a to sb)),
            rowCase("empty keys ignore summaries", emptyList(), mapOf(a to sa))
        )
        val vector = file("entry-rows", "EntryRows", "entryRows", cases)
        check("entry-rows", JsonObject(vector + ("generator" to JsonPrimitive("SharedVectorsTest.entryRows"))))
    }

    private fun groupsHit(id: String, tier: Int) = com.kukilabu.domain.model.SearchHit(
        com.kukilabu.domain.model.HymnSummary(id, "synthetic", 1, "Sample $id", "Placeholder $id"), tier, null)
    private fun groupsHitJson(hit: com.kukilabu.domain.model.SearchHit) = buildJsonObject {
        put("id", hit.summary.id); put("tier", hit.tier)
    }
    private fun groupTierCase(tier: Int) = buildJsonObject {
        put("name", "tier $tier"); put("call", "groupOf"); put("input", buildJsonObject { put("tier", tier) })
        put("expect", SearchGroups.groupOf(tier).name)
    }
    private fun groupsCase(name: String, hits: List<com.kukilabu.domain.model.SearchHit>) = buildJsonObject {
        put("name", name); put("call", "of"); put("input", buildJsonObject { put("hits", JsonArray(hits.map(::groupsHitJson))) })
        put("expect", JsonArray(SearchGroups.of(hits).map { (group, members) -> buildJsonObject {
            put("group", group.name); put("hits", JsonArray(members.map(::groupsHitJson)))
        } }))
    }
    private fun visibleCase(name: String, size: Int, expanded: Boolean) = buildJsonObject {
        val rows = (0 until size).toList(); put("name", name); put("call", "visible")
        put("input", buildJsonObject { put("rows", orderInts(rows)); put("expanded", expanded) })
        put("expect", orderInts(SearchGroups.visible(rows, expanded)))
    }
    @Test fun searchGroups() {
        val hits = listOf(groupsHit("a", 5), groupsHit("b", 2), groupsHit("c", 0), groupsHit("d", 3),
            groupsHit("e", 1), groupsHit("f", 4), groupsHit("g", 99), groupsHit("h", -1))
        val cases = listOf(-1, 0, 1, 2, 3, 4, 5, 6, Int.MAX_VALUE).map(::groupTierCase) + listOf(
            groupsCase("empty groups", emptyList()), groupsCase("interleaved group order and stable members", hits),
            groupsCase("duplicate hits", listOf(hits[0], hits[0])),
            visibleCase("empty rows", 0, false), visibleCase("below cap", 24, false),
            visibleCase("at cap", 25, false), visibleCase("above cap", 26, false),
            visibleCase("expanded", 26, true)
        )
        val vector = file("search-groups", "SearchGroups", "searchGroups", cases)
        check("search-groups", JsonObject(vector + ("generator" to JsonPrimitive("SharedVectorsTest.searchGroups"))))
    }

    private fun uiJson(value: UiVariantOverrides) = Json.parseToJsonElement(VariantCodec.serializeOverrides(value))
    private fun uiParseCase(name: String, raw: String?) = buildJsonObject {
        val value = VariantCodec.parseOverrides(raw)
        put("name", name); put("call", "parseOverrides")
        put("input", buildJsonObject { put("raw", raw?.let(::JsonPrimitive) ?: kotlinx.serialization.json.JsonNull) })
        put("expect", buildJsonObject {
            put("overrides", uiJson(value)); put("hasCustomizations", value.hasCustomizations())
            put("hasThemeCustomizations", value.hasThemeCustomizations())
            put("readerChoicesOnly", uiJson(value.readerChoicesOnly())); put("keptAcrossPresets", uiJson(value.keptAcrossPresets()))
        })
    }
    private fun uiThemeCase(name: String, existing: List<SavedCustomTheme>, newName: String, base: String, id: String) = buildJsonObject {
        val overrides = UiVariantOverrides(accentColor = AccentColorVariant.TEAL)
        put("name", name); put("call", "addTheme")
        put("input", buildJsonObject {
            put("existing", Json.parseToJsonElement(VariantCodec.serializeSavedThemes(existing)))
            put("name", newName); put("baseStyleName", base); put("id", id); put("overrides", uiJson(overrides))
        })
        put("expect", Json.parseToJsonElement(VariantCodec.serializeSavedThemes(VariantCodec.addTheme(existing, newName, base, overrides, id))))
    }
    private fun uiDeleteCase(name: String, existing: List<SavedCustomTheme>, id: String) = buildJsonObject {
        put("name", name); put("call", "deleteTheme")
        put("input", buildJsonObject { put("existing", Json.parseToJsonElement(VariantCodec.serializeSavedThemes(existing))); put("id", id) })
        put("expect", Json.parseToJsonElement(VariantCodec.serializeSavedThemes(VariantCodec.deleteTheme(existing, id))))
    }
    private fun uiSavedCase(name: String, raw: String?) = buildJsonObject {
        put("name", name); put("call", "parseSavedThemes")
        put("input", buildJsonObject { put("raw", raw?.let(::JsonPrimitive) ?: kotlinx.serialization.json.JsonNull) })
        put("expect", Json.parseToJsonElement(VariantCodec.serializeSavedThemes(VariantCodec.parseSavedThemes(raw))))
    }
    @Test fun uiVariants() {
        val sample = SavedCustomTheme("id-a", "Sample", "BASE", UiVariantOverrides())
        val many = (0 until 12).map { SavedCustomTheme("id-$it", "Sample $it", "BASE", UiVariantOverrides()) }
        val cases = listOf(
            uiParseCase("null defaults", null), uiParseCase("blank defaults", " "), uiParseCase("malformed defaults", "{bad"),
            uiParseCase("empty object", "{}"),
            uiParseCase("unknown option coerced", """{"cardStyle":"FUTURE","listDensity":"COMPACT","readerLayout":"FUTURE"}"""),
            uiParseCase("null required option", """{"listDensity":null,"accentColor":"TEAL"}"""),
            uiParseCase("legacy home names", """{"showHymnOfDay":true,"showRecentlyViewed":false}"""),
            uiParseCase("current home and reading", """{"hymnOfDayOnHome":true,"lyricsHeaderStyle":"CLASSIC","lyricsVerseStyle":"DROP","lyricsChorusStyle":"CARD"}"""),
            uiParseCase("retired choices", """{"lyricsTitleStyle":"GRADIENT_BANNER","lyricsSolfaStyle":"LEFT_MONO_BAR"}"""),
            uiParseCase("preserve layout choices", """{"accentColor":"VIOLET","bookBarStyle":"PILLS","bookBarHeight":"COMPACT","hymnListLayout":"SEPARATE_CARDS","listDensity":"COZY"}"""),
            uiParseCase("unknown fields ignored", """{"unknown":123,"showRecentlyViewed":false}"""),
            uiSavedCase("null themes", null), uiSavedCase("malformed themes", "not a list"),
            uiThemeCase("add new", emptyList(), " Example ", "BASE", "id-b"),
            uiThemeCase("replace case insensitive", listOf(sample), " sample ", "BASE2", "id-b"),
            uiThemeCase("blank name ignored", listOf(sample), " ", "BASE", "id-b"),
            uiThemeCase("name truncated", emptyList(), "abcdefghijklmnopqrstuvwxyz012345", "BASE", "id-b"),
            uiThemeCase("cap saved themes", many, "Newest", "BASE", "new"),
            uiDeleteCase("delete existing", listOf(sample), "id-a"), uiDeleteCase("delete missing", listOf(sample), "none")
        )
        val vector = file("ui-variants", "UiVariantModels", "uiVariants", cases)
        check("ui-variants", JsonObject(vector + ("generator" to JsonPrimitive("SharedVectorsTest.uiVariants"))))
    }

    private fun manifestFixture() = HymnDataManifest(
        schema = 1, channel = "prod", packFormat = 2, keyId = "fixture-id", dataVersion = 2,
        contentHash = "a".repeat(64), packMode = "release", songCount = 2,
        books = listOf(HymnDataBook("alpha", "Sample", 2)), tag = "data-v2",
        file = "hymns-v2-aaaaaaaa.klp", size = 100, sha256 = "b".repeat(64), minAppVersionCode = 1)
    private fun manifestJson(m: HymnDataManifest) = Json.parseToJsonElement(Json.encodeToString(HymnDataManifest.serializer(), m))
    private fun manifestCase(name: String, m: HymnDataManifest, channel: String = "prod", keyId: String = "fixture-id",
        installedVersion: Int = 1, installedHash: String? = null, appVersion: Long = 1) = buildJsonObject {
        put("name", name); put("call", "check")
        put("input", buildJsonObject {
            put("manifest", manifestJson(m)); put("channel", channel); put("keyId", keyId)
            put("installedDataVersion", installedVersion); put("installedContentHash", installedHash?.let(::JsonPrimitive) ?: kotlinx.serialization.json.JsonNull)
            put("appVersionCode", appVersion)
        })
        put("expect", when (val verdict = HymnDataPolicy.check(m, channel, keyId, installedVersion, installedHash, appVersion)) {
            is ManifestVerdict.Invalid -> buildJsonObject { put("kind", "invalid"); put("reason", verdict.reason) }
            ManifestVerdict.UpToDate -> buildJsonObject { put("kind", "upToDate") }
            is ManifestVerdict.NeedsAppUpdate -> buildJsonObject { put("kind", "needsAppUpdate"); put("manifest", manifestJson(verdict.manifest)) }
            is ManifestVerdict.Available -> buildJsonObject { put("kind", "available"); put("manifest", manifestJson(verdict.manifest)); put("packUrl", verdict.packUrl) }
        })
    }
    private fun manifestPackCase(name: String, m: HymnDataManifest, books: List<Pair<String, Int>>, rights: List<String>, count: Int) = buildJsonObject {
        put("name", name); put("call", "packProblem")
        put("input", buildJsonObject {
            put("manifest", manifestJson(m)); put("books", JsonArray(books.map { (id, n) -> buildJsonObject { put("id", id); put("hymns", n) } }))
            put("rights", strings(rights)); put("songCount", count)
        })
        put("expect", HymnDataPolicy.packProblem(m, books, rights, count)?.let(::JsonPrimitive) ?: kotlinx.serialization.json.JsonNull)
    }
    private fun manifestUrlCase(channel: String) = buildJsonObject {
        put("name", "URLs $channel"); put("call", "urls"); put("input", buildJsonObject { put("channel", channel) })
        put("expect", buildJsonObject {
            put("manifest", HymnDataPolicy.manifestUrl(channel)?.let(::JsonPrimitive) ?: kotlinx.serialization.json.JsonNull)
            put("signature", HymnDataPolicy.signatureUrl(channel)?.let(::JsonPrimitive) ?: kotlinx.serialization.json.JsonNull)
        })
    }
    @Test fun manifestPolicy() {
        val m = manifestFixture(); val stage = m.copy(channel = "staging", tag = "staging", packMode = "dev")
        val cases = listOf(
            manifestCase("available", m), manifestCase("already installed version", m, installedVersion = 2),
            manifestCase("same content", m, installedHash = m.contentHash),
            manifestCase("needs app update", m.copy(minAppVersionCode = 2)),
            manifestCase("staging dev", stage, channel = "staging"),
            manifestCase("bad schema", m.copy(schema = 2)), manifestCase("wrong channel", m.copy(channel = "staging")),
            manifestCase("bad format", m.copy(packFormat = 1)), manifestCase("wrong key identifier", m, keyId = "other"),
            manifestCase("bad version", m.copy(dataVersion = 0)), manifestCase("bad digest", m.copy(contentHash = "not-a-digest")),
            manifestCase("production dev mode", m.copy(packMode = "dev")), manifestCase("mismatched tag", m.copy(tag = "data-v3")),
            manifestCase("bad filename", m.copy(file = "not-a-pack")), manifestCase("empty pack", m.copy(size = 0)),
            manifestCase("oversize pack", m.copy(size = HymnDataPolicy.MAX_PACK_BYTES + 1)),
            manifestCase("no books", m.copy(books = emptyList())), manifestCase("duplicate books", m.copy(books = m.books + m.books)),
            manifestCase("bad book", m.copy(books = listOf(HymnDataBook("UPPER", "Sample", 1)))),
            manifestPackCase("pack matches", m, listOf("alpha" to 2), listOf("permission"), 2),
            manifestPackCase("pack wrong book", m, listOf("beta" to 2), listOf("permission"), 2),
            manifestPackCase("pack wrong count", m, listOf("alpha" to 3), listOf("permission"), 2),
            manifestPackCase("pack wrong song count", m, listOf("alpha" to 2), listOf("permission"), 3),
            manifestPackCase("unsettled production", m, listOf("alpha" to 2), listOf("unknown"), 2),
            manifestPackCase("unsettled staging", stage, listOf("alpha" to 2), listOf("unknown"), 2),
            manifestUrlCase("prod"), manifestUrlCase("staging"), manifestUrlCase("debug")
        )
        val vector = file("manifest-policy", "HymnDataManifest", "manifestPolicy", cases)
        check("manifest-policy", JsonObject(vector + ("generator" to JsonPrimitive("SharedVectorsTest.manifestPolicy"))))
    }

    private fun sheetLine(line: ChordPro.Line) = buildJsonObject {
        put("text", line.text); put("marks", JsonArray(line.marks.map { mark -> buildJsonObject { put("index", mark.index); put("chord", mark.chord) } }))
    }
    private fun sheetHymn(hymn: ChordPro.Hymn) = buildJsonObject {
        put("verses", JsonArray(hymn.verses.map { stanza -> JsonArray(stanza.map(::sheetLine)) }))
        put("chorus", hymn.chorus?.let { JsonArray(it.map(::sheetLine)) } ?: kotlinx.serialization.json.JsonNull)
    }
    private fun sheetNull(s: String?) = s?.let(::JsonPrimitive) ?: kotlinx.serialization.json.JsonNull
    private fun sheetKeyCase(name: String, raw: String?) = buildJsonObject {
        put("name", name); put("call", "keyFromSolfa"); put("input", buildJsonObject { put("raw", sheetNull(raw)) })
        put("expect", sheetNull(ChordSheet.keyFromSolfa(raw)))
    }
    private fun sheetWordsCase(name: String, text: String) = buildJsonObject {
        put("name", name); put("call", "words"); put("input", buildJsonObject { put("text", text) })
        put("expect", JsonArray(ChordSheet.words(text).map { word -> buildJsonObject {
            put("text", word.text); put("at", word.at); put("spanStart", word.span.first); put("spanEndInclusive", word.span.last)
        } }))
    }
    private fun sheetFileCase(name: String, number: Int, title: String) = buildJsonObject {
        put("name", name); put("call", "fileName"); put("input", buildJsonObject { put("number", number); put("title", title) })
        put("expect", ChordSheet.fileName(number, title))
    }
    private fun sheetReadCase(name: String, text: String?, verses: List<List<String>>, chorus: List<String>?) = buildJsonObject {
        put("name", name); put("call", "readAndOutOfDate")
        put("input", buildJsonObject { put("text", sheetNull(text)); put("verses", shareLines(verses)); put("chorus", chorus?.let(::strings) ?: kotlinx.serialization.json.JsonNull) })
        val parsed = text?.let { ChordSheet.read(it, verses, chorus) }
        put("expect", buildJsonObject {
            put("parsed", parsed?.let { buildJsonObject { put("key", sheetNull(it.key)); put("chords", sheetHymn(it.chords)) } } ?: kotlinx.serialization.json.JsonNull)
            put("outOfDate", ChordSheet.outOfDate(text, verses, chorus))
        })
    }
    private fun sheetEditCase(name: String, raw: String, wordIndex: Int, chord: String?) = buildJsonObject {
        val line = requireNotNull(ChordPro.parse(raw)); val hymn = ChordPro.Hymn(listOf(listOf(line)), null)
        val word = ChordSheet.words(line.text)[wordIndex]
        put("name", name); put("call", "withChord")
        put("input", buildJsonObject { put("hymn", sheetHymn(hymn)); put("verse", 0); put("line", 0); put("wordIndex", wordIndex); put("chord", sheetNull(chord)) })
        val changed = ChordSheet.withChord(hymn, 0, 0, word, chord)
        put("expect", buildJsonObject { put("hymn", sheetHymn(changed)); put("lineText", ChordSheet.lineText(changed.verses[0][0])); put("hasChords", ChordSheet.hasChords(changed)); put("originalChordOver", sheetNull(ChordSheet.chordOver(line, word))) })
    }
    private fun sheetWriteCase(name: String, key: String?, title: String?, verses: List<List<String>>, chorus: List<String>?) = buildJsonObject {
        val hymn = ChordSheet.blank(verses, chorus)
        put("name", name); put("call", "blankAndWrite")
        put("input", buildJsonObject { put("key", sheetNull(key)); put("title", sheetNull(title)); put("verses", shareLines(verses)); put("chorus", chorus?.let(::strings) ?: kotlinx.serialization.json.JsonNull) })
        put("expect", buildJsonObject { put("hymn", sheetHymn(hymn)); put("hasChords", ChordSheet.hasChords(hymn)); put("text", ChordSheet.write(key, hymn, title)) })
    }
    @Test fun chordSheet() {
        val verses = listOf(listOf("alpha beta", "gamma")); val chorus = listOf("delta")
        val sheet = "{key: C}\n{sov}\n[C]alpha [G]beta\ngamma\n{eov}\n{soc}\ndelta\n{eoc}\n"
        val cases = listOf(
            sheetKeyCase("no solfa", null), sheetKeyCase("plain key", "Doh is G.d"),
            sheetKeyCase("flat key", "Doh is B♭. m"), sheetKeyCase("sharp key", "Doh is F#"),
            sheetKeyCase("lowercase letter", "Doh is c"), sheetKeyCase("no match", "Example"),
            sheetWordsCase("empty words", ""), sheetWordsCase("spaces and punctuation", "alpha  beta!"),
            sheetWordsCase("repeat marks and braces", "{alpha beta} (2)"),
            sheetWordsCase("lone marks", "{ alpha } (2)"),
            sheetFileCase("safe title", 7, "Alpha / beta?"), sheetFileCase("empty safe title", 9, "?!"),
            sheetFileCase("long title", 1, "x".repeat(60)),
            sheetWriteCase("blank sheet", "C", "Sample", verses, chorus), sheetWriteCase("empty sheet", null, null, emptyList(), null),
            sheetReadCase("valid sheet", sheet, verses, chorus), sheetReadCase("null sheet", null, verses, chorus),
            sheetReadCase("changed words", sheet, listOf(listOf("alpha zeta", "gamma")), chorus),
            sheetReadCase("unclosed section", "{sov}\nalpha beta", verses, null),
            sheetReadCase("invalid chord", "{sov}\n[bad]alpha beta\ngamma\n{eov}", verses, null),
            sheetReadCase("old repeat mark rebased", "{sov}\n[C]alpha [G]beta x2\n{eov}", listOf(listOf("alpha beta (2)")), null),
            sheetReadCase("bad key dropped", "{key: H}\n{sov}\nalpha\n{eov}", listOf(listOf("alpha")), null),
            sheetEditCase("add chord", "alpha beta", 1, "G"), sheetEditCase("replace chord", "alpha be[C]ta", 1, "G7"),
            sheetEditCase("remove chord", "alpha be[C]ta", 1, null), sheetEditCase("multiple chord ownership", "[C][G]alpha beta", 0, "D")
        )
        val vector = file("chord-sheet", "ChordSheet", "chordSheet", cases)
        check("chord-sheet", JsonObject(vector + ("generator" to JsonPrimitive("SharedVectorsTest.chordSheet"))))
    }

    private fun paletteKeyCase(key: String) = buildJsonObject {
        put("name", "key $key"); put("call", "keyInfo"); put("input", buildJsonObject { put("key", key) })
        put("expect", buildJsonObject {
            put("scale", ChordPalette.scale(key)?.let(::strings) ?: kotlinx.serialization.json.JsonNull)
            put("chords", strings(ChordPalette.inKey(key))); put("numerals", strings(ChordPalette.numerals(key)))
            put("tonic", sheetNull(ChordPalette.tonic(key))); put("signature", ChordPalette.signature(key)); put("display", ChordPalette.display(key))
        })
    }
    private fun paletteChordCase(name: String, chord: String, ending: String, bass: String) = buildJsonObject {
        put("name", name); put("call", "chordInfo")
        put("input", buildJsonObject { put("chord", chord); put("ending", ending); put("bass", bass) })
        put("expect", buildJsonObject {
            put("root", sheetNull(ChordPalette.root(chord))); put("display", ChordPalette.display(chord))
            put("withEnding", sheetNull(ChordPalette.withEnding(chord, ending))); put("withBass", ChordPalette.withBass(chord, bass))
        })
    }
    @Test fun chordPalette() {
        val keys = listOf("C", "G", "D", "A", "E", "B", "F#", "Db", "Ab", "Eb", "Bb", "F",
            "Am", "Em", "Dm", "Gm", "Cm", "F#m", "Ebm", "G#m", "Bbm", "Fm", "D#", "G#", "H", "Bbb", "", "c")
        val cases = keys.map(::paletteKeyCase) + listOf(
            paletteChordCase("flat major seventh", "Ebmaj7", "7", "G"),
            paletteChordCase("minor replace ending", "Cm", "maj7", "E"),
            paletteChordCase("replace existing bass", "C/E", "sus4", "G"),
            paletteChordCase("sharp root", "F#m", "add9", "C#"),
            paletteChordCase("minor bass root", "C", "m7", "Em"),
            paletteChordCase("invalid root", "x", "7", "?"),
            paletteChordCase("empty strings", "", "", ""),
            buildJsonObject { put("name", "offered endings"); put("call", "endings"); put("input", buildJsonObject {}); put("expect", strings(ChordPalette.endings)) }
        )
        val vector = file("chord-palette", "ChordPalette", "chordPalette", cases)
        check("chord-palette", JsonObject(vector + ("generator" to JsonPrimitive("SharedVectorsTest.chordPalette"))))
    }

    @Test fun numberJump() = check("number-jump", file("number-jump", "NumberJump", "numberJump", listOf(
        jumpCase("number alone", "42"),
        jumpCase("book code and leading zeros", "  AB  0042  "),
        jumpCase("lowercase code", "xyz 7"),
        jumpCase("tab separation", "Q\t8"),
        jumpCase("zero is invalid", "0000"),
        jumpCase("missing separator", "AB42"),
        jumpCase("five digits invalid", "12345"),
        jumpCase("non-ascii code invalid", "É 3"),
        jumpCase("non-ascii digits", "١٢"),
        jumpCase("negative invalid", "-1"),
        jumpCase("empty invalid", ""),
        jumpCase("code too long", "ABCDEFGHIJKLM 1"),
    )))

    private fun shortNameCase(name: String, id: String, title: String): JsonObject = buildJsonObject {
        put("name", name); put("call", "of")
        put("input", buildJsonObject { put("id", id); put("title", title) })
        put("expect", BookShortName.of(id, title))
    }

    @Test fun bookShortName() = check("book-short-name", file("book-short-name", "BookShortName", "bookShortName", listOf(
        shortNameCase("known prefix by id", "HOUBUNG-x", "Synthetic"),
        shortNameCase("known prefix by title", "other", "Ladeilhen sample"),
        shortNameCase("trimmed title", "other", "  qux  "),
        shortNameCase("empty title falls back to id", "zebra", "  "),
        shortNameCase("empty both", "", ""),
    )))

    private fun labelsCase(name: String, full: List<String>, short: List<String>, selected: Int, limit: Int): JsonObject = buildJsonObject {
        val actual = BarLabels.choose(full, short, selected) { values -> values.sumOf { it.length } <= limit }
        put("name", name); put("call", "choose")
        put("input", buildJsonObject { put("full", strings(full)); put("short", strings(short)); put("selectedIndex", selected); put("limit", limit) })
        put("expect", strings(actual))
    }

    @Test fun barLabels() = check("bar-labels", file("bar-labels", "BarLabels", "barLabels", listOf(
        labelsCase("full names fit", listOf("Quxx", "Zorr"), listOf("Q", "Z"), 0, 8),
        labelsCase("selected name fits", listOf("Quxx", "Zorr"), listOf("Q", "Z"), 0, 5),
        labelsCase("only short names fit", listOf("Quxx", "Zorr"), listOf("Q", "Z"), 1, 2),
        labelsCase("empty list", emptyList(), emptyList(), 0, 0),
        labelsCase("unselected index", listOf("Quxx", "Zorr"), listOf("Q", "Z"), -1, 2),
    )))

    private fun rankTextCase(name: String, call: String, body: String, query: String, writer: String): JsonObject = buildJsonObject {
        put("name", name); put("call", call)
        put("input", buildJsonObject { put("body", body); put("query", query); put("writer", writer) })
        put("expect", when (call) {
            "lyricText" -> JsonPrimitive(SearchRank.lyricText(body, writer))
            "matchedLyrics" -> SearchRank.matchedLyrics(body, query, writer)?.let(::JsonPrimitive) ?: kotlinx.serialization.json.JsonNull
            "looseningTokens" -> strings(SearchRank.looseningTokens(query))
            else -> error("Unknown search rank call")
        })
    }

    private fun candidate(id: String, title: String, first: String, writer: String, matched: String?, score: Double): Candidate =
        Candidate(com.kukilabu.domain.model.HymnSummary(id, "synthetic", id.toInt(), "", ""), title, first, writer, matched, score)

    private fun candidateJson(c: Candidate) = buildJsonObject {
        put("id", c.summary.id); put("bookId", c.summary.bookId); put("number", c.summary.number)
        put("title", c.normalizedTitle); put("first", c.normalizedFirstLine); put("writer", c.normalizedWriter)
        put("matched", c.matchedLine?.let(::JsonPrimitive) ?: kotlinx.serialization.json.JsonNull); put("score", c.ftsScore)
    }

    private fun rankCase(name: String, query: String, candidates: List<Candidate>): JsonObject = buildJsonObject {
        put("name", name); put("call", "rank")
        put("input", buildJsonObject { put("query", query); put("candidates", JsonArray(candidates.map(::candidateJson))) })
        put("expect", JsonArray(SearchRank.rank(candidates, query).map { hit ->
            buildJsonObject { put("id", hit.summary.id); put("tier", hit.tier) }
        }))
    }

    private fun suggestCase(name: String, query: String, words: List<String>, variants: Map<String, String> = emptyMap()) = buildJsonObject {
        put("name", name); put("call", "suggest")
        put("input", buildJsonObject { put("query", query); put("vocabulary", strings(words)); put("variants", obj(variants)) })
        put("expect", DidYouMean.suggest(query, words.toSet(), variants)?.let(::JsonPrimitive) ?: kotlinx.serialization.json.JsonNull)
    }
    private fun distanceCase(name: String, a: String, b: String) = buildJsonObject {
        put("name", name); put("call", "editDistance")
        put("input", buildJsonObject { put("a", a); put("b", b) }); put("expect", DidYouMean.editDistance(a, b))
    }
    @Test fun didYouMean() {
        val cases = listOf(
            suggestCase("empty vocabulary", "quxx", emptyList()),
            suggestCase("empty query", " ", listOf("quux")),
            suggestCase("exact word", "quux", listOf("quux")),
            suggestCase("short word is untouched", "qux", listOf("quux")),
            suggestCase("single edit", "quxx", listOf("quux")),
            suggestCase("two edits", "quxx", listOf("quuz")),
            suggestCase("more than two edits", "zzzz", listOf("quux")),
            suggestCase("ties retain vocabulary order", "quxx", listOf("quux", "quzx")),
            suggestCase("closest candidate wins", "quxx", listOf("quuz", "quux")),
            suggestCase("multiple tokens", "QUXX ZORR", listOf("quux", "zorr", "zorro")),
            suggestCase("normalization variant", "QAXX", listOf("quux"), mapOf("a" to "u")),
            distanceCase("equal", "quux", "quux"),
            distanceCase("empty first", "", "qux"),
            distanceCase("empty second", "zor", ""),
            distanceCase("substitution", "quux", "quxx"),
            distanceCase("insertion", "qux", "quux"),
            distanceCase("transposition costs two", "ab", "ba"),
            distanceCase("UTF-16 code units", "😀", ""),
        )
        val vector = file("did-you-mean", "DidYouMean", "didYouMean", cases)
        check("did-you-mean", JsonObject(vector + ("generator" to JsonPrimitive("SharedVectorsTest.didYouMean"))))
    }

    private fun autoInt(name: String, call: String, value: Int) = buildJsonObject {
        put("name", name); put("call", call); put("input", buildJsonObject { put("value", value) })
        when (call) {
            "clampDurationSec" -> put("expect", AutoScrollMath.clampDurationSec(value))
            "clampDelaySec" -> put("expect", AutoScrollMath.clampDelaySec(value))
            "snapDurationSec" -> put("expect", AutoScrollMath.snapDurationSec(value))
            "formatDuration" -> put("expect", AutoScrollMath.formatDuration(value))
            else -> error("Unknown call")
        }
    }
    private fun autoSpeed(name: String, pixels: Float, duration: Int, speed: Float) = buildJsonObject {
        put("name", name); put("call", "pixelsPerSecond")
        put("input", buildJsonObject { put("pixels", pixels); put("duration", duration); put("speed", speed) })
        put("expect", AutoScrollMath.pixelsPerSecond(pixels, duration, speed))
    }
    private fun autoRemaining(name: String, duration: Int, progress: Float) = buildJsonObject {
        put("name", name); put("call", "remainingSec")
        put("input", buildJsonObject { put("duration", duration); put("progress", progress) })
        put("expect", AutoScrollMath.remainingSec(duration, progress))
    }
    private fun autoReduced(name: String, owed: Float, jump: Float) = buildJsonObject {
        put("name", name); put("call", "reducedMotionJump")
        put("input", buildJsonObject { put("owed", owed); put("jump", jump) })
        put("expect", AutoScrollMath.reducedMotionJump(owed, jump))
    }
    private fun autoHold(name: String, viewport: Float, speed: Float) = buildJsonObject {
        put("name", name); put("call", "setlistAdvanceHoldSec")
        put("input", buildJsonObject { put("viewport", viewport); put("speed", speed) })
        put("expect", AutoScrollMath.setlistAdvanceHoldSec(viewport, speed))
    }
    @Test fun autoScrollMath() {
        val parsed = listOf(" alpha:1=45 ", "invalid", "beta:1=999", "alpha:1=61", "z:2=nope").joinToString("\n")
        val map = AutoScrollMath.parsePerSongDurations(parsed)
        val parsedCase = buildJsonObject {
            put("name", "parse durations and replace duplicate without reordering"); put("call", "parsePerSongDurations")
            put("input", buildJsonObject { put("raw", parsed) }); put("expect", JsonObject(map.mapValues { JsonPrimitive(it.value) }))
        }
        val serializeCase = buildJsonObject {
            put("name", "serialize and clamp durations"); put("call", "serializePerSongDurations")
            put("input", buildJsonObject { put("values", JsonObject(mapOf("alpha:1" to JsonPrimitive(20), "beta:1" to JsonPrimitive(700)))) })
            put("expect", AutoScrollMath.serializePerSongDurations(linkedMapOf("alpha:1" to 20, "beta:1" to 700)))
        }
        val keyCase = buildJsonObject {
            put("name", "book and number form key"); put("call", "songKey")
            put("input", buildJsonObject { put("book", "alpha"); put("number", 21) }); put("expect", AutoScrollMath.songKey("alpha", 21))
        }
        val cases = listOf(
            autoInt("duration below minimum", "clampDurationSec", 1), autoInt("duration above maximum", "clampDurationSec", 601),
            autoInt("duration in range", "clampDurationSec", 150), autoInt("delay below minimum", "clampDelaySec", -1),
            autoInt("delay above maximum", "clampDelaySec", 31), autoInt("snap down", "snapDurationSec", 154),
            autoInt("snap half up", "snapDurationSec", 155), autoInt("snap clamps", "snapDurationSec", 0),
            autoInt("negative format", "formatDuration", -1), autoInt("minute zero padding", "formatDuration", 65),
            autoSpeed("normal speed", 1500f, 150, 1f), autoSpeed("zero scroll", 0f, 150, 1f),
            autoSpeed("clamped speed and duration", 150f, 10, 3f),
            autoRemaining("remaining at start", 150, 0f), autoRemaining("remaining rounds up", 150, 0.25f),
            autoRemaining("remaining at end", 150, 1f), autoRemaining("remaining past end", 150, 2f),
            autoReduced("hold before threshold", 2f, 3f), autoReduced("jump at threshold", 3f, 3f),
            autoReduced("negative owed", -1f, 3f), autoHold("invalid speed", 100f, 0f),
            autoHold("clamp short hold", 100f, 100f), autoHold("clamp long hold", 1000f, 1f),
            autoHold("rounded hold", 105f, 10f), parsedCase, serializeCase, keyCase,
        )
        val vector = file("auto-scroll-math", "AutoScrollMath", "autoScrollMath", cases)
        check("auto-scroll-math", JsonObject(vector + ("generator" to JsonPrimitive("SharedVectorsTest.autoScrollMath"))))
    }

    @Test fun searchRank() = check("search-rank", file("search-rank", "SearchRank", "searchRank", listOf(
        rankTextCase("loosen unique trigram tokens", "looseningTokens", "", "qux ab zor qux", ""),
        rankTextCase("writer suffix removed", "lyricText", "qux zor writer", "", "writer"),
        rankTextCase("non-suffix retained", "lyricText", "writer qux", "", "writer"),
        rankTextCase("match lyric token", "matchedLyrics", "qux zor writer", "qux", "writer"),
        rankTextCase("writer alone is not lyric", "matchedLyrics", "qux zor writer", "writer", "writer"),
        rankTextCase("short token is not trigram", "matchedLyrics", "ab zor", "ab", ""),
        rankCase("rank by tier then score", "qux", listOf(
            candidate("1", "other", "other", "qux writer", null, -3.0),
            candidate("2", "other", "qux line", "", "qux line", -1.0),
            candidate("3", "qux title", "", "", "qux line", -0.1),
            candidate("4", "other", "other", "", "qux text", -10.0),
            candidate("5", "qux title", "", "", "qux line", -2.0),
        )),
    )))

    private fun backupEncode(name: String, contents: Backup.Contents): JsonObject = buildJsonObject {
        put("name", name); put("call", "encode")
        val encoded = Backup.encode(contents)
        put("input", buildJsonObject { put("contents", json.parseToJsonElement(encoded)) })
        put("expect", encoded)
    }

    private fun backupParse(name: String, raw: String): JsonObject = buildJsonObject {
        put("name", name); put("call", "parse")
        put("input", buildJsonObject { put("raw", raw) })
        put("expect", when (val decoded = Backup.parse(raw)) {
            is Backup.Decoded.Ok -> buildJsonObject { put("kind", "ok"); put("encoded", Backup.encode(decoded.contents)) }
            Backup.Decoded.NotABackup -> buildJsonObject { put("kind", "notABackup") }
            Backup.Decoded.TooNew -> buildJsonObject { put("kind", "tooNew") }
            Backup.Decoded.TooLarge -> buildJsonObject { put("kind", "tooLarge") }
        })
    }

    private fun titleCaseCase(name: String, call: String, raw: String) = buildJsonObject {
        put("name", name); put("call", call); put("input", buildJsonObject { put("raw", raw) })
        put("expect", when (call) { "of" -> TitleCase.of(raw); "display" -> TitleCase.display(raw); else -> error("Unknown call") })
    }
    @Test fun titleCase() {
        val cases = listOf(
            titleCaseCase("empty input", "of", ""),
            titleCaseCase("uppercase words", "of", "QUX ZOR"),
            titleCaseCase("whitespace collapses", "of", "  QUX\tZOR\nVIM  "),
            titleCaseCase("hyphen parts", "of", "QUX-ZOR"),
            titleCaseCase("apostrophe remains inside word", "of", "QUX'ZOR"),
            titleCaseCase("punctuation before first letter", "of", "(QUX)!"),
            titleCaseCase("digits before first letter", "of", "42QUX"),
            titleCaseCase("no letters", "of", "123-!?"),
            titleCaseCase("accented letters", "of", "ÉLAN-ÜBER"),
            titleCaseCase("unicode uppercase expansion", "of", "ẞ-İ"),
            titleCaseCase("uppercase display", "display", " QUX ZOR "),
            titleCaseCase("mixed case preserved", "display", " Qux ZOR "),
            titleCaseCase("lowercase display trimmed", "display", " qux-zor "),
            titleCaseCase("blank display", "display", "   "),
        )
        val vector = file("title-case", "TitleCase", "titleCase", cases)
        check("title-case", JsonObject(vector + ("generator" to JsonPrimitive("SharedVectorsTest.titleCase"))))
    }

    @Test fun backup() {
        val sample = Backup.Contents(
            app = Backup.APP, format = 2, createdAt = 123,
            favourites = listOf(Backup.Favourite("synthetic", 3, 10)),
            history = listOf(Backup.Viewed("synthetic", 4, 20)),
            setlists = listOf(Backup.Setlist("Qux", 30, listOf(Backup.Entry("synthetic", 3)))),
            chords = listOf(Backup.Chords("synthetic", 3, "[C]qux", 40)),
            settings = linkedMapOf("keep_screen_on" to JsonPrimitive(true), "reader_text_step" to JsonPrimitive(3)),
            collections = listOf(Backup.Collection("Zor", 50, listOf(Backup.Entry("synthetic", 3)))),
        )
        check("backup", file("backup", "Backup", "backup", listOf(
            backupEncode("empty format one", Backup.Contents(app = Backup.APP, format = 1)),
            backupEncode("complete format two", sample),
            backupParse("full round trip", Backup.encode(sample)),
            backupParse("defaults and unknown fields", """{"app":"kuki-labu","format":1,"extra":"ignored"}"""),
            backupParse("long upper boundary", """{"app":"kuki-labu","format":1,"createdAt":9223372036854775807}"""),
            backupParse("long overflow rejected", """{"app":"kuki-labu","format":1,"createdAt":9223372036854775808}"""),
            backupParse("long lower boundary", """{"app":"kuki-labu","format":1,"createdAt":-9223372036854775808}"""),
            backupParse("long negative overflow", """{"app":"kuki-labu","format":1,"createdAt":-9223372036854775809}"""),
            backupParse("integer exponent", """{"app":"kuki-labu","format":1,"createdAt":10e-1}"""),
            backupParse("fractional exponent rejected", """{"app":"kuki-labu","format":1,"createdAt":1e-1}"""),
            backupParse("fractional long rejected", """{"app":"kuki-labu","format":1,"createdAt":1.0}"""),
            backupParse("integer with leading zeros", """{"app":"kuki-labu","format":1,"createdAt":001}"""),
            backupParse("quoted integer", """{"app":"kuki-labu","format":"1","createdAt":"-1"}"""),
            backupParse("duplicate keys keep last value", """{"app":"other","app":"kuki-labu","format":1,"settings":{"x":1,"x":2}}"""),
            backupParse("numeric settings preserve insertion order", """{"app":"kuki-labu","format":1,"settings":{"3":3,"2":2}}"""),
            backupParse("settings primitives include null", """{"app":"kuki-labu","format":1,"settings":{"a":null,"b":1.0,"c":true,"d":"qux"}}"""),
            backupParse("settings objects rejected", """{"app":"kuki-labu","format":1,"settings":{"x":{}}}"""),
            backupParse("null list rejected", """{"app":"kuki-labu","format":1,"favourites":null}"""),
            backupParse("wrong app", """{"app":"other","format":1}"""),
            backupParse("future format", """{"app":"kuki-labu","format":3}"""),
            backupParse("invalid JSON", "{"),
            backupParse("bad and duplicate entries", """{"app":"kuki-labu","format":1,"favourites":[{"book":"synthetic","number":2},{"book":"synthetic","number":2},{"book":" ","number":3},{"book":"synthetic","number":0}]}"""),
        )))
    }

    // Theme tokens are generated from actual Compose values, including derived decor colors.
    private fun hex(c: androidx.compose.ui.graphics.Color): String =
        "#%08X".format(java.util.Locale.ROOT, c.toArgb())

    private fun instanceFields(type: Class<*>) = type.declaredFields
        .filterNot { java.lang.reflect.Modifier.isStatic(it.modifiers) || it.isSynthetic }
        .map { it.name.replace(Regex("\\$\\d+$"), "") }.toSet()

    private fun themeColors(c: androidx.compose.material3.ColorScheme) = buildJsonObject {
        put("primary", hex(c.primary))
        put("onPrimary", hex(c.onPrimary))
        put("primaryContainer", hex(c.primaryContainer))
        put("onPrimaryContainer", hex(c.onPrimaryContainer))
        put("inversePrimary", hex(c.inversePrimary))
        put("secondary", hex(c.secondary))
        put("onSecondary", hex(c.onSecondary))
        put("secondaryContainer", hex(c.secondaryContainer))
        put("onSecondaryContainer", hex(c.onSecondaryContainer))
        put("tertiary", hex(c.tertiary))
        put("onTertiary", hex(c.onTertiary))
        put("tertiaryContainer", hex(c.tertiaryContainer))
        put("onTertiaryContainer", hex(c.onTertiaryContainer))
        put("background", hex(c.background))
        put("onBackground", hex(c.onBackground))
        put("surface", hex(c.surface))
        put("onSurface", hex(c.onSurface))
        put("surfaceVariant", hex(c.surfaceVariant))
        put("onSurfaceVariant", hex(c.onSurfaceVariant))
        put("surfaceTint", hex(c.surfaceTint))
        put("inverseSurface", hex(c.inverseSurface))
        put("inverseOnSurface", hex(c.inverseOnSurface))
        put("error", hex(c.error))
        put("onError", hex(c.onError))
        put("errorContainer", hex(c.errorContainer))
        put("onErrorContainer", hex(c.onErrorContainer))
        put("outline", hex(c.outline))
        put("outlineVariant", hex(c.outlineVariant))
        put("scrim", hex(c.scrim))
        put("surfaceBright", hex(c.surfaceBright))
        put("surfaceDim", hex(c.surfaceDim))
        put("surfaceContainer", hex(c.surfaceContainer))
        put("surfaceContainerHigh", hex(c.surfaceContainerHigh))
        put("surfaceContainerHighest", hex(c.surfaceContainerHighest))
        put("surfaceContainerLow", hex(c.surfaceContainerLow))
        put("surfaceContainerLowest", hex(c.surfaceContainerLowest))
        put("primaryFixed", hex(c.primaryFixed))
        put("primaryFixedDim", hex(c.primaryFixedDim))
        put("onPrimaryFixed", hex(c.onPrimaryFixed))
        put("onPrimaryFixedVariant", hex(c.onPrimaryFixedVariant))
        put("secondaryFixed", hex(c.secondaryFixed))
        put("secondaryFixedDim", hex(c.secondaryFixedDim))
        put("onSecondaryFixed", hex(c.onSecondaryFixed))
        put("onSecondaryFixedVariant", hex(c.onSecondaryFixedVariant))
        put("tertiaryFixed", hex(c.tertiaryFixed))
        put("tertiaryFixedDim", hex(c.tertiaryFixedDim))
        put("onTertiaryFixed", hex(c.onTertiaryFixed))
        put("onTertiaryFixedVariant", hex(c.onTertiaryFixedVariant))
    }

    private fun themeDecor(d: com.kukilabu.ui.theme.DecorColors) = buildJsonObject {
        put("sheetBg", hex(d.sheetBg))
        put("dialogBg", hex(d.dialogBg))
        put("dialogRim", JsonArray(d.dialogRim.map { JsonPrimitive(hex(it)) }))
        put("specularRim", JsonArray(d.specularRim.map { JsonPrimitive(hex(it)) }))
        put("sheen", JsonArray(d.sheen.map { JsonPrimitive(hex(it)) }))
        put("sheenRim", JsonArray(d.sheenRim.map { JsonPrimitive(hex(it)) }))
        put("auraGlow", hex(d.auraGlow))
        put("collapsedHairline", hex(d.collapsedHairline))
        put("collapsedShadow", hex(d.collapsedShadow))
        put("meshBase", JsonArray(d.meshBase.map { JsonPrimitive(hex(it)) }))
        put("meshOrbs", JsonArray(d.meshOrbs.map { JsonPrimitive(hex(it)) }))
    }

    private fun themeSpec(s: com.kukilabu.ui.theme.AppStyleSpec) = buildJsonObject {
        put("style", s.style.name)
        put("isDark", s.isDark)
        put("colors", themeColors(s.colors))
        put("surfaceKind", s.surfaceKind.name)
        put("badgeKind", s.badgeKind.name)
        put("backdropKind", s.backdropKind.name)
        put("dockKind", s.dockKind.name)
        put("canvasBg", hex(s.canvasBg))
        put("cardBg", hex(s.cardBg))
        put("cardBorder", hex(s.cardBorder))
        put("cardBorderWidth", s.cardBorderWidth.value)
        put("cardRadius", s.cardRadius.value)
        put("cardElevation", s.cardElevation.value)
        put("brutalShadow", s.brutalShadow?.let { JsonPrimitive(hex(it)) } ?: kotlinx.serialization.json.JsonNull)
        put("heroStart", hex(s.heroStart))
        put("heroEnd", hex(s.heroEnd))
        put("heroBorder", hex(s.heroBorder))
        put("heroTitle", hex(s.heroTitle))
        put("heroSubtitle", hex(s.heroSubtitle))
        put("heroArrowBg", hex(s.heroArrowBg))
        put("heroArrowTint", hex(s.heroArrowTint))
        put("heroRadius", s.heroRadius.value)
        put("pillActiveBg", hex(s.pillActiveBg))
        put("pillActiveText", hex(s.pillActiveText))
        put("pillInactiveBg", hex(s.pillInactiveBg))
        put("pillInactiveText", hex(s.pillInactiveText))
        put("pillInactiveBorder", hex(s.pillInactiveBorder))
        put("iconButtonBg", hex(s.iconButtonBg))
        put("iconButtonTint", hex(s.iconButtonTint))
        put("iconButtonBorder", hex(s.iconButtonBorder))
        put("badgeBg", hex(s.badgeBg))
        put("badgeText", hex(s.badgeText))
        put("badgeBorder", s.badgeBorder?.let { JsonPrimitive(hex(it)) } ?: kotlinx.serialization.json.JsonNull)
        put("badgeRadius", s.badgeRadius.value)
        put("badgeMonospace", s.badgeMonospace)
        put("navBg", hex(s.navBg))
        put("navBorder", hex(s.navBorder))
        put("navActiveBg", hex(s.navActiveBg))
        put("navActiveTint", hex(s.navActiveTint))
        put("navInactiveTint", hex(s.navInactiveTint))
        put("chorusBg", hex(s.chorusBg))
        put("chorusBorder", hex(s.chorusBorder))
        put("chorusBarStart", hex(s.chorusBarStart))
        put("chorusBarEnd", hex(s.chorusBarEnd))
        put("heartColor", hex(s.heartColor))
        put("accentDot", s.accentDot?.let { JsonPrimitive(hex(it)) } ?: kotlinx.serialization.json.JsonNull)
        put("glassTint", hex(s.glassTint))
        put("glassBlurRadius", s.glassBlurRadius.value)
        put("controlOutline", s.controlOutline?.let { JsonPrimitive(hex(it)) } ?: kotlinx.serialization.json.JsonNull)
        put("switchOffTrack", s.switchOffTrack?.let { JsonPrimitive(hex(it)) } ?: kotlinx.serialization.json.JsonNull)
        put("decor", themeDecor(s.decor))
        put("numberBadgeOverride", s.numberBadgeOverride?.name?.let(::JsonPrimitive) ?: kotlinx.serialization.json.JsonNull)
    }

    // Fixed shape radii are measured at density 1; CircleShape is a 50% radius.
    private fun themeShape(shape: androidx.compose.ui.graphics.Shape) = buildJsonObject {
        if (shape == androidx.compose.foundation.shape.CircleShape) {
            put("kind", "rounded"); put("radiusPercent", 50)
        } else {
            val corner = shape as androidx.compose.foundation.shape.CornerBasedShape
            put("kind", if (shape is androidx.compose.foundation.shape.CutCornerShape) "cut" else "rounded")
            val size = androidx.compose.ui.geometry.Size(100f, 100f)
            val density = androidx.compose.ui.unit.Density(1f)
            put("topStartDp", corner.topStart.toPx(size, density)); put("topEndDp", corner.topEnd.toPx(size, density))
            put("bottomEndDp", corner.bottomEnd.toPx(size, density)); put("bottomStartDp", corner.bottomStart.toPx(size, density))
        }
    }

    private fun themeShapes(s: com.kukilabu.ui.theme.AppStyleSpec) = buildJsonObject {
        val shape = s.shapes
        put("chip", themeShape(shape.chip())); put("track", themeShape(shape.track()))
        put("segment", themeShape(shape.segment())); put("sheetIcon", themeShape(shape.sheetIcon()))
        put("circleButton", themeShape(shape.circleButton())); put("valuePill", themeShape(shape.valuePill()))
        put("bookTag", themeShape(shape.bookTag())); put("fab", themeShape(shape.fab()))
        put("searchField", themeShape(shape.searchField())); put("settingsTile", themeShape(shape.settingsTile()))
        put("actionButton", themeShape(shape.actionButton())); put("verseBadge", themeShape(shape.verseBadge()))
        put("dock", themeShape(shape.dock())); put("dockItem", themeShape(shape.dockItem()))
        // Parameterized shapes are demonstrated at both inputs, not fixed palettes.
        put("keyRound10Dp", themeShape(shape.key(10.dp))); put("keyRound20Dp", themeShape(shape.key(20.dp)))
        put("circleButtonRadiusSize20Dp", shape.circleButtonRadius(20.dp).value)
        put("circleButtonRadiusSize40Dp", shape.circleButtonRadius(40.dp).value)
        put("panelSegmentRadius10Dp", buildJsonObject {
            com.kukilabu.ui.theme.PanelPosition.entries.forEach { put(it.name, themeShape(shape.panelSegment(it, 10.dp))) }
        })
    }

    @Test fun themeTokens() {
        // The composable cannot be invoked without Android composition in a local JVM test.
        // Guard its resolver body, then evaluate its non-dynamic branch using styleSpecFor.
        val source = File(root, "app/src/main/java/com/kukilabu/ui/theme/Theme.kt").readText()
        val resolver = source.substringAfter("fun baseStyleFor(").substringBefore("\n}\n")
        assertEquals("baseStyleFor changed; re-evaluate the vector resolver", """uiStyle: UiStyle, choice: ThemeChoice, systemDark: Boolean = androidx.compose.foundation.isSystemInDarkTheme()): AppStyleSpec {
    val context = LocalContext.current
    val baseSpec = remember(uiStyle) { styleSpecFor(uiStyle) }
    return if (choice == ThemeChoice.DYNAMIC && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val dynColors = if (systemDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        baseSpec.withDynamicColors(dynColors, systemDark)
    } else {
        baseSpec
    }""", resolver)
        val styles = com.kukilabu.data.prefs.UiStyle.entries
        val choices = com.kukilabu.data.prefs.ThemeChoice.entries.filter { it.name != "DYNAMIC" }
        assertEquals(20, styles.size)
        assertEquals(8, choices.size)
        assertEquals(setOf("SYSTEM", "LIGHT", "DARK", "SEPIA", "MIDNIGHT_INDIGO", "FOREST_SAGE", "WARM_SUNSET", "LOFI_LAVENDER", "DYNAMIC"), com.kukilabu.data.prefs.ThemeChoice.entries.map { it.name }.toSet())
        val tokens = styles.associate { style ->
            val spec = com.kukilabu.ui.theme.styleSpecFor(style)
            style.name to buildJsonObject { put("spec", themeSpec(spec)); put("shapes", themeShapes(spec)) }
        }
        val firstSpec = tokens.values.first()["spec"] as JsonObject
        // Ensure new model properties cannot silently go missing from this export.
        assertEquals(instanceFields(com.kukilabu.ui.theme.AppStyleSpec::class.java), firstSpec.keys)
        assertEquals(instanceFields(com.kukilabu.ui.theme.DecorColors::class.java), (firstSpec["decor"] as JsonObject).keys)
        val schemeColorFields = androidx.compose.material3.ColorScheme::class.java.declaredFields
            .filter { !java.lang.reflect.Modifier.isStatic(it.modifiers) && it.type == java.lang.Long.TYPE }
            .map { it.name }.toSet()
        assertEquals(schemeColorFields, (firstSpec["colors"] as JsonObject).keys)
        val cases = styles.flatMap { style -> choices.flatMap { choice -> listOf(false, true).map { dark ->
            buildJsonObject {
                put("style", style.name); put("theme", choice.name); put("systemDark", dark)
                put("tokensRef", style.name)
            }
        } } }
        assertEquals(320, cases.size)
        val vector = buildJsonObject {
            put("schema", 1); put("name", "theme-tokens")
            put("sources", JsonArray(listOf("Theme.kt", "UiStyleSpec.kt", "DecorColors.kt", "StyleShapes.kt").map { JsonPrimitive("app/src/main/java/com/kukilabu/ui/theme/$it") }))
            put("generator", "SharedVectorsTest.themeTokens")
            put("colorFormat", "#AARRGGBB"); put("dimensionUnit", "dp")
            put("resolution", "For every non-dynamic theme and either system mode, baseStyleFor returns styleSpecFor(style); token references index styles by name.")
            put("dynamic", buildJsonObject {
                put("theme", "DYNAMIC"); put("kind", "runtime-device-dependent")
                put("android12Plus", "Derived from device wallpaper and system light/dark mode; no fixed palette.")
                put("preAndroid12", "Falls back to the selected base style.")
                put("ios", "Unavailable; drawn as SYSTEM.")
            })
            put("styles", JsonObject(tokens)); put("cases", JsonArray(cases))
        }
        check("theme-tokens", vector)
    }

    // Pure card layout data only. Android font measurement and wrapping are excluded.
    private fun cardColor(value: Int) = "#%08X".format(java.util.Locale.ROOT, value)
    private fun cardStyle(s: com.kukilabu.ui.share.LyricCardStyle) = buildJsonObject {
        val label = com.kukilabu.app.R.string::class.java.fields.single { it.getInt(null) == s.nameRes }.name
        put("name", s.name); put("nameResource", label)
        put("startColor", cardColor(s.startColor)); put("endColor", cardColor(s.endColor))
        put("textColor", cardColor(s.textColor)); put("accentColor", cardColor(s.accentColor))
        put("glowColor", cardColor(s.glowColor))
    }
    private fun cardAspect(a: com.kukilabu.ui.share.LyricCardAspect) = buildJsonObject {
        val m = com.kukilabu.ui.share.LyricCardLayout.metrics(a)
        put("name", a.name); put("width", a.width); put("height", a.height); put("shortLabel", a.shortLabel)
        put("metrics", buildJsonObject { put("padTop", m.padTop); put("padBottom", m.padBottom); put("startLyricPx", m.startLyricPx) })
    }
    private fun cardLineCase(name: String, lines: List<String>, labelFormat: String) = buildJsonObject {
        val out = com.kukilabu.ui.share.LyricCardLayout.cardLines(lines) { labelFormat.replace("{n}", it.toString()) }
        put("name", name); put("call", "cardLines")
        put("input", buildJsonObject { put("lines", strings(lines)); put("badgeFormat", labelFormat) })
        put("expect", JsonArray(out.map { line -> buildJsonObject {
            put("text", line.text); put("group", line.group.name)
            put("badges", JsonArray(line.badges.map { range -> buildJsonObject {
                put("start", range.first); put("endExclusive", range.last + 1)
            } }))
        } }))
    }
    private fun cardFitCase(name: String, start: Int, type: String, value: Int? = null, sizes: List<Int> = emptyList()) = buildJsonObject {
        val visited = mutableListOf<Int>()
        val result = com.kukilabu.ui.share.LyricCardLayout.fitLyricPx(start) { px ->
            visited += px
            when (type) {
                "always" -> true
                "never" -> false
                "atMost" -> px <= requireNotNull(value)
                "oneOf" -> px in sizes
                else -> error("Unknown predicate")
            }
        }
        put("name", name); put("call", "fitLyricPx")
        put("input", buildJsonObject {
            put("startPx", start); put("predicate", buildJsonObject {
                put("type", type); if (value != null) put("value", value)
                if (type == "oneOf") put("sizes", JsonArray(sizes.map(::JsonPrimitive)))
            })
        })
        put("expect", buildJsonObject { put("px", result); put("testedPx", JsonArray(visited.map(::JsonPrimitive))) })
    }
    private fun cardSubtitleCase(name: String, book: String?, section: String) = buildJsonObject {
        put("name", name); put("call", "subtitle")
        put("input", buildJsonObject { put("bookTitle", book?.let(::JsonPrimitive) ?: kotlinx.serialization.json.JsonNull); put("sectionLabel", section) })
        put("expect", com.kukilabu.ui.share.LyricCardLayout.subtitle(book, section))
    }
    private fun cardStoredCase(call: String, name: String?) = buildJsonObject {
        put("name", "$call: ${name ?: "null"}"); put("call", call)
        put("input", buildJsonObject { put("name", name?.let(::JsonPrimitive) ?: kotlinx.serialization.json.JsonNull) })
        val result = when (call) {
            "storedStyle" -> com.kukilabu.ui.share.LyricCardLayout.storedStyle(name).name
            "storedAspect" -> com.kukilabu.ui.share.LyricCardLayout.storedAspect(name).name
            else -> error("Unknown stored choice")
        }
        put("expect", result)
    }
    private fun cardBadgeCase(label: String) = buildJsonObject {
        put("name", "badge: $label"); put("call", "badgeTextPx")
        put("input", buildJsonObject { put("label", label) })
        put("expect", com.kukilabu.ui.share.LyricCardLayout.badgeTextPx(label))
    }

    @Test fun cardLayout() {
        val layoutClass = com.kukilabu.ui.share.LyricCardLayout::class.java
        val constants = layoutClass.fields.filter {
            java.lang.reflect.Modifier.isStatic(it.modifiers) && java.lang.reflect.Modifier.isFinal(it.modifiers) && it.name != "\$stable" &&
                (it.type == java.lang.Integer.TYPE || it.type == java.lang.Float.TYPE)
        }.sortedBy { it.name }
        val constantNames = setOf(
            "SIDE_PAD", "BADGE", "BADGE_RADIUS", "BADGE_GAP", "TITLE_PX", "TITLE_LINE_HEIGHT", "TITLE_MAX_LINES",
            "SUBTITLE_PX", "SUBTITLE_GAP", "BODY_TOP_GAP", "BODY_BOTTOM_GAP", "LYRIC_LINE_HEIGHT", "LYRIC_INDENT",
            "LYRIC_MIN_PX", "LYRIC_STEP_PX", "ACCENT_BAR", "FOOTER_TOP", "DIVIDER", "PILL_HEIGHT", "PILL_TEXT_PX",
            "WORDMARK_PX", "WORDMARK_ALPHA", "REPEAT_BADGE_WIDTH", "REPEAT_BADGE_HEIGHT", "REPEAT_BADGE_TEXT", "GROUP_BAR", "GROUP_BAR_GAP",
        )
        assertEquals(constantNames, constants.map { it.name }.toSet())
        val methods = layoutClass.declaredMethods.filter { java.lang.reflect.Modifier.isPublic(it.modifiers) && !it.isSynthetic }.map { it.name }.toSet()
        assertEquals(setOf("metrics", "badgeTextPx", "fitLyricPx", "cardLines", "subtitle", "storedStyle", "storedAspect"), methods)
        assertEquals(setOf("nameRes", "startColor", "endColor", "textColor", "accentColor", "glowColor"), instanceFields(com.kukilabu.ui.share.LyricCardStyle::class.java))
        assertEquals(setOf("width", "height", "shortLabel"), instanceFields(com.kukilabu.ui.share.LyricCardAspect::class.java))
        assertEquals(setOf("padTop", "padBottom", "startLyricPx"), instanceFields(com.kukilabu.ui.share.LyricCardLayout.Metrics::class.java))
        assertEquals(setOf("text", "badges", "group"), instanceFields(com.kukilabu.ui.share.LyricCardLayout.CardLine::class.java))
        val aspects = com.kukilabu.ui.share.LyricCardAspect.entries
        val styles = com.kukilabu.ui.share.LyricCardStyle.entries
        assertEquals(setOf("STORY", "SQUARE", "PORTRAIT"), aspects.map { it.name }.toSet())
        assertEquals(setOf("SPOTIFY_OCEAN", "MIDNIGHT", "FOREST", "SUNSET", "SAKURA_ROSE", "ROYAL_GOLD", "PAPER", "OBSIDIAN_NEON"), styles.map { it.name }.toSet())
        val cases = listOf(
            cardLineCase("empty input", emptyList(), "×{n}"),
            cardLineCase("plain and blank", listOf("qux zor", "", " "), "×{n}"),
            cardLineCase("two repeats and punctuation", listOf("qux (3), zor (2)."), "×{n}"),
            cardLineCase("three-line group", listOf("{qux", "zor (3)", "vim} (2)"), "×{n}"),
            cardLineCase("single-line group", listOf("{qux} (9)"), "×{n}"),
            cardLineCase("unmatched group end", listOf("qux} (2)"), "×{n}"),
            cardLineCase("unmatched group start", listOf("{qux", "zor"), "×{n}"),
            cardLineCase("adjacent groups and alternate labels", listOf("{qux} (2)", "{zor", "vim} (3)"), "repeat-{n}"),
            cardLineCase("invalid markers remain text", listOf("qux (1)", "zor (10)", "{ vim", "vim} (0)"), "×{n}"),
            cardLineCase("unicode offsets", listOf("é😀 qux (2) zor (3)"), "×{n}"),
            cardFitCase("story accepts start", 76, "always"),
            cardFitCase("portrait threshold", 66, "atMost", 60),
            cardFitCase("square threshold between steps", 58, "atMost", 53),
            cardFitCase("none fits", 76, "never"),
            cardFitCase("minimum does not call predicate", 34, "always"),
            cardFitCase("below minimum is clamped", 30, "never"),
            cardFitCase("odd start sequence", 61, "atMost", 54),
            cardFitCase("explicit accepted sizes", 66, "oneOf", sizes = listOf(62, 40)),
            cardFitCase("non-monotonic accepted sizes", 58, "oneOf", sizes = listOf(50, 54)),
            cardBadgeCase(""), cardBadgeCase("#2"), cardBadgeCase("#99"), cardBadgeCase("#247"), cardBadgeCase("#1000"),
            cardSubtitleCase("both parts", "qux", "zor 1"), cardSubtitleCase("null book", null, "zor"),
            cardSubtitleCase("blank book", " ", "zor"), cardSubtitleCase("blank section", "qux", " "),
            cardSubtitleCase("both blank", "", ""), cardSubtitleCase("unicode casing", "écho", "qux"),
        ) + styles.map { cardStoredCase("storedStyle", it.name) } +
            listOf(cardStoredCase("storedStyle", null), cardStoredCase("storedStyle", ""), cardStoredCase("storedStyle", "paper"), cardStoredCase("storedStyle", "UNKNOWN")) +
            aspects.map { cardStoredCase("storedAspect", it.name) } +
            listOf(cardStoredCase("storedAspect", null), cardStoredCase("storedAspect", ""), cardStoredCase("storedAspect", "story"), cardStoredCase("storedAspect", "UNKNOWN"))
        val vector = buildJsonObject {
            put("schema", 1); put("name", "card-layout"); put("generator", "SharedVectorsTest.cardLayout")
            put("sources", JsonArray(listOf("LyricCardLayout.kt", "LyricCardRenderer.kt").map { JsonPrimitive("app/src/main/java/com/kukilabu/ui/share/$it") }))
            put("scope", "Pure Kotlin constants, choices, metrics, badge sizing, repeat processing, subtitles, and fitting with explicitly supplied predicates.")
            put("excluded", "Android StaticLayout/TextPaint line breaks and font metrics are platform-measured and intentionally excluded; fit predicates do not represent actual rendered cards.")
            put("badgeRangeUnit", "UTF-16 code units; start inclusive, endExclusive exclusive")
            put("colors", "#AARRGGBB")
            put("units", buildJsonObject {
                put("dimensions", "pixels on the 1080-wide card")
                put("lineHeights", "TITLE_LINE_HEIGHT and LYRIC_LINE_HEIGHT are multipliers")
                put("repeatBadge", "REPEAT_BADGE_WIDTH, REPEAT_BADGE_HEIGHT and REPEAT_BADGE_TEXT are multiples of lyric size")
                put("wordmarkAlpha", "WORDMARK_ALPHA is a unitless opacity")
                put("titleMaxLines", "TITLE_MAX_LINES is a line count")
            })
            put("constants", buildJsonObject { constants.forEach { field ->
                when (field.type) {
                    java.lang.Integer.TYPE -> put(field.name, field.getInt(null))
                    java.lang.Float.TYPE -> put(field.name, field.getFloat(null))
                    else -> error("Unexpected constant type")
                }
            } })
            put("aspects", JsonArray(aspects.map(::cardAspect))); put("styles", JsonArray(styles.map(::cardStyle)))
            put("cases", JsonArray(cases))
        }
        check("card-layout", vector)
    }

}
