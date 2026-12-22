package com.kukilabu.domain

import java.io.File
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

}
