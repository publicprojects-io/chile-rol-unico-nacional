/**
 * @file chile_rol_unico_nacional.h
 * @brief Validate the Unique National Role (RUN) of Chile (Rol Único Nacional (RUN)).
 *
 * Seven or eight digits plus a trailing check character. The check character is computed with a
 * Modulus-11 algorithm: each body digit, read right to left, is multiplied by a repeating weight
 * sequence 2,3,4,5,6,7; the products are summed; the check value is 11 minus the sum's Modulus-11
 * remainder, where a result of 11 maps to 0 and a result of 10 maps to the letter K.
 *
 * One to eight digits and a check digit or K: weights 2 to 7 repeating from the right, 11 minus the
 * sum modulo 11 (11 is 0, 10 is K). Upper case K only.
 *
 * The rules are tried in order and the first one broken is reported:
 *
 * - CHILE_ROL_UNICO_NACIONAL_CHARACTERS: a character outside the identifier's alphabet, such as a
 *   letter where only digits belong, a lower-case letter, or a symbol.
 * - CHILE_ROL_UNICO_NACIONAL_LENGTH: too few or too many characters once separators are removed.
 * - CHILE_ROL_UNICO_NACIONAL_CHECKSUM: the check digit or check letter does not match the rest of
 *   the number, which usually means a typing mistake.
 *
 * Nothing is repaired: a value is never trimmed to length, padded, re-cased or guessed. A value
 * that passes is well formed; it does not prove that the identifier was issued.
 *
 * Strings are NUL-terminated and read as bytes (UTF-8), exactly as the Rust crate reads its
 * &str. Every function is total: it returns for any string of any length and any bytes, never
 * reads or writes out of bounds, and keeps no state, so it is safe to call from any thread.
 *
 * This library is the C twin of the Rust crate chile-rol-unico-nacional: same rules, same error
 * kinds, same worked examples. The contract is in spec/index.md.
 */
#ifndef CHILE_ROL_UNICO_NACIONAL_H
#define CHILE_ROL_UNICO_NACIONAL_H

#include <stdbool.h>
#include <stddef.h>

