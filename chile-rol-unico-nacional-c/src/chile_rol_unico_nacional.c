/*
 * chile_rol_unico_nacional.c: the Unique National Role (RUN) (Chile) validator.
 *
 * The C twin of the Rust crate chile-rol-unico-nacional; the public API is documented in
 * include/chile_rol_unico_nacional.h and
 * the contract in spec/index.md. Every helper here is static: the only visible symbols are the
 * chile_rol_unico_nacional_ functions declared in the header.
 */
#include "chile_rol_unico_nacional.h"

#include <stdint.h>
#include <stdlib.h>
#include <string.h>

/* The size of the stack buffer validation compacts into. A longer compact form (far longer
 * than any identifier) is built on the heap, so that the answer is the Rust crate's for every
 * input, however long. */
#define COMPACT_STACK_BUFFER 256

/* ---------------------------------------------------------------------------------------------
 * Private helpers. Each identifier library carries its own copy of the helpers it uses, so the
 * libraries share no code and have no dependencies. */

/* Writes byte c at position at of a compact form being built in out (out_size bytes), when it
 * fits with room left for the terminating NUL; otherwise does nothing. Every compact function
 * writes through emit, so a short buffer is never overrun, and returns the full length. */
static void emit(char *out, size_t out_size, size_t at, char c) {
    if (out != NULL && at + 1 < out_size) {
        out[at] = c;
    }
}

/* The identifier (length bytes) with its separators (space, dot, dash, slash) removed; nothing
 * else is touched. Writes what fits into out (see emit) and returns the full length. */
static size_t strip_separators(const char *value, size_t length, char *out, size_t out_size) {
    size_t len = 0;
    for (size_t i = 0; i < length; i++) {
        char c = value[i];
        if (c != ' ' && c != '.' && c != '-' && c != '/') {
            emit(out, out_size, len++, c);
        }
    }
    return len;
}

/* True when byte c is an ASCII digit. */
static bool is_digit(char c) {
    return c >= '0' && c <= '9';
}

/* ---------------------------------------------------------------------------------------------
 * The compact form, built into a caller's buffer. */

static size_t compact_unchecked(const char *value, size_t length, char *out, size_t out_size);

/* The compact form of value (length bytes) as a NUL-terminated string of *len bytes: in buf
 * (buf_size bytes) when it fits, otherwise in a new heap block that the caller frees. NULL only
 * when that heap allocation fails. */
static char *compact_view(const char *value, size_t length, char *buf, size_t buf_size, size_t *len) {
    size_t n = compact_unchecked(value, length, buf, buf_size);
    *len = n;
    if (n < buf_size) {
        buf[n] = '\0';
        return buf;
    }
    char *heap = malloc(n + 1);
    if (heap == NULL) {
        return NULL;
    }
    (void)compact_unchecked(value, length, heap, n + 1);
    heap[n] = '\0';
    return heap;
}

/* ---------------------------------------------------------------------------------------------
 * The validator. It receives the compact form (s, n bytes; s[n] is NUL) and applies the
 * scheme's rules in order, returning the first rule broken, or CHILE_ROL_UNICO_NACIONAL_OK when
 * every rule passes. It
 * returns exactly what the Rust crate's validator returns for the same input. */

static chile_rol_unico_nacional_result validate_compact(const char *s, size_t n) {
    // Character set: every character but the last is a digit (the RUT body), and the last is
    // the check character, a digit or the letter K standing for the value 10.
    bool shape = n > 0;
    for (size_t i = 0; shape && i + 1 < n; i++) {
        shape = is_digit(s[i]);
    }
    shape = shape && (is_digit(s[n - 1]) || s[n - 1] == 'K');
    // Any other character (a lower-case k included) is reported as Characters.
    if (!shape) {
        return CHILE_ROL_UNICO_NACIONAL_CHARACTERS;
    }
    // The body has one to eight digits, so with the check character the length is 2 to 9.
    if (n < 2 || n > 9) {
        return CHILE_ROL_UNICO_NACIONAL_LENGTH;
    }
    // Modulo 11 checksum: walk the body from its rightmost digit leftwards with the weights
    // 2 3 4 5 6 7, starting again at 2 after 7 (i % 6 cycles through the six weights).
    uint32_t sum = 0;
    for (size_t i = 0; i + 1 < n; i++) {
        uint32_t digit = (uint32_t)(s[n - 2 - i] - '0');
        sum += digit * (2 + (uint32_t)(i % 6));
    }
    // The check value is 11 minus the remainder. Two values do not fit in one digit: 11 (a
    // remainder of 0) is written 0, and 10 is written K; 1 to 9 are written as that digit.
    uint32_t value = 11 - sum % 11;
    char expected;
    if (value == 11) {
        expected = '0';
    } else if (value == 10) {
        expected = 'K';
    } else {
        expected = (char)('0' + value);
    }
    // The computed character must equal the last character as given, else Checksum.
    return expected == s[n - 1] ? CHILE_ROL_UNICO_NACIONAL_OK : CHILE_ROL_UNICO_NACIONAL_CHECKSUM;
}

