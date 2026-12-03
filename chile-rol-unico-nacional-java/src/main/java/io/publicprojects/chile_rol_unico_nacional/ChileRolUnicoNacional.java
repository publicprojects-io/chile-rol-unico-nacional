package io.publicprojects.chile_rol_unico_nacional;

import java.util.Objects;
import java.util.Optional;

/**
 * A Unique National Role (RUN) (Chile) that has passed validate, held in its compact form, together
 * with the static methods that validate one.
 *
 * <p>One to eight digits and a check digit or K: weights 2 to 7 repeating from the right, 11 minus the
 * sum modulo 11 (11 is 0, 10 is K). Upper case K only.
 *
 * <p>The constructor is private: the only ways to make a value are {@link #parse(String)} and
 * {@link #tryParse(String)}, and both validate first, so holding one proves the value is well
 * formed. Equality uses the compact form, so two spellings of the same identifier are equal.
 *
 * <pre>{@code
 * ChileRolUnicoNacional.validate("12.345.678-5"); // Optional.empty
 * ChileRolUnicoNacional.parse("12.345.678-5").value(); // "123456785"
 * }</pre>
 */
public final class ChileRolUnicoNacional implements Comparable<ChileRolUnicoNacional> {
    private final String value;

    private ChileRolUnicoNacional(String value) {
        this.value = value;
    }

    /**
     * Validates a Unique National Role (RUN) (Chile). The value is first reduced to
     * its {@link #compact(String)} form; the rules then run in order and the first one broken is
     * returned. The errors this identifier can report, in that order:
     *
     * <ul>
     *   <li>{@link ErrorKind#CHARACTERS}: a character outside the identifier's alphabet, such as a letter where only digits belong, a lower-case letter, or a symbol.</li>
     *   <li>{@link ErrorKind#LENGTH}: too few or too many characters once separators are removed.</li>
     *   <li>{@link ErrorKind#CHECKSUM}: the check digit or check letter does not match the rest of the number, which usually means a typing mistake.</li>
     * </ul>
     *
     * @param value the identifier as typed or stored, with or without separators
     * @return empty when every rule passes, otherwise the first rule broken. A passing value is
     *     well formed; it is not proof that the identifier was issued.
     * @throws NullPointerException if {@code value} is null
     */
    public static Optional<ErrorKind> validate(String value) {
        Objects.requireNonNull(value, "value");
        // Separators are removed first, then the identifier's own rules run on what remains.
        return Optional.ofNullable(validateCompact(compactUnchecked(value)));
    }

    /**
     * True when {@link #validate(String)} accepts the identifier.
     *
     * @param value the identifier as typed or stored
     * @return whether the identifier is well formed
     * @throws NullPointerException if {@code value} is null
     */
    public static boolean isValid(String value) {
        return validate(value).isEmpty();
    }

    /**
     * The identifier with its separators (space, dot, dash, slash) removed; nothing else is
     * touched.
     *
     * <p>{@link #validate(String)} calls this first, and {@link ChileRolUnicoNacional} stores its result. It
     * never fails on a string: validation, not normalization, decides whether a value is
     * acceptable. Applying it twice gives the same result as applying it once.
     *
     * @param value the identifier as typed or stored
     * @return the compact form
     * @throws NullPointerException if {@code value} is null
     */
    public static String compact(String value) {
        Objects.requireNonNull(value, "value");
        return compactUnchecked(value);
    }

    /**
     * Validates the identifier and keeps its {@link #compact(String)} form.
     *
     * @param value the identifier as typed or stored
     * @return the validated identifier
     * @throws IdentifierException naming the first rule broken
     * @throws NullPointerException if {@code value} is null
     */
    public static ChileRolUnicoNacional parse(String value) {
        Objects.requireNonNull(value, "value");
        String normalized = compactUnchecked(value);
        ErrorKind error = validateCompact(normalized);
        if (error != null) {
            throw new IdentifierException(error);
        }
        return new ChileRolUnicoNacional(normalized);
    }

