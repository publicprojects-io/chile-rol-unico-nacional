# Spec: Unique National Role (RUN) (Chile) — C#

- **Package**: `PublicProjects.ChileRolUnicoNacional`
- **Source**: [`src/PublicProjects.ChileRolUnicoNacional/ChileRolUnicoNacional.cs`](../src/PublicProjects.ChileRolUnicoNacional/ChileRolUnicoNacional.cs)
- **Status**: implemented
- **Twin**: the Rust crate `chile-rol-unico-nacional`, whose spec has the same rules and worked examples
- **Rules source**: Lily Design System `chile-rol-unico-nacional` components and validator; [RUT](https://en.wikipedia.org/wiki/RUT)

This file is the contract for the package and the source of truth. Where the code, the
XML documentation, the README or the tests disagree with it, this file wins: fix the other file, or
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

### `ChileRolUnicoNacional.Compact(string value) : string`

- The identifier with its separators (space, dot, dash, slash) removed; nothing else is touched.
- Total over strings; throws `ArgumentNullException` only for null.
- Idempotent: `Compact(Compact(x)) == Compact(x)`.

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

### `ChileRolUnicoNacional.Validate(string value) : ChileRolUnicoNacionalError?`

- Validates the compact form; therefore validating `x` and validating `compact(x)` agree.
- Rules: One to eight digits and a check digit or K: weights 2 to 7 repeating from the right, 11 minus the sum modulo 11 (11 is 0, 10 is K). Upper case K only.
- The rules are tried in this order and the first broken is returned:

1. `ChileRolUnicoNacionalError.Characters`: a character outside the identifier's alphabet, such as a letter where only digits belong, a lower-case letter, or a symbol.
2. `ChileRolUnicoNacionalError.Length`: too few or too many characters once separators are removed.
3. `ChileRolUnicoNacionalError.Checksum`: the check digit or check letter does not match the rest of the number, which usually means a typing mistake.

- Nothing is repaired: no trimming to length, padding, re-casing or guessing.
- `null` means well formed, not issued.
- For every string, the result is the same as the Rust crate's `validate`
  (`Ok(())` ↔ `null`, `Err(Error::K)` ↔ `ChileRolUnicoNacionalError.K`).

- `ChileRolUnicoNacional.IsValid(x)` is true exactly when `Validate(x)` is null; it is false for null.
- `ChileRolUnicoNacional.Parse(x)` throws `ChileRolUnicoNacionalException` with `Error == e` exactly when `Validate(x) == e`; otherwise it holds `Compact(x)`.
- `ChileRolUnicoNacional.TryParse(x, out id)` returns false exactly when `Parse` would throw.
- `Value` and `ToString()` give the compact form; equality and hashing compare it.
- The constructor is private; `default` holds an empty string and was never validated.

### Error kinds

| Kind | Description | Reachable in this package |
|---|---|---|
| `ChileRolUnicoNacionalError.Characters` | `characters that cannot appear in this identifier` | yes |
| `ChileRolUnicoNacionalError.Length` | `the wrong number of characters` | yes |
| `ChileRolUnicoNacionalError.Checksum` | `the check digit or check letter does not match` | yes |
| `ChileRolUnicoNacionalError.Date` | `an embedded date that is not a real calendar date` | no |
| `ChileRolUnicoNacionalError.Structure` | `a structural rule of the scheme is broken` | no |

No error carries any part of the input.

## Worked examples

Each row is asserted by the package's tests, and by the Rust twin's.

| Input | Result |
|---|---|
| `12.345.678-5` | `null` |
| `12.345.678-4` | `ChileRolUnicoNacionalError.Checksum` |
| `5` | `ChileRolUnicoNacionalError.Length` |
| `12.345.678-k` | `ChileRolUnicoNacionalError.Characters` |
| `1-9` | `null` |
| `100008-K` | `null` |
| `100002-0` | `null` |
| `100008-k` | `ChileRolUnicoNacionalError.Characters` |
| `12.345.678-0` | `ChileRolUnicoNacionalError.Checksum` |
| `§2.345.678-5` | `ChileRolUnicoNacionalError.Characters` |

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
2. the code in `src/PublicProjects.ChileRolUnicoNacional/ChileRolUnicoNacional.cs`, and the Rust twin's;
3. the XML documentation and the README;
4. the tests, including the worked examples table above.

## References

- [RUT](https://en.wikipedia.org/wiki/RUT)
- Lily Design System `chile-rol-unico-nacional-input` and `chile-rol-unico-nacional-view` component documentation.
