/**
 * # Unique National Role (RUN) — Chile
 *
 * Validate the Unique National Role (RUN) of Chile (Rol Único Nacional (RUN)).
 *
 * Seven or eight digits plus a trailing check character. The check character is computed with a
 * Modulus-11 algorithm: each body digit, read right to left, is multiplied by a repeating weight
 * sequence 2,3,4,5,6,7; the products are summed; the check value is 11 minus the sum's Modulus-11
 * remainder, where a result of 11 maps to 0 and a result of 10 maps to the letter K.
 *
 * **Where to find it:** Printed on the Cédula de Identidad national ID card and required to
 * register with FONASA (Fondo Nacional de Salud), Chile's public health-insurance fund, or a
 * private Isapre.
 *
 * | | |
 * |---|---|
 * | Country | Chile (Chile), ISO 3166 code `CL` |
 * | Identifier | Unique National Role (RUN) |
 * | Native name | Rol Único Nacional (RUN) |
 * | Check digit | yes, verified by this package |
 *
 * ## Format
 *
 * Seven or eight digits plus a trailing check character. The check character is computed with a
 * Modulus-11 algorithm: each body digit, read right to left, is multiplied by a repeating weight
 * sequence 2,3,4,5,6,7; the products are summed; the check value is 11 minus the sum's Modulus-11
 * remainder, where a result of 11 maps to 0 and a result of 10 maps to the letter K.
 *
 * ## Validation rules
 *
 * One to eight digits and a check digit or K: weights 2 to 7 repeating from the right, 11 minus the
 * sum modulo 11 (11 is 0, 10 is K). Upper case K only.
 *
 * The rules are tried in order and the first one broken is reported:
 *
 * - `"Characters"`: a character outside the identifier's alphabet, such as a letter where only digits belong, a lower-case letter, or a symbol.
 * - `"Length"`: too few or too many characters once separators are removed.
 * - `"Checksum"`: the check digit or check letter does not match the rest of the number, which usually means a typing mistake.
 *
 * Nothing is repaired: a value is never trimmed to length, padded, re-cased or guessed. A value
 * that passes is well formed; it does not prove that the identifier was issued.
 *
 * ## Example
 *
 * ```ts
 * import { validate, ChileRolUnicoNacional } from "@publicprojects/chile-rol-unico-nacional-with-typescript";
 *
 * validate("12.345.678-5"); // { valid: true }
 * ChileRolUnicoNacional.parse("12.345.678-5").value; // "123456785"
 * ```
 *
 * This package is the TypeScript twin of the Rust crate `chile-rol-unico-nacional`: same rules,
 * same error
 * kinds, same worked examples. The contract is in `spec/index.md`.
 *
 * @packageDocumentation
 */

/**
 * The rule an identifier broke. The kinds are the same in every identifier package of this
 * family, and match the Rust crates' `Error` variants.
 *
 * - `"Characters"`: reported for a character outside the identifier's alphabet, such as a letter where only digits belong, a lower-case letter, or a symbol.
 * - `"Length"`: reported for too few or too many characters once separators are removed.
 * - `"Checksum"`: reported for the check digit or check letter does not match the rest of the number, which usually means a typing mistake.
 * - `"Date"`: never reported by this identifier.
 * - `"Structure"`: never reported by this identifier.
 */
export type ErrorKind = "Characters" | "Length" | "Checksum" | "Date" | "Structure";

/**
 * A short lower-case description of each {@link ErrorKind}, the same text as the Rust crate's
 * `Display`. Suitable for a log line or as the basis of a user-facing message; it never contains
 * any part of the input.
 *
 * @example
 * ```ts
 * ERROR_MESSAGES.Checksum; // "the check digit or check letter does not match"
 * ```
 */
export const ERROR_MESSAGES: Readonly<Record<ErrorKind, string>> = Object.freeze({
    Characters: "characters that cannot appear in this identifier",
    Length: "the wrong number of characters",
    Checksum: "the check digit or check letter does not match",
    Date: "an embedded date that is not a real calendar date",
    Structure: "a structural rule of the scheme is broken",
});

/**
 * The result of {@link validate}: valid, or invalid with the first rule broken.
 */
export type ValidationResult =
    | { readonly valid: true }
    | { readonly valid: false; readonly error: ErrorKind };

