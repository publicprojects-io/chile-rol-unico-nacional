package io.publicprojects.chile_rol_unico_nacional

import io.publicprojects.chile_rol_unico_nacional.ChileRolUnicoNacional.Companion.compact
import io.publicprojects.chile_rol_unico_nacional.ChileRolUnicoNacional.Companion.isValid
import io.publicprojects.chile_rol_unico_nacional.ChileRolUnicoNacional.Companion.parse
import io.publicprojects.chile_rol_unico_nacional.ChileRolUnicoNacional.Companion.parseOrNull
import io.publicprojects.chile_rol_unico_nacional.ChileRolUnicoNacional.Companion.validate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ChileRolUnicoNacionalTest {
    /** Every worked example in spec/index.md, with its documented result (null when valid). */
    private val worked: List<Pair<String, ErrorKind?>> = listOf(
            "12.345.678-5" to null,
            "12.345.678-4" to ErrorKind.CHECKSUM,
            "5" to ErrorKind.LENGTH,
            "12.345.678-k" to ErrorKind.CHARACTERS,
            "1-9" to null,
            "100008-K" to null,
            "100002-0" to null,
            "100008-k" to ErrorKind.CHARACTERS,
            "12.345.678-0" to ErrorKind.CHECKSUM,
            "\u00a72.345.678-5" to ErrorKind.CHARACTERS,
    )

    /** Asserts the result of validate for one value; a null expected kind means valid. */
    private fun expect(value: String, expected: ErrorKind?) {
        assertEquals(expected, validate(value), value)
    }

    @Test
    fun exampleIsValidAndEveryConstructorAgrees() {
        expect("12.345.678-5", null)
        assertTrue(isValid("12.345.678-5"))
        val id = parse("12.345.678-5")
        assertEquals(compact("12.345.678-5"), id.value)
        assertEquals("123456785", id.value)
        assertEquals(id.value, id.toString())
        assertEquals(id, parseOrNull("12.345.678-5"))
        assertEquals(id.hashCode(), assertNotNull(parseOrNull("12.345.678-5")).hashCode())
        assertEquals(0, id.compareTo(parse("12.345.678-5")))
    }

    @Test
    fun workedExamples() {
        for ((value, expected) in worked) {
            expect(value, expected)
            assertEquals(expected == null, isValid(value), value)
            if (expected == null) {
                assertEquals(compact(value), parse(value).value, value)
            } else {
                val thrown = assertFailsWith<IdentifierException>(value) { parse(value) }
                assertEquals(expected, thrown.kind, value)
                assertNull(parseOrNull(value), value)
            }
        }
    }

    @Test
    fun compactIsIdempotent() {
        for ((value, expected) in worked) {
            val once = compact(value)
            assertEquals(once, compact(once), value)
            expect(once, expected)
        }
    }

    @Test
    fun validationIsTotal() {
        val chars = "12.345.678-5".codePoints().toArray().map { String(Character.toChars(it)) }
        for (i in chars.indices) {
            for (replacement in listOf("\u00e9", "\u20ac", "\ud835\udfd8", "\u0000", "a", "Z", "-", " ")) {
                val value = chars.toMutableList().also { it[i] = replacement }.joinToString("")
                validate(value)
                compact(value)
            }
        }
        for (i in 0 until chars.size - 1) {
            for (replacement in listOf("\u00e9", "\u00df", "\u00d1", "\ud835\udfd8")) {
                val value = chars.subList(0, i).joinToString("") + replacement +
                    chars.subList(i + 2, chars.size).joinToString("")
                validate(value)
            }
        }
        for (n in 0 until 40) {
            for (c in listOf("0", "9", "A", "\u00e9", "\u20ac", "\u00a7")) {
                validate(c.repeat(n))
            }
        }
    }

    @Test
    fun errorsNameTheRuleAndNeverEchoTheInput() {
        expect("\u00a72.345.678-5", ErrorKind.CHARACTERS)
        val thrown = assertFailsWith<IdentifierException> { parse("\u00a72.345.678-5") }
        assertEquals(ErrorKind.CHARACTERS, thrown.kind)
        assertEquals(ErrorKind.CHARACTERS.description, thrown.message)
        assertFalse(assertNotNull(thrown.message).contains("\u00a7"))
        assertEquals("the check digit or check letter does not match", ErrorKind.CHECKSUM.description)
        assertEquals(
            listOf(ErrorKind.CHARACTERS, ErrorKind.LENGTH, ErrorKind.CHECKSUM, ErrorKind.DATE, ErrorKind.STRUCTURE),
            ErrorKind.entries.toList(),
        )
    }

    // Scheme-specific cases, ported from the Rust crate's tests.

    @Test
    fun checksShortBodyAndKOrZeroCheck() {
        expect("1-9", null)
        expect("100008-K", null)
        expect("100002-0", null)
        expect("100008-k", ErrorKind.CHARACTERS)
        expect("12.345.678-0", ErrorKind.CHECKSUM)
    }
}
