# chile-rol-unico-nacional-with-c

Validate the **Unique National Role (RUN)** of **Chile** — Rol Único Nacional (RUN) (Chile) — in C.

- No runtime dependencies.
- One function to check a value, one type to carry a checked value.
- Every error names the rule that failed.
- Rules and worked examples are written down in a [specification](spec/index.md).
- The C twin of the Rust crate [`chile-rol-unico-nacional`](https://github.com/publicprojects-io/chile-rol-unico-nacional/tree/main/implementations/rust): same rules, same results.

## Introduction

Seven or eight digits plus a trailing check character. The check character is computed with a Modulus-11 algorithm: each body digit, read right to left, is multiplied by a repeating weight sequence 2,3,4,5,6,7; the products are summed; the check value is 11 minus the sum's Modulus-11 remainder, where a result of 11 maps to 0 and a result of 10 maps to the letter K.

**Where to find it:** Printed on the Cédula de Identidad national ID card and required to register with FONASA (Fondo Nacional de Salud), Chile's public health-insurance fund, or a private Isapre.

| | |
|---|---|
| Country | Chile, ISO 3166 code `CL` |
| Identifier | Unique National Role (RUN) |
| Native name | Rol Único Nacional (RUN) |
| Check digit | yes, verified by this package |

People mistype identifiers. A check digit, where the scheme has one, catches most single-digit
mistakes and swapped neighbours; format and date rules catch much of the rest. Validating at
the point of entry turns a silent data-quality problem into an immediate, specific message.

Validation is not verification. A valid value is well formed; only the issuing authority can say
whether it was issued, and to whom.

## Installation

Copy `include/chile_rol_unico_nacional.h` and `src/chile_rol_unico_nacional.c` into your project, or build the static library:

```sh
make            # build/libchile_rol_unico_nacional.a
make test       # unit tests, worked examples, README examples, and a sanitizer run
```

or with CMake:

```sh
cmake -S . -B build/cmake && cmake --build build/cmake && ctest --test-dir build/cmake
```

The library needs a C11 compiler and nothing else: no allocation in the common case, no global state, no locale. Include it as `#include "chile_rol_unico_nacional.h"`.

## Quick start

```c
#include "chile_rol_unico_nacional.h"

/* A well-formed value passes. */
chile_rol_unico_nacional_validate("12.345.678-5"); /* CHILE_ROL_UNICO_NACIONAL_OK */
chile_rol_unico_nacional_is_valid("12.345.678-5"); /* true */

/* A malformed value fails with the rule it broke. */
chile_rol_unico_nacional_validate("§2.345.678-5"); /* CHILE_ROL_UNICO_NACIONAL_CHARACTERS */
```

## Tutorial

### 1. Validate what the user typed

```c
#include <assert.h>
#include "chile_rol_unico_nacional.h"

void example_validate(void) {
    const char *typed = "12.345.678-5";
    if (chile_rol_unico_nacional_validate(typed) == CHILE_ROL_UNICO_NACIONAL_OK) {
        /* Accept the value. */
    }
    assert(chile_rol_unico_nacional_is_valid(typed));
}
```

### 2. Tell the user what is wrong

```c
#include <assert.h>
#include <string.h>
#include "chile_rol_unico_nacional.h"

static const char *message(chile_rol_unico_nacional_result result) {
    switch (result) {
    case CHILE_ROL_UNICO_NACIONAL_OK:
        return "";
    case CHILE_ROL_UNICO_NACIONAL_CHARACTERS:
        return "This number contains characters that are not allowed.";
    case CHILE_ROL_UNICO_NACIONAL_LENGTH:
        return "This number has the wrong number of characters.";
    case CHILE_ROL_UNICO_NACIONAL_CHECKSUM:
        return "This number looks mistyped: its check digit does not match.";
    case CHILE_ROL_UNICO_NACIONAL_DATE:
        return "The date of birth in this number is not a real date.";
    case CHILE_ROL_UNICO_NACIONAL_STRUCTURE:
        return "This number does not follow the issuing rules.";
    }
    return "This number is not valid.";
}

void example_message(void) {
    assert(strcmp(message(chile_rol_unico_nacional_validate("§2.345.678-5")), "This number contains characters that are not allowed.") == 0);
}
```

### 3. Keep the validated value

```c
#include <assert.h>
#include <string.h>
#include "chile_rol_unico_nacional.h"

void example_parse(void) {
    chile_rol_unico_nacional_value id;
    if (chile_rol_unico_nacional_parse("12.345.678-5", &id) == CHILE_ROL_UNICO_NACIONAL_OK) {
        /* id.compact holds the compact form, ready to store. */
        assert(strcmp(id.compact, "123456785") == 0);
    }
}
```

### 4. Normalize before storing

```c
#include <assert.h>
#include <string.h>
#include "chile_rol_unico_nacional.h"

void example_compact(void) {
    char out[64];
    /* Returns the length the compact form needs, like snprintf. */
    size_t needed = chile_rol_unico_nacional_compact("12.345.678-5", out, sizeof out);
    assert(needed < sizeof out);
    assert(strcmp(out, "123456785") == 0);
}
```

### 5. Check many values at once

```c
#include <assert.h>
#include "chile_rol_unico_nacional.h"

void example_many(void) {
    const char *inputs[] = {"12.345.678-5", "§2.345.678-5", ""};
    size_t accepted = 0;
    size_t problems = 0;
    for (size_t i = 0; i < sizeof inputs / sizeof inputs[0]; i++) {
        if (chile_rol_unico_nacional_is_valid(inputs[i])) {
            accepted++;
        } else {
            problems++;
        }
    }
    assert(accepted == 1 && problems == 2);
}
```

### 6. Describe an invalid value

```c
#include <assert.h>
#include <string.h>
#include "chile_rol_unico_nacional.h"

void example_describe(void) {
    chile_rol_unico_nacional_result result = chile_rol_unico_nacional_validate("§2.345.678-5");
    assert(result == CHILE_ROL_UNICO_NACIONAL_CHARACTERS);
    /* The description names the rule; it never contains any part of the input. */
    assert(strcmp(chile_rol_unico_nacional_describe(result), "characters that cannot appear in this identifier") == 0);
}
```

## Examples

Every row below is a test in this package.

| Input | Result |
|---|---|
| `12.345.678-5` | `CHILE_ROL_UNICO_NACIONAL_OK` |
| `12.345.678-4` | `CHILE_ROL_UNICO_NACIONAL_CHECKSUM` |
| `5` | `CHILE_ROL_UNICO_NACIONAL_LENGTH` |
| `12.345.678-k` | `CHILE_ROL_UNICO_NACIONAL_CHARACTERS` |
| `1-9` | `CHILE_ROL_UNICO_NACIONAL_OK` |
| `100008-K` | `CHILE_ROL_UNICO_NACIONAL_OK` |
| `100002-0` | `CHILE_ROL_UNICO_NACIONAL_OK` |
| `100008-k` | `CHILE_ROL_UNICO_NACIONAL_CHARACTERS` |
| `12.345.678-0` | `CHILE_ROL_UNICO_NACIONAL_CHECKSUM` |
| `§2.345.678-5` | `CHILE_ROL_UNICO_NACIONAL_CHARACTERS` |

## Format

Seven or eight digits plus a trailing check character. The check character is computed with a Modulus-11 algorithm: each body digit, read right to left, is multiplied by a repeating weight sequence 2,3,4,5,6,7; the products are summed; the check value is 11 minus the sum's Modulus-11 remainder, where a result of 11 maps to 0 and a result of 10 maps to the letter K.

## Validation rules

One to eight digits and a check digit or K: weights 2 to 7 repeating from the right, 11 minus the sum modulo 11 (11 is 0, 10 is K). Upper case K only.

The rules run in order, and the first one broken is reported:

| Kind | Meaning for this identifier | Example input |
|---|---|---|
| `CHILE_ROL_UNICO_NACIONAL_CHARACTERS` | a character outside the identifier's alphabet, such as a letter where only digits belong, a lower-case letter, or a symbol | `12.345.678-k` |
| `CHILE_ROL_UNICO_NACIONAL_LENGTH` | too few or too many characters once separators are removed | `5` |
| `CHILE_ROL_UNICO_NACIONAL_CHECKSUM` | the check digit or check letter does not match the rest of the number, which usually means a typing mistake | `12.345.678-4` |

Nothing is repaired: a value is never trimmed, padded, re-cased or guessed. A value that breaks a
rule is reported, so the person who typed it can correct it.

## API

| Item | Purpose |
|---|---|
| `chile_rol_unico_nacional_result chile_rol_unico_nacional_validate(const char *value)` | Check a value: `CHILE_ROL_UNICO_NACIONAL_OK`, or the kind of the first rule it broke. |
| `bool chile_rol_unico_nacional_is_valid(const char *value)` | Check a value when only yes or no matters. |
| `size_t chile_rol_unico_nacional_compact(const char *value, char *out, size_t out_size)` | Write the normalized form that is validated and stored; returns the length it needs, like `snprintf`. |
| `chile_rol_unico_nacional_validate_n`, `chile_rol_unico_nacional_is_valid_n`, `chile_rol_unico_nacional_compact_n` | The same, for a string given by pointer and length (which may hold NUL bytes). |
| `chile_rol_unico_nacional_result chile_rol_unico_nacional_parse(const char *value, chile_rol_unico_nacional_value *out)` | Validate and keep the compact form in a `chile_rol_unico_nacional_value`. |
| `const char *chile_rol_unico_nacional_describe(chile_rol_unico_nacional_result result)` | A short description of the rule, which never contains any part of the input. |
| `chile_rol_unico_nacional_result` | `CHILE_ROL_UNICO_NACIONAL_OK` (0), `CHILE_ROL_UNICO_NACIONAL_CHARACTERS`, `CHILE_ROL_UNICO_NACIONAL_LENGTH`, `CHILE_ROL_UNICO_NACIONAL_CHECKSUM`, `CHILE_ROL_UNICO_NACIONAL_DATE`, `CHILE_ROL_UNICO_NACIONAL_STRUCTURE`. |

Every function is total over NUL-terminated strings, of any length and any bytes, and never reads or writes out of bounds. A `NULL` value is rejected as `CHILE_ROL_UNICO_NACIONAL_CHARACTERS` (and compacts to the empty string). Every public symbol starts with `chile_rol_unico_nacional_` or `CHILE_ROL_UNICO_NACIONAL_`, so this library links together with the other libraries of its family. Full documentation is in the Doxygen comments of `include/chile_rol_unico_nacional.h`.

## Design

- **Specification first.** [spec/index.md](spec/index.md) is the contract. A change to a rule
  changes the spec, the code, the Doxygen comments and the tests together.
- **Report, never repair.** Invalid input is reported, not corrected.
- **Total.** Validation returns for every string, including empty strings and any Unicode. A
  test feeds it multi-byte characters at every position.
- **Standalone.** No runtime dependencies, and no code shared with the other identifier
  packages in its family: it carries its own copy of every helper it uses.
- **Strict.** Built with `-std=c11 -Wall -Wextra -Wpedantic -Werror -Wconversion -Wsign-conversion`, and tested under AddressSanitizer and UndefinedBehaviorSanitizer; byte-level ASCII tests, as the Rust crate's.
- **No allocation in the common case.** The compact form is built in a 256-byte stack buffer; only a compact form longer than that (far beyond any identifier) is built on the heap, so even a very long string gets exactly the Rust crate's answer.
- **Same as Rust.** Results match the Rust crate `chile-rol-unico-nacional` for every input.

## Privacy and security

A national identifier is personal data, and in many countries a sensitive one. Validate it where
it is entered; store it only where it is needed; keep it out of logs, URLs, analytics and error
messages. This package never logs, stores or transmits anything, and its errors carry no part
of the input.

## Limitations

- A valid value is well formed, not necessarily issued, current or belonging to the person who
  presents it. Only the issuing authority can confirm that.
- Only published rules are applied. The check digit is verified.
- Rules follow the scheme as documented in the references below; issuing practice can change.

## Development

```sh
make test    # unit tests, worked examples, README examples, sanitizer run
make clean
```

## References

- [RUT](https://en.wikipedia.org/wiki/RUT)
- [Specification](spec/index.md)
- Lily Design System `chile-rol-unico-nacional-input` and `chile-rol-unico-nacional-view` components, whose documented format
  and validator this package follows.

## License

MIT, Apache-2.0, BSD-3-Clause, GPL-2.0-only, GPL-3.0-only, OGL-UK-3.0, CC-BY-SA-4.0; see [LICENSE.md](LICENSE.md).