/**
 * Thrown by {@link ChileRolUnicoNacional.parse} for a value that {@link validate} rejects. Its `kind` names
 * the rule broken and its `message` is {@link ERROR_MESSAGES}`[kind]`; neither contains any
 * part of the input, so it is safe to log.
 *
 * @example
 * ```ts
 * try {
 *     ChileRolUnicoNacional.parse("§2.345.678-5");
 * } catch (error) {
 *     if (error instanceof IdentifierError) error.kind; // "Characters"
 * }
 * ```
 */
export class IdentifierError extends Error {
    /** The rule the value broke. */
    readonly kind: ErrorKind;

    /** @param kind - The rule the value broke. */
    constructor(kind: ErrorKind) {
        super(ERROR_MESSAGES[kind]);
        this.name = "IdentifierError";
        this.kind = kind;
    }
}

/** The one valid result, shared because it carries no data. */
const VALID: ValidationResult = Object.freeze({ valid: true });

/**
 * A value that is not a string is a programming error, not invalid data, so it throws.
 *
 * @throws TypeError when `value` is not a string.
 */
function requireString(value: unknown, name: string): string {
    if (typeof value !== "string") {
        throw new TypeError(`${name}: expected a string, got ${typeof value}`);
    }
    return value;
}

/**
 * Validates a Unique National Role (RUN) (Chile).
 *
 * One to eight digits and a check digit or K: weights 2 to 7 repeating from the right, 11 minus the
 * sum modulo 11 (11 is 0, 10 is K). Upper case K only.
 *
 * The value is first reduced to its {@link compact} form; the rules then run in order and the
 * first one broken is returned. The errors this identifier can report, in that order:
 *
 * - `"Characters"`: a character outside the identifier's alphabet, such as a letter where only digits belong, a lower-case letter, or a symbol.
 * - `"Length"`: too few or too many characters once separators are removed.
 * - `"Checksum"`: the check digit or check letter does not match the rest of the number, which usually means a typing mistake.
 *
 * @param value - The identifier as typed or stored, with or without separators.
 * @returns `{ valid: true }`, or `{ valid: false, error }` naming the first rule broken. A
 *   valid value is well formed; it is not proof that the identifier was issued.
 * @throws TypeError when `value` is not a string.
 *
 * @example
 * ```ts
 * validate("12.345.678-5"); // { valid: true }
 * validate("§2.345.678-5"); // { valid: false, error: "Characters" }
 * ```
 */
export function validate(value: string): ValidationResult {
    // Separators are removed first, then the identifier's own rules run on what remains.
    const error = validateCompact(compactUnchecked(requireString(value, "validate")));
    return error === null ? VALID : Object.freeze({ valid: false, error });
}

/**
 * True when {@link validate} accepts the identifier. Use it where only a yes or no is needed,
 * such as filtering a list; use {@link validate} when the reason matters.
 *
 * @param value - The identifier as typed or stored.
 * @throws TypeError when `value` is not a string.
 *
 * @example
 * ```ts
 * isValid("12.345.678-5"); // true
 * isValid(""); // false
 * ```
 */
export function isValid(value: string): boolean {
    return validateCompact(compactUnchecked(requireString(value, "isValid"))) === null;
}

/**
 * The identifier with its separators (space, dot, dash, slash) removed; nothing else is touched.
 *
 * {@link validate} calls this first, and {@link ChileRolUnicoNacional} stores its result. It never fails on
 * a string: validation, not normalization, decides whether a value is acceptable. Applying it
 * twice gives the same result as applying it once.
 *
 * @param value - The identifier as typed or stored.
 * @throws TypeError when `value` is not a string.
 *
 * @example
 * ```ts
 * compact("12.345.678-5"); // "123456785"
 * ```
 */
export function compact(value: string): string {
    return compactUnchecked(requireString(value, "compact"));
}

/**
 * A Unique National Role (RUN) (Chile) that has passed {@link validate}, held in its
 * {@link compact} form.
 *
 * The constructor is private: the only ways to make one are {@link ChileRolUnicoNacional.parse} and
 * {@link ChileRolUnicoNacional.tryParse}, and both validate first, so holding a `ChileRolUnicoNacional` proves the value
 * is well formed. Two spellings of one identifier give equal values.
 *
 * @example
 * ```ts
 * const id = ChileRolUnicoNacional.parse("12.345.678-5");
 * id.value; // "123456785"
 * String(id); // "123456785"
 * JSON.stringify({ id }); // "{\"id\":\"123456785\"}"
 * ```
 */