/* Removes separators; see the public compact function. */
static size_t compact_unchecked(const char *value, size_t length, char *out, size_t out_size) {
    return strip_separators(value, length, out, out_size);
}

/* ---------------------------------------------------------------------------------------------
 * The public API. */

chile_rol_unico_nacional_result chile_rol_unico_nacional_validate(const char *value) {
    if (value == NULL) {
        return CHILE_ROL_UNICO_NACIONAL_CHARACTERS;
    }
    return chile_rol_unico_nacional_validate_n(value, strlen(value));
}

chile_rol_unico_nacional_result chile_rol_unico_nacional_validate_n(const char *value, size_t length) {
    if (value == NULL) {
        return CHILE_ROL_UNICO_NACIONAL_CHARACTERS;
    }
    /* Separators are removed first, then the identifier's own rules run on what remains. */
    char buf[COMPACT_STACK_BUFFER];
    size_t n;
    char *s = compact_view(value, length, buf, sizeof buf, &n);
    if (s == NULL) {
        /* Only a compact form of COMPACT_STACK_BUFFER bytes or more reaches the heap, and no
         * identifier is that long. */
        return CHILE_ROL_UNICO_NACIONAL_LENGTH;
    }
    chile_rol_unico_nacional_result result = validate_compact(s, n);
    if (s != buf) {
        free(s);
    }
    return result;
}

bool chile_rol_unico_nacional_is_valid(const char *value) {
    return chile_rol_unico_nacional_validate(value) == CHILE_ROL_UNICO_NACIONAL_OK;
}

bool chile_rol_unico_nacional_is_valid_n(const char *value, size_t length) {
    return chile_rol_unico_nacional_validate_n(value, length) == CHILE_ROL_UNICO_NACIONAL_OK;
}

size_t chile_rol_unico_nacional_compact(const char *value, char *out, size_t out_size) {
    return chile_rol_unico_nacional_compact_n(value, value == NULL ? 0 : strlen(value), out, out_size);
}

size_t chile_rol_unico_nacional_compact_n(const char *value, size_t length, char *out, size_t out_size) {
    if (out == NULL) {
        out_size = 0;
    }
    size_t n = value == NULL ? 0 : compact_unchecked(value, length, out, out_size);
    if (out_size > 0) {
        out[n < out_size ? n : out_size - 1] = '\0';
    }
    return n;
}

chile_rol_unico_nacional_result chile_rol_unico_nacional_parse(const char *value, chile_rol_unico_nacional_value *out) {
    if (out == NULL) {
        return CHILE_ROL_UNICO_NACIONAL_CHARACTERS;
    }
    out->compact[0] = '\0';
    chile_rol_unico_nacional_result result = chile_rol_unico_nacional_validate(value);
    if (result != CHILE_ROL_UNICO_NACIONAL_OK) {
        return result;
    }
    if (chile_rol_unico_nacional_compact(value, out->compact, sizeof out->compact) >= sizeof out->compact) {
        /* Unreachable: no valid compact form is that long. */
        out->compact[0] = '\0';
        return CHILE_ROL_UNICO_NACIONAL_LENGTH;
    }
    return CHILE_ROL_UNICO_NACIONAL_OK;
}

const char *chile_rol_unico_nacional_describe(chile_rol_unico_nacional_result result) {
    switch (result) {
    case CHILE_ROL_UNICO_NACIONAL_OK:
        return "valid";
    case CHILE_ROL_UNICO_NACIONAL_CHARACTERS:
        return "characters that cannot appear in this identifier";
    case CHILE_ROL_UNICO_NACIONAL_LENGTH:
        return "the wrong number of characters";
    case CHILE_ROL_UNICO_NACIONAL_CHECKSUM:
        return "the check digit or check letter does not match";
    case CHILE_ROL_UNICO_NACIONAL_DATE:
        return "an embedded date that is not a real calendar date";
    case CHILE_ROL_UNICO_NACIONAL_STRUCTURE:
        return "a structural rule of the scheme is broken";
    }
    return "unknown result";
}
