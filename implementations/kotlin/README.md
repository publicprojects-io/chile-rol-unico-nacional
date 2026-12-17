# chile-rol-unico-nacional-with-kotlin

Validate the **Unique National Role (RUN)** of **Chile** — Rol Único Nacional (RUN) (Chile) — in Kotlin.

- No runtime dependencies.
- One function to check a value, one type to carry a checked value.
- Every error names the rule that failed.
- Rules and worked examples are written down in a [specification](spec/index.md).
- The Kotlin twin of the Rust crate [`chile-rol-unico-nacional`](https://github.com/publicprojects-io/chile-rol-unico-nacional/tree/main/implementations/rust): same rules, same results.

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

Gradle (Kotlin DSL):

```kotlin
implementation("io.publicprojects:chile-rol-unico-nacional-with-kotlin:0.1.1")
```

Maven:

```xml
<dependency>
  <groupId>io.publicprojects</groupId>
  <artifactId>chile-rol-unico-nacional-with-kotlin</artifactId>
  <version>0.1.1</version>
</dependency>
```

The package targets the JVM, Java 17 or later, and its only runtime dependency is the Kotlin standard library. Its Kotlin package is `io.publicprojects.chile_rol_unico_nacional`, so it can be used alongside the other identifier packages of this family. It is usable from Java too: the companion functions are `@JvmStatic`.

## Quick start

```kotlin
import io.publicprojects.chile_rol_unico_nacional.ChileRolUnicoNacional

// A well-formed value passes.
ChileRolUnicoNacional.validate("12.345.678-5") // null
ChileRolUnicoNacional.isValid("12.345.678-5") // true

// A malformed value fails with the rule it broke.
ChileRolUnicoNacional.validate("\u00a72.345.678-5") // ErrorKind.CHARACTERS
```

## Tutorial

### 1. Validate what the user typed

```kotlin
import io.publicprojects.chile_rol_unico_nacional.ChileRolUnicoNacional
import io.publicprojects.chile_rol_unico_nacional.ErrorKind
import io.publicprojects.chile_rol_unico_nacional.IdentifierException
import kotlin.test.*

val typed = "12.345.678-5"
if (ChileRolUnicoNacional.validate(typed) == null) {
    // Accept the value.
}
assertTrue(ChileRolUnicoNacional.isValid(typed))
```

### 2. Tell the user what is wrong

```kotlin
import io.publicprojects.chile_rol_unico_nacional.ChileRolUnicoNacional
import io.publicprojects.chile_rol_unico_nacional.ErrorKind
import io.publicprojects.chile_rol_unico_nacional.IdentifierException
import kotlin.test.*

fun message(error: ErrorKind): String = when (error) {
    ErrorKind.CHARACTERS -> "This number contains characters that are not allowed."
    ErrorKind.LENGTH -> "This number has the wrong number of characters."
    ErrorKind.CHECKSUM -> "This number looks mistyped: its check digit does not match."
    ErrorKind.DATE -> "The date of birth in this number is not a real date."
    ErrorKind.STRUCTURE -> "This number does not follow the issuing rules."
}

val error = ChileRolUnicoNacional.validate("\u00a72.345.678-5")
assertEquals("This number contains characters that are not allowed.", error?.let { message(it) })
```

### 3. Keep the validated value

```kotlin
import io.publicprojects.chile_rol_unico_nacional.ChileRolUnicoNacional
import io.publicprojects.chile_rol_unico_nacional.ErrorKind
import io.publicprojects.chile_rol_unico_nacional.IdentifierException
import kotlin.test.*

val id = ChileRolUnicoNacional.parse("12.345.678-5")
assertEquals("123456785", id.value)
assertEquals("stored 9 characters", "stored ${id.value.length} characters")
```

### 4. Normalize before storing

```kotlin
import io.publicprojects.chile_rol_unico_nacional.ChileRolUnicoNacional
import io.publicprojects.chile_rol_unico_nacional.ErrorKind
import io.publicprojects.chile_rol_unico_nacional.IdentifierException
import kotlin.test.*

assertEquals("123456785", ChileRolUnicoNacional.compact("12.345.678-5"))
```

### 5. Check many values at once

```kotlin
import io.publicprojects.chile_rol_unico_nacional.ChileRolUnicoNacional
import io.publicprojects.chile_rol_unico_nacional.ErrorKind
import io.publicprojects.chile_rol_unico_nacional.IdentifierException
import kotlin.test.*

val inputs = listOf("12.345.678-5", "\u00a72.345.678-5", "")
val accepted = inputs.filter { ChileRolUnicoNacional.isValid(it) }
assertEquals(listOf("12.345.678-5"), accepted)

val problems = inputs.mapNotNull { ChileRolUnicoNacional.validate(it) }
assertEquals(2, problems.size)
```

### 6. Catch an invalid value

```kotlin
import io.publicprojects.chile_rol_unico_nacional.ChileRolUnicoNacional
import io.publicprojects.chile_rol_unico_nacional.ErrorKind
import io.publicprojects.chile_rol_unico_nacional.IdentifierException
import kotlin.test.*

val thrown = assertFailsWith<IdentifierException> { ChileRolUnicoNacional.parse("\u00a72.345.678-5") }
assertEquals(ErrorKind.CHARACTERS, thrown.kind)
assertNull(ChileRolUnicoNacional.parseOrNull("\u00a72.345.678-5"))
```

## Examples

Every row below is a test in this package.

| Input | Result |
|---|---|
| `12.345.678-5` | `null` |
| `12.345.678-4` | `ErrorKind.CHECKSUM` |
| `5` | `ErrorKind.LENGTH` |
| `12.345.678-k` | `ErrorKind.CHARACTERS` |
| `1-9` | `null` |
| `100008-K` | `null` |
| `100002-0` | `null` |
| `100008-k` | `ErrorKind.CHARACTERS` |
| `12.345.678-0` | `ErrorKind.CHECKSUM` |
| `§2.345.678-5` | `ErrorKind.CHARACTERS` |

## Format

Seven or eight digits plus a trailing check character. The check character is computed with a Modulus-11 algorithm: each body digit, read right to left, is multiplied by a repeating weight sequence 2,3,4,5,6,7; the products are summed; the check value is 11 minus the sum's Modulus-11 remainder, where a result of 11 maps to 0 and a result of 10 maps to the letter K.

## Validation rules

One to eight digits and a check digit or K: weights 2 to 7 repeating from the right, 11 minus the sum modulo 11 (11 is 0, 10 is K). Upper case K only.

The rules run in order, and the first one broken is reported:

| Kind | Meaning for this identifier | Example input |
|---|---|---|
| `ErrorKind.CHARACTERS` | a character outside the identifier's alphabet, such as a letter where only digits belong, a lower-case letter, or a symbol | `12.345.678-k` |
| `ErrorKind.LENGTH` | too few or too many characters once separators are removed | `5` |
| `ErrorKind.CHECKSUM` | the check digit or check letter does not match the rest of the number, which usually means a typing mistake | `12.345.678-4` |

Nothing is repaired: a value is never trimmed, padded, re-cased or guessed. A value that breaks a
rule is reported, so the person who typed it can correct it.

## API

| Item | Purpose |
|---|---|
| `ChileRolUnicoNacional.validate(value: String): ErrorKind?` | Check a value; on failure, name the rule it broke (`null` means valid). |
| `ChileRolUnicoNacional.isValid(value: String): Boolean` | Check a value when only yes or no matters. |
| `ChileRolUnicoNacional.compact(value: String): String` | The normalized form that is validated and stored. |
| `ChileRolUnicoNacional` | A validated value: `parse` (throws), `parseOrNull`, `value`, `toString`, `equals`, `hashCode`, `compareTo`. |
| `ErrorKind` | `CHARACTERS`, `LENGTH`, `CHECKSUM`, `DATE`, `STRUCTURE`; `description` gives a fixed description. |
| `IdentifierException` | Thrown by `parse`; `kind` names the rule. Extends `IllegalArgumentException`. |

Parameters are non-null `String`s; a Java caller passing null gets a `NullPointerException`, a programming error rather than invalid data. Full documentation is in the KDoc.

## Design

- **Specification first.** [spec/index.md](spec/index.md) is the contract. A change to a rule
  changes the spec, the code, the KDoc and the tests together.
- **Report, never repair.** Invalid input is reported, not corrected.
- **Total.** Validation returns for every string, including empty strings and any Unicode. A
  test feeds it multi-byte characters at every position.
- **Standalone.** No runtime dependencies, and no code shared with the other identifier
  packages in its family: it carries its own copy of every helper it uses.
- **Strict.** Compiled with all warnings as errors; `ChileRolUnicoNacional` is a final, immutable class (a plain class rather than a value class, so that Java callers see ordinary, unmangled method names).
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
mvn verify        # compile with all warnings (and -Wextra checks) as errors, then run the tests
```

## References

- [RUT](https://en.wikipedia.org/wiki/RUT)
- [Specification](spec/index.md)
- Lily Design System `chile-rol-unico-nacional-input` and `chile-rol-unico-nacional-view` components, whose documented format
  and validator this package follows.

## License

MIT, Apache-2.0, BSD-3-Clause, GPL-2.0-only, GPL-3.0-only, OGL-UK-3.0, CC-BY-SA-4.0; see [LICENSE.md](LICENSE.md).
