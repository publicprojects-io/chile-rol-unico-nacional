import { describe, expect, test } from "vitest";

import { compact, ERROR_MESSAGES, IdentifierError, isValid, validate, ChileRolUnicoNacional, type ValidationResult } from "../src/index.js";

/** Every worked example in spec/index.md, with its documented result. */
const WORKED: ReadonlyArray<readonly [string, ValidationResult]> = [
    ["12.345.678-5", { valid: true }],
    ["12.345.678-4", { valid: false, error: "Checksum" }],
    ["5", { valid: false, error: "Length" }],
    ["12.345.678-k", { valid: false, error: "Characters" }],
    ["1-9", { valid: true }],
    ["100008-K", { valid: true }],
    ["100002-0", { valid: true }],
    ["100008-k", { valid: false, error: "Characters" }],
    ["12.345.678-0", { valid: false, error: "Checksum" }],
    ["§2.345.678-5", { valid: false, error: "Characters" }],
];

describe("@publicprojects/chile-rol-unico-nacional-with-typescript", () => {
    test("the documented example is valid, and every constructor agrees with validate", () => {
        expect(validate("12.345.678-5")).toEqual({ valid: true });
        expect(isValid("12.345.678-5")).toBe(true);
        const id = ChileRolUnicoNacional.parse("12.345.678-5");
        expect(id.value).toBe(compact("12.345.678-5"));
        expect(id.value).toBe("123456785");
        expect(String(id)).toBe(id.value);
        expect(JSON.parse(JSON.stringify(id))).toBe(id.value);
        expect(ChileRolUnicoNacional.tryParse("12.345.678-5")?.equals(id)).toBe(true);
        expect(id.equals(id)).toBe(true);
        expect(id.equals(ChileRolUnicoNacional.parse(compact("12.345.678-5")))).toBe(true);
        expect(id.equals(null)).toBe(false);
        expect(id.equals(undefined)).toBe(false);
        expect(id.equals(id.value)).toBe(false);
        expect(id.equals({})).toBe(false);
    });

    test.each(WORKED)("worked example %j", (value, expected) => {
        expect(validate(value)).toEqual(expected);
        expect(isValid(value)).toBe(expected.valid);
        if (expected.valid) {
            expect(ChileRolUnicoNacional.parse(value).value).toBe(compact(value));
        } else {
            expect(() => ChileRolUnicoNacional.parse(value)).toThrow(IdentifierError);
            try {
                ChileRolUnicoNacional.parse(value);
            } catch (error) {
                expect((error as IdentifierError).kind).toBe(expected.error);
            }
            expect(ChileRolUnicoNacional.tryParse(value)).toBeUndefined();
        }
    });

    test("compact is idempotent, and validating a value or its compact form agrees", () => {
        for (const [value] of WORKED) {
            const once = compact(value);
            expect(compact(once)).toBe(once);
            expect(validate(once)).toEqual(validate(value));
        }
    });

    test("validation is total: no string throws", () => {
        const example = [..."12.345.678-5"];
        for (let i = 0; i < example.length; i++) {
            for (const replacement of ["é", "€", "𝟘", "\u0000", "a", "Z", "-", " "]) {
                const chars = [...example];
                chars[i] = replacement;
                expect(() => validate(chars.join(""))).not.toThrow();
                expect(() => compact(chars.join(""))).not.toThrow();
            }
        }
        for (let i = 0; i + 1 < example.length; i++) {
            for (const replacement of ["é", "ß", "Ñ"]) {
                const chars = [...example];
                chars.splice(i, 2, replacement);
                expect(() => validate(chars.join(""))).not.toThrow();
            }
        }
        for (let n = 0; n < 40; n++) {
            for (const c of ["0", "9", "A", "é", "€", "§"]) {
                expect(() => validate(c.repeat(n))).not.toThrow();
            }
        }
        expect(() => validate("\ud800" + "12.345.678-5")).not.toThrow();
    });

    test("errors name the rule and never echo the input", () => {
        const result = validate("§2.345.678-5");
        expect(result).toEqual({ valid: false, error: "Characters" });
        expect(() => ChileRolUnicoNacional.parse("§2.345.678-5")).toThrow(IdentifierError);
        try {
            ChileRolUnicoNacional.parse("§2.345.678-5");
        } catch (error) {
            expect(error).toBeInstanceOf(IdentifierError);
            expect((error as IdentifierError).kind).toBe("Characters");
            expect((error as IdentifierError).message).toBe(ERROR_MESSAGES.Characters);
            expect((error as IdentifierError).message).not.toContain("§");
        }
        expect(ChileRolUnicoNacional.tryParse("§2.345.678-5")).toBeUndefined();
        expect(ERROR_MESSAGES.Checksum).toBe("the check digit or check letter does not match");
        expect(Object.isFrozen(ERROR_MESSAGES)).toBe(true);
    });

    test("a value that is not a string is a programming error", () => {
        expect(() => validate(42 as unknown as string)).toThrow(/^validate:/);
        expect(() => isValid(42 as unknown as string)).toThrow(/^isValid:/);
        expect(() => compact(null as unknown as string)).toThrow(/^compact:/);
        expect(() => ChileRolUnicoNacional.parse(undefined as unknown as string)).toThrow(/^ChileRolUnicoNacional\.parse:/);
        expect(() => ChileRolUnicoNacional.tryParse(undefined as unknown as string)).toThrow(/^ChileRolUnicoNacional\.tryParse:/);
    });
});

describe("@publicprojects/chile-rol-unico-nacional-with-typescript: scheme-specific cases", () => {
    test("checks short body and k or zero check", () => {
        expect(validate("1-9")).toEqual({ valid: true });
        expect(validate("100008-K")).toEqual({ valid: true });
        expect(validate("100002-0")).toEqual({ valid: true });
        expect(validate("100008-k")).toEqual({ valid: false, error: "Characters" });
        expect(validate("12.345.678-0")).toEqual({ valid: false, error: "Checksum" });
    });
});
