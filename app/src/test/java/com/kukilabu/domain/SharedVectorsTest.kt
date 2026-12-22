package com.kukilabu.domain

import java.io.File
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
        put("generator", "SharedVectorsTest.${when (name) { "repeat-marks" -> "repeatMarks"; "number-jump" -> "numberJump"; else -> name }}")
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
            backupParse("wrong app", """{"app":"other","format":1}"""),
            backupParse("future format", """{"app":"kuki-labu","format":3}"""),
            backupParse("invalid JSON", "{"),
            backupParse("bad and duplicate entries", """{"app":"kuki-labu","format":1,"favourites":[{"book":"synthetic","number":2},{"book":"synthetic","number":2},{"book":" ","number":3},{"book":"synthetic","number":0}]}"""),
        )))
    }

}
