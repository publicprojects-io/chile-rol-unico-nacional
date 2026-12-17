package io.publicprojects.chile_rol_unico_nacional;

import static io.publicprojects.chile_rol_unico_nacional.ChileRolUnicoNacional.*;
import static org.junit.jupiter.api.Assertions.*;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

class ChileRolUnicoNacionalTest {
    /** Every worked example in spec/index.md, with its documented result (null when valid). */
    static Stream<Object[]> worked() {
        return Stream.of(
            new Object[] {"12.345.678-5", null},
            new Object[] {"12.345.678-4", ErrorKind.CHECKSUM},
            new Object[] {"5", ErrorKind.LENGTH},
            new Object[] {"12.345.678-k", ErrorKind.CHARACTERS},
            new Object[] {"1-9", null},
            new Object[] {"100008-K", null},
            new Object[] {"100002-0", null},
            new Object[] {"100008-k", ErrorKind.CHARACTERS},
            new Object[] {"12.345.678-0", ErrorKind.CHECKSUM},
            new Object[] {"\u00a72.345.678-5", ErrorKind.CHARACTERS});
    }

    /** Asserts the result of validate for one value; a null expected kind means valid. */
    static void expect(String value, ErrorKind expected) {
        assertEquals(Optional.ofNullable(expected), validate(value), value);
    }

    @Test
    void exampleIsValidAndEveryConstructorAgrees() {
        expect("12.345.678-5", null);
        assertTrue(isValid("12.345.678-5"));
        ChileRolUnicoNacional id = parse("12.345.678-5");
        assertEquals(compact("12.345.678-5"), id.value());
        assertEquals("123456785", id.value());
        assertEquals(id.value(), id.toString());
        assertEquals(Optional.of(id), tryParse("12.345.678-5"));
        assertEquals(id.hashCode(), tryParse("12.345.678-5").orElseThrow().hashCode());
        assertEquals(0, id.compareTo(parse("12.345.678-5")));
    }

    @ParameterizedTest
    @MethodSource("worked")
    void workedExamples(String value, ErrorKind expected) {
        expect(value, expected);
        assertEquals(expected == null, isValid(value));
        if (expected == null) {
            assertEquals(compact(value), parse(value).value());
        } else {
            IdentifierException thrown = assertThrows(IdentifierException.class, () -> parse(value));
            assertEquals(expected, thrown.kind());
            assertTrue(tryParse(value).isEmpty());
        }
    }

    @ParameterizedTest
    @MethodSource("worked")
    void compactIsIdempotent(String value, ErrorKind expected) {
        String once = compact(value);
        assertEquals(once, compact(once));
        expect(once, expected);
    }

    @Test
    void validationIsTotal() {
        String[] chars = "12.345.678-5".codePoints().mapToObj(Character::toString).toArray(String[]::new);
        for (int i = 0; i < chars.length; i++) {
            for (String replacement : List.of("\u00e9", "\u20ac", "\ud835\udfd8", "\u0000", "a", "Z", "-", " ")) {
                String[] copy = chars.clone();
                copy[i] = replacement;
                String value = String.join("", copy);
                assertDoesNotThrow(() -> validate(value));
                assertDoesNotThrow(() -> compact(value));
            }
        }
        for (int i = 0; i + 1 < chars.length; i++) {
            for (String replacement : List.of("\u00e9", "\u00df", "\u00d1", "\ud835\udfd8")) {
                String value = String.join("", Arrays.copyOfRange(chars, 0, i)) + replacement
                        + String.join("", Arrays.copyOfRange(chars, i + 2, chars.length));
                assertDoesNotThrow(() -> validate(value));
            }
        }
        for (int n = 0; n < 40; n++) {
            for (String c : List.of("0", "9", "A", "\u00e9", "\u20ac", "\u00a7")) {
                String value = c.repeat(n);
                assertDoesNotThrow(() -> validate(value));
            }
        }
        assertThrows(NullPointerException.class, () -> validate(null));
        assertThrows(NullPointerException.class, () -> compact(null));
        assertThrows(NullPointerException.class, () -> parse(null));
    }

    @Test
    void errorsNameTheRuleAndNeverEchoTheInput() {
        expect("\u00a72.345.678-5", ErrorKind.CHARACTERS);
        IdentifierException thrown = assertThrows(IdentifierException.class, () -> parse("\u00a72.345.678-5"));
        assertEquals(ErrorKind.CHARACTERS, thrown.kind());
        assertEquals(ErrorKind.CHARACTERS.description(), thrown.getMessage());
        assertFalse(thrown.getMessage().contains("\u00a7"));
        assertEquals("the check digit or check letter does not match", ErrorKind.CHECKSUM.description());
        assertEquals(
                List.of(ErrorKind.CHARACTERS, ErrorKind.LENGTH, ErrorKind.CHECKSUM, ErrorKind.DATE, ErrorKind.STRUCTURE),
                List.of(ErrorKind.values()));
    }

    // Scheme-specific cases, ported from the Rust crate's tests.

    @Test
    void checksShortBodyAndKOrZeroCheck() {
        expect("1-9", null);
        expect("100008-K", null);
        expect("100002-0", null);
        expect("100008-k", ErrorKind.CHARACTERS);
        expect("12.345.678-0", ErrorKind.CHECKSUM);
    }
}
