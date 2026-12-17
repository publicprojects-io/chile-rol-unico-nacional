# Spec: Unique National Role (RUN) (Chile) — C

- **Package**: `chile-rol-unico-nacional-with-c`
- **Source**: [`src/chile_rol_unico_nacional.c`](../src/chile_rol_unico_nacional.c)
- **Status**: implemented
- **Twin**: the Rust crate `chile-rol-unico-nacional`, whose spec has the same rules and worked examples
- **Rules source**: Lily Design System `chile-rol-unico-nacional` components and validator; [RUT](https://en.wikipedia.org/wiki/RUT)

This file is the contract for the package and the source of truth. Where the code, the
Doxygen comments, the README or the tests disagree with it, this file wins: fix the other file, or
change this spec on purpose and bring the others, and the Rust twin, into line in the same change.

## Identifier

| | |
|---|---|
| Country | Chile |
| ISO 3166 code | `CL` |
| Identifier | Unique National Role (RUN) |
| Native name | Rol Único Nacional (RUN) |
| Check digit | yes |

Seven or eight digits plus a trailing check character. The check character is computed with a Modulus-11 algorithm: each body digit, read right to left, is multiplied by a repeating weight sequence 2,3,4,5,6,7; the products are summed; the check value is 11 minus the sum's Modulus-11 remainder, where a result of 11 maps to 0 and a result of 10 maps to the letter K.

Where a person finds it: Printed on the Cédula de Identidad national ID card and required to register with FONASA (Fondo Nacional de Salud), Chile's public health-insurance fund, or a private Isapre.

## Format

Seven or eight digits plus a trailing check character. The check character is computed with a Modulus-11 algorithm: each body digit, read right to left, is multiplied by a repeating weight sequence 2,3,4,5,6,7; the products are summed; the check value is 11 minus the sum's Modulus-11 remainder, where a result of 11 maps to 0 and a result of 10 maps to the letter K.

## Normalization

### `size_t chile_rol_unico_nacional_compact(const char *value, char *out, size_t out_size)`

- The identifier with its separators (space, dot, dash, slash) removed; nothing else is touched.
- Total over strings; `NULL` compacts to the empty string; returns the full length and writes at most `out_size` bytes, NUL included.
- Idempotent: `compact(compact(x)) == compact(x)`.

| Input | `compact` |
|---|---|
| `12.345.678-5` | `123456785` |
| `12.345.678-4` | `123456784` |
| `12.345.678-k` | `12345678k` |
| `1-9` | `19` |
| `100008-K` | `100008K` |
| `100002-0` | `1000020` |
| `100008-k` | `100008k` |
| `12.345.678-0` | `123456780` |

## Contract

### `chile_rol_unico_nacional_result chile_rol_unico_nacional_validate(const char *value)`

- Validates the compact form; therefore validating `x` and validating `compact(x)` agree.
- Rules: One to eight digits and a check digit or K: weights 2 to 7 repeating from the right, 11 minus the sum modulo 11 (11 is 0, 10 is K). Upper case K only.
- The rules are tried in this order and the first broken is returned:

1. `CHILE_ROL_UNICO_NACIONAL_CHARACTERS`: a character outside the identifier's alphabet, such as a letter where only digits belong, a lower-case letter, or a symbol.
2. `CHILE_ROL_UNICO_NACIONAL_LENGTH`: too few or too many characters once separators are removed.
3. `CHILE_ROL_UNICO_NACIONAL_CHECKSUM`: the check digit or check letter does not match the rest of the number, which usually means a typing mistake.

- Nothing is repaired: no trimming to length, padding, re-casing or guessing.
- `CHILE_ROL_UNICO_NACIONAL_OK` means well formed, not issued.
- For every string, the result is the same as the Rust crate's `validate`
  (`Ok(())` ↔ `CHILE_ROL_UNICO_NACIONAL_OK`, `Err(Error::K)` ↔ `CHILE_ROL_UNICO_NACIONAL_K`).

- `chile_rol_unico_nacional_validate` returns `CHILE_ROL_UNICO_NACIONAL_OK` (zero) or exactly one of the five error kinds; `NULL` gives `CHILE_ROL_UNICO_NACIONAL_CHARACTERS`.
- `chile_rol_unico_nacional_is_valid(x)` is true exactly when `chile_rol_unico_nacional_validate(x)` is `CHILE_ROL_UNICO_NACIONAL_OK`.
- `chile_rol_unico_nacional_compact(x, out, size)` returns the length of the compact form and, when `out` is not `NULL` and `size` is not zero, writes as much of it as fits followed by a NUL (as `snprintf` does); `out` may be `NULL` (then nothing is written).
- `chile_rol_unico_nacional_parse(x, &v)` returns what `chile_rol_unico_nacional_validate(x)` returns; on `CHILE_ROL_UNICO_NACIONAL_OK`, `v.compact` holds the compact form, otherwise the empty string.
- `chile_rol_unico_nacional_describe(k)` returns the fixed description of `k`, the same text as the Rust crate's `Display`.

### Error kinds

| Kind | Description | Reachable in this package |
|---|---|---|
| `CHILE_ROL_UNICO_NACIONAL_CHARACTERS` | `characters that cannot appear in this identifier` | yes |
| `CHILE_ROL_UNICO_NACIONAL_LENGTH` | `the wrong number of characters` | yes |
| `CHILE_ROL_UNICO_NACIONAL_CHECKSUM` | `the check digit or check letter does not match` | yes |
| `CHILE_ROL_UNICO_NACIONAL_DATE` | `an embedded date that is not a real calendar date` | no |
| `CHILE_ROL_UNICO_NACIONAL_STRUCTURE` | `a structural rule of the scheme is broken` | no |

No error carries any part of the input.

## Worked examples

Each row is asserted by the package's tests, and by the Rust twin's.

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

## Invariants

- Pure: no I/O, no global state, no locale; the same input always gives the same result.
- Total: no string makes validation fail with anything other than an error kind, including empty
  strings, multi-byte characters at any position and strings of any length.
- No runtime dependencies, no code shared with other packages.
- Errors never echo the input.

## Out of scope

- Whether the identifier was issued, is current, or belongs to a particular person.
- Formatting an identifier for display with separators.
- Other identifiers issued by the same authority with a different shape.

## Change workflow

A change to a rule, a signature or an error condition updates, together and in the same change:

1. this file, and the Rust twin's spec;
2. the code in `src/chile_rol_unico_nacional.c`, and the Rust twin's;
3. the Doxygen comments and the README;
4. the tests, including the worked examples table above.

## References

- [RUT](https://en.wikipedia.org/wiki/RUT)
- Lily Design System `chile-rol-unico-nacional-input` and `chile-rol-unico-nacional-view` component documentation.
