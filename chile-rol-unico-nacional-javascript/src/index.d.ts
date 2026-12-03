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
 * ```js
 * import { validate, ChileRolUnicoNacional } from "@publicprojects/chile-rol-unico-nacional-with-javascript";
 *
 * validate("12.345.678-5"); // { valid: true }
 * ChileRolUnicoNacional.parse("12.345.678-5").value; // "123456785"
 * ```
 *
 * This package is the JavaScript twin of the Rust crate `chile-rol-unico-nacional`: same rules,
 * same error
 * kinds, same worked examples. The contract is in `spec/index.md`.
 *
 * @packageDocumentation
 */

/**
 * The rule an identifier broke. The kinds are the same in every identifier package of this
 * family, and match the Rust crates' `Error` variants.
 */
export type ErrorKind = "Characters" | "Length" | "Checksum" | "Date" | "Structure";

/** The result of {@link validate}: valid, or invalid with the first rule broken. */
export type ValidationResult =
    | { readonly valid: true }
    | { readonly valid: false; readonly error: ErrorKind };

/**
 * A short lower-case description of each {@link ErrorKind}, the same text as the Rust crate's
 * `Display`. It never contains any part of the input.
 */
export declare const ERROR_MESSAGES: {
    readonly Characters: "characters that cannot appear in this identifier";
    readonly Length: "the wrong number of characters";
    readonly Checksum: "the check digit or check letter does not match";
    readonly Date: "an embedded date that is not a real calendar date";
    readonly Structure: "a structural rule of the scheme is broken";
};

/**
 * Thrown by {@link ChileRolUnicoNacional.parse} for a value that {@link validate} rejects. Its `kind` names
 * the rule broken and its `message` is {@link ERROR_MESSAGES}`[kind]`; neither contains any
 * part of the input, so it is safe to log.
 */
export declare class IdentifierError extends Error {
    /** The rule the value broke. */
    readonly kind: ErrorKind;
    /** @param kind - The rule the value broke. */
    constructor(kind: ErrorKind);
}

/**
 * Validates a Unique National Role (RUN) (Chile): `{ valid: true }`, or
 * `{ valid: false, error }` naming the first rule broken.
 *
 * @param value - The identifier as typed or stored, with or without separators.
 * @throws TypeError when `value` is not a string.
 *
 * @example
 * ```ts
 * validate("12.345.678-5"); // { valid: true }
 * validate("§2.345.678-5"); // { valid: false, error: "Characters" }
 * ```
 */
export declare function validate(value: string): ValidationResult;

/**
 * True when {@link validate} accepts the identifier.
 *
 * @param value - The identifier as typed or stored.
 * @throws TypeError when `value` is not a string.
 */
export declare function isValid(value: string): boolean;

/**
 * The identifier with its separators (space, dot, dash, slash) removed; nothing else is touched.
 *
 * @param value - The identifier as typed or stored.
 * @throws TypeError when `value` is not a string.
 *
 * @example
 * ```ts
 * compact("12.345.678-5"); // "123456785"
 * ```
 */
export declare function compact(value: string): string;

/**
 * A Unique National Role (RUN) (Chile) that has passed {@link validate}, held in its
 * {@link compact} form. Make one with {@link ChileRolUnicoNacional.parse} or {@link ChileRolUnicoNacional.tryParse}.
 */
export declare class ChileRolUnicoNacional {
    #private;
    private constructor();
    /**
     * Validates the identifier and keeps its {@link compact} form.
     *
     * @throws {@link IdentifierError} naming the first rule broken.
     * @throws TypeError when `value` is not a string.
     */
    static parse(value: string): ChileRolUnicoNacional;
    /**
     * Like {@link ChileRolUnicoNacional.parse}, but returns `undefined` instead of throwing for an
     * invalid value.
     *
     * @throws TypeError when `value` is not a string.
     */
    static tryParse(value: string): ChileRolUnicoNacional | undefined;
    /** The identifier in its {@link compact} form. */
    get value(): string;
    /** True when both hold the same identifier (compared in {@link compact} form). */
    equals(other: unknown): boolean;
    /** The {@link compact} form, without separators. */
    toString(): string;
    /** The {@link compact} form, so `JSON.stringify` writes the identifier as a string. */
    toJSON(): string;
}
