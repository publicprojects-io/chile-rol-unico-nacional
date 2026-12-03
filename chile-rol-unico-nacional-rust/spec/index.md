# Spec: Unique National Role (RUN) (Chile)

- **Crate**: `chile-rol-unico-nacional`
- **Module**: [`src/lib.rs`](../src/lib.rs)
- **Status**: implemented
- **Rules source**: Lily Design System `chile-rol-unico-nacional` components and validator; [RUT](https://en.wikipedia.org/wiki/RUT)

This file is the contract for the crate and the source of truth. Where the code, the rustdoc,
the README or the tests disagree with it, this file wins: fix the other file, or change this
spec on purpose and bring the others into line in the same change.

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

### `compact(value: &str) -> String`

- The identifier with its separators (space, dot, dash, slash) removed; nothing else is touched.
- Total: returns for every input and never panics.
- Idempotent: `compact(&compact(x)) == compact(x)`.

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

### `validate(value: &str) -> Result<(), Error>`

- Validates `compact(value)`; therefore `validate(x) == validate(&compact(x))`.
- Rules: One to eight digits and a check digit or K: weights 2 to 7 repeating from the right, 11 minus the sum modulo 11 (11 is 0, 10 is K). Upper case K only.
- The rules are tried in this order and the first broken is returned:

1. `Characters`: a character outside the identifier's alphabet, such as a letter where only digits belong, a lower-case letter, or a symbol.
2. `Length`: too few or too many characters once separators are removed.
3. `Checksum`: the check digit or check letter does not match the rest of the number, which usually means a typing mistake.

- Nothing is repaired: no trimming to length, padding, re-casing or guessing.
- `Ok(())` means well formed, not issued.

### `is_valid(value: &str) -> bool`

- `is_valid(x) == validate(x).is_ok()`.

### `ChileRolUnicoNacional`

- `ChileRolUnicoNacional::parse(x)` is `Err(e)` iff `validate(x) == Err(e)`, and otherwise holds `compact(x)`.
- `FromStr` and `TryFrom<&str>` behave exactly as `parse`.
- `as_str`, `into_string`, `Display` and `AsRef<str>` give the compact form.
- `Eq`, `Ord` and `Hash` compare the compact form.

### `Error`

| Variant | Display text | Reachable in this crate |
|---|---|---|
| `Characters` | `characters that cannot appear in this identifier` | yes |
| `Length` | `the wrong number of characters` | yes |
| `Checksum` | `the check digit or check letter does not match` | yes |
| `Date` | `an embedded date that is not a real calendar date` | no |
| `Structure` | `a structural rule of the scheme is broken` | no |

An `Error` carries no part of the input.

## Worked examples

Each row is asserted by the crate's tests.

| Input | `validate` |
|---|---|
| `12.345.678-5` | `Ok(())` |
| `12.345.678-4` | `Err(Error::Checksum)` |
| `5` | `Err(Error::Length)` |
| `12.345.678-k` | `Err(Error::Characters)` |
| `1-9` | `Ok(())` |
| `100008-K` | `Ok(())` |
| `100002-0` | `Ok(())` |
| `100008-k` | `Err(Error::Characters)` |
| `12.345.678-0` | `Err(Error::Checksum)` |
| `§2.345.678-5` | `Err(Error::Characters)` |

## Invariants

- Pure: no I/O, no global state, no locale; the same input always gives the same result.
- Total: no input panics, including empty strings, multi-byte characters at any position and
  strings of any length.
- No `unsafe`, no dependencies, no code shared with other crates.
- Errors never echo the input.

## Out of scope

- Whether the identifier was issued, is current, or belongs to a particular person.
- Formatting an identifier for display with separators.
- Other identifiers issued by the same authority with a different shape.

## Change workflow

A change to a rule, a signature or an error condition updates, together and in the same change:

1. this file;
2. the code in `src/lib.rs`;
3. the rustdoc and the README;
4. the tests, including the worked examples table above.

## References

- [RUT](https://en.wikipedia.org/wiki/RUT)
- Lily Design System `chile-rol-unico-nacional-input` and `chile-rol-unico-nacional-view` component documentation.