#ifdef __cplusplus
extern "C" {
#endif

/**
 * The result of validation: CHILE_ROL_UNICO_NACIONAL_OK, or why the identifier failed (which rule
 * it broke).
 *
 * The error kinds are the same in every identifier library of this family, and match the Rust
 * crates' Error variants. Describe one with chile_rol_unico_nacional_describe(); the description
 * never contains any part of the input, so it is safe to log.
 */
typedef enum chile_rol_unico_nacional_result {
    /** Every rule passes: the value is well formed. */
    CHILE_ROL_UNICO_NACIONAL_OK = 0,
    /**
     * Characters: Characters that cannot appear in this identifier. For this identifier: a
     * character outside the identifier's alphabet, such as a letter where only digits belong, a
     * lower-case letter, or a symbol.
     */
    CHILE_ROL_UNICO_NACIONAL_CHARACTERS = 1,
    /**
     * Length: The wrong number of characters. For this identifier: too few or too many characters
     * once separators are removed.
     */
    CHILE_ROL_UNICO_NACIONAL_LENGTH = 2,
    /**
     * Checksum: The check digit or check letter does not match. For this identifier: the check
     * digit or check letter does not match the rest of the number, which usually means a typing
     * mistake.
     */
    CHILE_ROL_UNICO_NACIONAL_CHECKSUM = 3,
    /**
     * Date: An embedded date of birth that is not a real calendar date. Never reported by this
     * identifier; it exists so that every identifier package has the same error kinds.
     */
    CHILE_ROL_UNICO_NACIONAL_DATE = 4,
    /**
     * Structure: Another structural rule of the scheme (an unassigned prefix, a reserved block, an
     * impossible serial). Never reported by this identifier; it exists so that every identifier
     * package has the same error kinds.
     */
    CHILE_ROL_UNICO_NACIONAL_STRUCTURE = 5,
} chile_rol_unico_nacional_result;

/**
 * The size of chile_rol_unico_nacional_value::compact: longer than the compact form of any valid
 * value.
 */
#define CHILE_ROL_UNICO_NACIONAL_VALUE_CAPACITY 64

/**
 * A Unique National Role (RUN) (Chile) that has passed chile_rol_unico_nacional_validate(), held in
 * its compact form. Make one with chile_rol_unico_nacional_parse(); two spellings of one identifier
 * give equal compact strings (compare them with strcmp).
 */
typedef struct chile_rol_unico_nacional_value {
    /** The compact form, NUL-terminated. */
    char compact[CHILE_ROL_UNICO_NACIONAL_VALUE_CAPACITY];
} chile_rol_unico_nacional_value;

/**
 * Validates a Unique National Role (RUN) (Chile). The value is first reduced to its compact form
 * (see chile_rol_unico_nacional_compact()); the rules then run in order and the first one broken is
 * returned. A passing value is well formed; it is not proof that the identifier was issued.
 *
 * @param value A NUL-terminated string, read as UTF-8 bytes. NULL is rejected as
 *              CHILE_ROL_UNICO_NACIONAL_CHARACTERS.
 * @return CHILE_ROL_UNICO_NACIONAL_OK when every rule passes, otherwise the kind of the first rule
 *     broken.
 */
chile_rol_unico_nacional_result chile_rol_unico_nacional_validate(const char *value);

/**
 * True when chile_rol_unico_nacional_validate() returns CHILE_ROL_UNICO_NACIONAL_OK.
 *
 * @param value A NUL-terminated string, or NULL (which is not valid).
 */
bool chile_rol_unico_nacional_is_valid(const char *value);

/**
 * As chile_rol_unico_nacional_validate(), for a string given by its bytes and length rather than
 * NUL-terminated, so
 * it may contain NUL bytes (which no identifier allows).
 *
 * @param value  The bytes of the string; NULL is rejected as CHILE_ROL_UNICO_NACIONAL_CHARACTERS.
 * @param length The number of bytes.
 */
chile_rol_unico_nacional_result chile_rol_unico_nacional_validate_n(const char *value, size_t length);

/**
 * True when chile_rol_unico_nacional_validate_n() returns CHILE_ROL_UNICO_NACIONAL_OK.
 *
 * @param value  The bytes of the string, or NULL (which is not valid).
 * @param length The number of bytes.
 */
bool chile_rol_unico_nacional_is_valid_n(const char *value, size_t length);

/**
 * Writes the form that is validated and stored. The identifier with its separators (space, dot,
 * dash, slash) removed; nothing else is touched. It never fails: validation, not normalization,
 * decides whether a value is acceptable. Applying it twice gives the same result as applying it
 * once.
 *
 * It behaves like snprintf: it returns the length of the whole compact form (without the NUL)
 * and, when out_size is not zero, writes as much of it as fits in out_size - 1 bytes followed by
 * a NUL. The result was cut short exactly when the return value is out_size or more; a cut may
 * fall inside a multi-byte character. Nothing is written when out_size is zero.
 *
 * @param value    A NUL-terminated string; NULL compacts to the empty string.
 * @param out      The buffer to write to; may be NULL (nothing is written).
 * @param out_size The size of out in bytes.
 * @return The length of the compact form, which may be more than out_size - 1.
 */
size_t chile_rol_unico_nacional_compact(const char *value, char *out, size_t out_size);

/**
 * As chile_rol_unico_nacional_compact(), for a string given by its bytes and length rather than
 * NUL-terminated. A NUL
 * byte in the value is kept in the compact form like any other non-separator byte, so use the
 * returned length rather than strlen on the result.
 *
 * @param value    The bytes of the string; NULL compacts to the empty string.
 * @param length   The number of bytes.
 * @param out      The buffer to write to; may be NULL (nothing is written).
 * @param out_size The size of out in bytes.
 * @return The length of the compact form, which may be more than out_size - 1.
 */
size_t chile_rol_unico_nacional_compact_n(const char *value, size_t length, char *out, size_t out_size);

/**
 * Validates the value as chile_rol_unico_nacional_validate() does and, when it is valid, keeps its
 * compact form.
 *
 * @param value A NUL-terminated string, or NULL (rejected as CHILE_ROL_UNICO_NACIONAL_CHARACTERS).
 * @param out   Receives the compact form when the result is CHILE_ROL_UNICO_NACIONAL_OK, and the
 *              empty string
 *              otherwise; NULL is rejected as CHILE_ROL_UNICO_NACIONAL_CHARACTERS.
 * @return The same result as chile_rol_unico_nacional_validate().
 */
chile_rol_unico_nacional_result chile_rol_unico_nacional_parse(const char *value, chile_rol_unico_nacional_value *out);

/**
 * A short lower-case description of a result, the same text as the Rust crate's Display for
 * the matching Error (and "valid" for CHILE_ROL_UNICO_NACIONAL_OK). It never contains any part of
 * the input.
 *
 * @param result A chile_rol_unico_nacional_result value.
 * @return A static string; "unknown result" for a value outside the enum.
 */
const char *chile_rol_unico_nacional_describe(chile_rol_unico_nacional_result result);

#ifdef __cplusplus
}
#endif

#endif /* CHILE_ROL_UNICO_NACIONAL_H */