    /**
     * Like {@link #parse(String)}, but returns an empty {@code Optional} instead of throwing
     * for an invalid value.
     *
     * @param value the identifier as typed or stored
     * @return the validated identifier, or empty
     * @throws NullPointerException if {@code value} is null
     */
    public static Optional<ChileRolUnicoNacional> tryParse(String value) {
        Objects.requireNonNull(value, "value");
        String normalized = compactUnchecked(value);
        return validateCompact(normalized) == null ? Optional.of(new ChileRolUnicoNacional(normalized)) : Optional.empty();
    }

    /**
     * The identifier in its {@link #compact(String)} form.
     *
     * @return the compact form
     */
    public String value() {
        return value;
    }

    /** True when both hold the same compact form. */
    @Override
    public boolean equals(Object other) {
        return other instanceof ChileRolUnicoNacional that && value.equals(that.value);
    }

    @Override
    public int hashCode() {
        return value.hashCode();
    }

    /** Orders by the compact form. */
    @Override
    public int compareTo(ChileRolUnicoNacional other) {
        return value.compareTo(other.value);
    }

    /** The {@link #compact(String)} form, without separators. */
    @Override
    public String toString() {
        return value;
    }

    // -----------------------------------------------------------------------------------------
    // The validator. It receives the compact form and applies the scheme's rules in order,
    // returning the first rule broken, or null when every rule passes. It returns exactly what
    // the Rust crate's validator returns for the same input.

    private static ErrorKind validateCompact(String s) {
        // Character set: every character but the last is a digit (the RUT body), and the last is
        // the check character, a digit or the letter K standing for the value 10.
        boolean shape = !s.isEmpty();
        for (int i = 0; shape && i < s.length() - 1; i++) {
            char c = s.charAt(i);
            shape = c >= '0' && c <= '9';
        }
        if (shape) {
            char c = s.charAt(s.length() - 1);
            shape = (c >= '0' && c <= '9') || c == 'K';
        }
        // Any other character (a lower-case k included) is reported as Characters.
        if (!shape) {
            return ErrorKind.CHARACTERS;
        }
        // The body has one to eight digits, so with the check character the length is 2 to 9.
        if (s.length() < 2 || s.length() > 9) {
            return ErrorKind.LENGTH;
        }
        // Modulo 11 checksum: walk the body from its rightmost digit leftwards with the weights
        // 2 3 4 5 6 7, starting again at 2 after 7 (i % 6 cycles through the six weights).
        int[] body = digitsOf(s.substring(0, s.length() - 1));
        int sum = 0;
        for (int i = 0; i < body.length; i++) {
            sum += body[body.length - 1 - i] * (2 + i % 6);
        }
        // The check value is 11 minus the remainder. Two values do not fit in one digit: 11 (a
        // remainder of 0) is written 0, and 10 is written K; 1 to 9 are written as that digit.
        int n = 11 - sum % 11;
        char expected = n == 11 ? '0' : n == 10 ? 'K' : (char) ('0' + n);
        // The computed character must equal the last character as given, else Checksum.
        return expected == s.charAt(s.length() - 1) ? null : ErrorKind.CHECKSUM;
    }

    /** Separators removed; see {@link #compact(String)}. */
    private static String compactUnchecked(String value) {
        return stripSeparators(value);
    }

    // -----------------------------------------------------------------------------------------
    // Private helpers. Each identifier package carries its own copy of the helpers it uses, so
    // the packages share no code and have no dependencies.

    /** The identifier with its separators (space, dot, dash, slash) removed; nothing else is touched. */
    private static String stripSeparators(String value) {
        StringBuilder out = new StringBuilder(value.length());
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (c != ' ' && c != '.' && c != '-' && c != '/') {
                out.append(c);
            }
        }
        return out.toString();
    }

    /** The value of each character of an all-digit string. */
    private static int[] digitsOf(String s) {
        int[] digits = new int[s.length()];
        for (int i = 0; i < s.length(); i++) {
            digits[i] = s.charAt(i) - '0';
        }
        return digits;
    }
}
