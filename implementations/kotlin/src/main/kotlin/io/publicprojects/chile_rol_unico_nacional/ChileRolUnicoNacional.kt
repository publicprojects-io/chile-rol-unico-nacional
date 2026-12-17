package io.publicprojects.chile_rol_unico_nacional

/**
 * A Unique National Role (RUN) (Chile) that has passed validate, held in its compact form; its
 * companion object holds the functions that validate one.
 *
 * Seven or eight digits plus a trailing check character. The check character is computed with a
 * Modulus-11 algorithm: each body digit, read right to left, is multiplied by a repeating weight
 * sequence 2,3,4,5,6,7; the products are summed; the check value is 11 minus the sum's Modulus-11
 * remainder, where a result of 11 maps to 0 and a result of 10 maps to the letter K.
 *
 * One to eight digits and a check digit or K: weights 2 to 7 repeating from the right, 11 minus the
 * sum modulo 11 (11 is 0, 10 is K). Upper case K only.
 *
 * Nothing is repaired: a value is never trimmed to length, padded, re-cased or guessed. A value
 * that passes is well formed; it does not prove that the identifier was issued.
 *
 * The constructor is private: the only ways to make a value are [parse] and [parseOrNull], and
 * both validate first, so holding one proves the value is well formed. Equality uses the compact
 * form, so two spellings of the same identifier are equal. This is a plain class rather than a
 * value class so that Java callers see ordinary method names.
 *
 * This package is the Kotlin twin of the Rust crate `chile-rol-unico-nacional`: same rules, same
 * error kinds, same worked examples. The contract is in `spec/index.md`.
 *
 * ```kotlin
 * ChileRolUnicoNacional.validate("12.345.678-5") // null
 * ChileRolUnicoNacional.parse("12.345.678-5").value // "123456785"
 * ```
 *
 * @property value The identifier in its [compact] form.
 */
class ChileRolUnicoNacional private constructor(val value: String) : Comparable<ChileRolUnicoNacional> {
    /** True when both hold the same compact form. */
    override fun equals(other: Any?): Boolean = other is ChileRolUnicoNacional && value == other.value

    override fun hashCode(): Int = value.hashCode()

    /** Orders by the compact form. */
    override fun compareTo(other: ChileRolUnicoNacional): Int = value.compareTo(other.value)

    /** The [compact] form, without separators. */
    override fun toString(): String = value

    companion object {
        /**
         * Validates a Unique National Role (RUN) (Chile). The value is first
         * reduced to its [compact] form; the rules then run in order and the first one broken is
         * returned. The errors this identifier can report, in that order:
         *
         * - [ErrorKind.CHARACTERS]: a character outside the identifier's alphabet, such as a letter
         *   where only digits belong, a lower-case letter, or a symbol.
         * - [ErrorKind.LENGTH]: too few or too many characters once separators are removed.
         * - [ErrorKind.CHECKSUM]: the check digit or check letter does not match the rest of the
         *   number, which usually means a typing mistake.
         *
         * @param value the identifier as typed or stored, with or without separators
         * @return null when every rule passes, otherwise the first rule broken. A passing value is
         *     well formed; it is not proof that the identifier was issued.
         */
        @JvmStatic
        fun validate(value: String): ErrorKind? =
            // Separators are removed first, then the identifier's own rules run on what remains.
            validateCompact(compactUnchecked(value))

        /**
         * True when [validate] accepts the identifier.
         *
         * @param value the identifier as typed or stored
         */
        @JvmStatic
        fun isValid(value: String): Boolean = validate(value) == null

        /**
         * The identifier with its separators (space, dot, dash, slash) removed; nothing else is
         * touched.
         *
         * [validate] calls this first, and [ChileRolUnicoNacional] stores its result. It never
         * fails on a string: validation, not normalization, decides whether a value is acceptable.
         * Applying it twice gives the same result as applying it once.
         *
         * @param value the identifier as typed or stored
         * @return the compact form
         */
        @JvmStatic
        fun compact(value: String): String = compactUnchecked(value)

        /**
         * Validates the identifier and keeps its [compact] form.
         *
         * @param value the identifier as typed or stored
         * @return the validated identifier
         * @throws IdentifierException naming the first rule broken
         */
        @JvmStatic
        fun parse(value: String): ChileRolUnicoNacional {
            validate(value)?.let { throw IdentifierException(it) }
            return ChileRolUnicoNacional(compactUnchecked(value))
        }

        /**
         * Like [parse], but returns null instead of throwing for an invalid value.
         *
         * @param value the identifier as typed or stored
         * @return the validated identifier, or null
         */
        @JvmStatic
        fun parseOrNull(value: String): ChileRolUnicoNacional? = if (isValid(value)) ChileRolUnicoNacional(compactUnchecked(value)) else null

        // -------------------------------------------------------------------------------------
        // The validator. It receives the compact form and applies the scheme's rules in order,
        // returning the first rule broken, or null when every rule passes. It returns exactly
        // what the Rust crate's validator returns for the same input.

        private fun validateCompact(s: String): ErrorKind? {
            // Character set: every character but the last is a digit (the RUT body), and the last is
            // the check character, a digit or the letter K standing for the value 10.
            val shape = s.isNotEmpty() &&
                (0 until s.length - 1).all { s[it] in '0'..'9' } &&
                (s[s.length - 1] in '0'..'9' || s[s.length - 1] == 'K')
            // Any other character (a lower-case k included) is reported as Characters.
            if (!shape) {
                return ErrorKind.CHARACTERS
            }
            // The body has one to eight digits, so with the check character the length is 2 to 9.
            if (s.length < 2 || s.length > 9) {
                return ErrorKind.LENGTH
            }
            // Modulo 11 checksum: walk the body from its rightmost digit leftwards with the weights
            // 2 3 4 5 6 7, starting again at 2 after 7 (i % 6 cycles through the six weights).
            val body = digitsOf(s.substring(0, s.length - 1))
            var sum = 0
            for (i in body.indices) {
                sum += body[body.size - 1 - i] * (2 + i % 6)
            }
            // The check value is 11 minus the remainder. Two values do not fit in one digit: 11 (a
            // remainder of 0) is written 0, and 10 is written K; 1 to 9 are written as that digit.
            val n = 11 - sum % 11
            val expected = if (n == 11) '0' else if (n == 10) 'K' else '0' + n
            // The computed character must equal the last character as given, else Checksum.
            return if (expected == s[s.length - 1]) null else ErrorKind.CHECKSUM
        }

        /** Separators removed; see [compact]. */
        private fun compactUnchecked(value: String): String = stripSeparators(value)
    }
}

// ---------------------------------------------------------------------------------------------
// Private helpers. Each identifier package carries its own copy of the helpers it uses, so the
// packages share no code and have no dependencies beyond the Kotlin standard library.

/** The identifier with its separators (space, dot, dash, slash) removed; nothing else is touched. */
private fun stripSeparators(value: String): String =
    value.filter { it != ' ' && it != '.' && it != '-' && it != '/' }

/** The value of each character of an all-digit string. */
private fun digitsOf(s: String): IntArray = IntArray(s.length) { s[it] - '0' }