export class ChileRolUnicoNacional {
    readonly #value: string;

    private constructor(value: string) {
        this.#value = value;
    }

    /**
     * Validates the identifier and keeps its {@link compact} form.
     *
     * @param value - The identifier as typed or stored.
     * @returns The validated identifier.
     * @throws {@link IdentifierError} naming the first rule broken; see {@link validate}.
     * @throws TypeError when `value` is not a string.
     *
     * @example
     * ```ts
     * ChileRolUnicoNacional.parse("12.345.678-5").value; // "123456785"
     * ```
     */
    static parse(value: string): ChileRolUnicoNacional {
        const normalized = compactUnchecked(requireString(value, "ChileRolUnicoNacional.parse"));
        const error = validateCompact(normalized);
        if (error !== null) throw new IdentifierError(error);
        return new ChileRolUnicoNacional(normalized);
    }

    /**
     * Like {@link ChileRolUnicoNacional.parse}, but returns `undefined` instead of throwing for an invalid
     * value.
     *
     * @param value - The identifier as typed or stored.
     * @throws TypeError when `value` is not a string.
     *
     * @example
     * ```ts
     * ChileRolUnicoNacional.tryParse("§2.345.678-5"); // undefined
     * ```
     */
    static tryParse(value: string): ChileRolUnicoNacional | undefined {
        const normalized = compactUnchecked(requireString(value, "ChileRolUnicoNacional.tryParse"));
        return validateCompact(normalized) === null ? new ChileRolUnicoNacional(normalized) : undefined;
    }

    /** The identifier in its {@link compact} form. */
    get value(): string {
        return this.#value;
    }

    /** True when both hold the same identifier (compared in {@link compact} form). */
    equals(other: unknown): boolean {
        return other instanceof ChileRolUnicoNacional && this.#value === other.#value;
    }

    /** The {@link compact} form, without separators. */
    toString(): string {
        return this.#value;
    }

    /** The {@link compact} form, so `JSON.stringify` writes the identifier as a string. */
    toJSON(): string {
        return this.#value;
    }
}

// ---------------------------------------------------------------------------------------------
// The validator. It receives the compact form and applies the scheme's rules in order,
// returning the first rule broken, or null when every rule passes. It returns exactly what the
// Rust crate's validator returns for the same input.

function validateCompact(s: string): ErrorKind | null {
    // Character set: every character but the last is a digit (the RUT body), and the last is
    // the check character, a digit or the letter K standing for the value 10.
    const last = s.slice(-1);
    const shape = s.length > 0 && /^[0-9]*$/.test(s.slice(0, -1)) && /^[0-9K]$/.test(last);
    // Any other character (a lower-case k included) is reported as Characters.
    if (!shape) return "Characters";
    // The body has one to eight digits, so with the check character the length is 2 to 9.
    if (s.length < 2 || s.length > 9) return "Length";
    // Modulo 11 checksum: walk the body from its rightmost digit leftwards with the weights
    // 2 3 4 5 6 7, starting again at 2 after 7 (i % 6 cycles through the six weights).
    const body = digitsOf(s.slice(0, -1)).reverse();
    let sum = 0;
    body.forEach((n, i) => {
        sum += n * (2 + (i % 6));
    });
    // The check value is 11 minus the remainder. Two values do not fit in one digit: 11 (a
    // remainder of 0) is written 0, and 10 is written K; 1 to 9 are written as that digit.
    const n = 11 - (sum % 11);
    const expected = n === 11 ? "0" : n === 10 ? "K" : String(n);
    // The computed character must equal the last character as given, else Checksum.
    return expected === last ? null : "Checksum";
}

/** Separators removed; see the exported `compact`. */
function compactUnchecked(value: string): string {
    return stripSeparators(value);
}

// ---------------------------------------------------------------------------------------------
// Private helpers. Each identifier package carries its own copy of the helpers it uses, so the
// packages share no code and have no runtime dependencies.

/** The identifier with its separators (space, dot, dash, slash) removed; nothing else is touched. */
function stripSeparators(value: string): string {
    return value.replace(/[ .\-/]/g, "");
}

/** The value of each character of an all-digit string. */
function digitsOf(s: string): number[] {
    return Array.from(s, (c) => c.charCodeAt(0) - 48);
}
