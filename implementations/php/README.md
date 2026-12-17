# chile-rol-unico-nacional-with-php

Validate the **Unique National Role (RUN)** of **Chile** — Rol Único Nacional (RUN) (Chile) — in PHP.

- No runtime dependencies.
- One function to check a value, one type to carry a checked value.
- Every error names the rule that failed.
- Rules and worked examples are written down in a [specification](spec/index.md).
- The PHP twin of the Rust crate [`chile-rol-unico-nacional`](https://github.com/publicprojects-io/chile-rol-unico-nacional/tree/main/implementations/rust): same rules, same results.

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

```sh
composer require publicprojects/chile-rol-unico-nacional-with-php
```

The package needs PHP 8.1 or later and no extension beyond the core. Its namespace is `PublicProjects\ChileRolUnicoNacional`, so it can be used alongside the other identifier packages of this family.

## Quick start

```php
use PublicProjects\ChileRolUnicoNacional\ChileRolUnicoNacional;

// A well-formed value passes.
ChileRolUnicoNacional::validate('12.345.678-5'); // null
ChileRolUnicoNacional::isValid('12.345.678-5'); // true

// A malformed value fails with the rule it broke.
ChileRolUnicoNacional::validate('§2.345.678-5'); // ErrorKind::Characters
```

## Tutorial

### 1. Validate what the user typed

```php
use PublicProjects\ChileRolUnicoNacional\ChileRolUnicoNacional;

$typed = '12.345.678-5';
if (ChileRolUnicoNacional::validate($typed) === null) {
    // Accept the value.
    echo "accepted\n";
}

// Prints:
// accepted
```

### 2. Tell the user what is wrong

```php
use PublicProjects\ChileRolUnicoNacional\ChileRolUnicoNacional;
use PublicProjects\ChileRolUnicoNacional\ErrorKind;

$message = fn (ErrorKind $error): string => match ($error) {
    ErrorKind::Characters => 'This number contains characters that are not allowed.',
    ErrorKind::Length => 'This number has the wrong number of characters.',
    ErrorKind::Checksum => 'This number looks mistyped: its check digit does not match.',
    ErrorKind::Date => 'The date of birth in this number is not a real date.',
    ErrorKind::Structure => 'This number does not follow the issuing rules.',
};

$error = ChileRolUnicoNacional::validate('§2.345.678-5');
if ($error !== null) {
    echo $message($error), "\n";
}

// Prints:
// This number contains characters that are not allowed.
```

### 3. Keep the validated value

```php
use PublicProjects\ChileRolUnicoNacional\ChileRolUnicoNacional;

$id = ChileRolUnicoNacional::parse('12.345.678-5');
echo $id, "\n";
echo 'stored ', strlen($id->value()), " characters\n";

// Prints:
// 123456785
// stored 9 characters
```

### 4. Normalize before storing

```php
use PublicProjects\ChileRolUnicoNacional\ChileRolUnicoNacional;

echo ChileRolUnicoNacional::compact('12.345.678-5'), "\n";

// Prints:
// 123456785
```

### 5. Check many values at once

```php
use PublicProjects\ChileRolUnicoNacional\ChileRolUnicoNacional;

$inputs = ['12.345.678-5', '§2.345.678-5', ''];
$accepted = array_values(array_filter($inputs, ChileRolUnicoNacional::isValid(...)));
$problems = count($inputs) - count($accepted);
echo count($accepted), ' ', $problems, "\n";

// Prints:
// 1 2
```

### 6. Catch an invalid value

```php
use PublicProjects\ChileRolUnicoNacional\ChileRolUnicoNacional;
use PublicProjects\ChileRolUnicoNacional\IdentifierException;

try {
    ChileRolUnicoNacional::parse('§2.345.678-5');
} catch (IdentifierException $e) {
    echo $e->kind()->name, "\n";
    echo $e->getMessage(), "\n";
}
echo ChileRolUnicoNacional::tryParse('§2.345.678-5') === null ? 'null' : 'parsed', "\n";

// Prints:
// Characters
// characters that cannot appear in this identifier
// null
```

## Examples

Every row below is a test in this package.

| Input | Result |
|---|---|
| `12.345.678-5` | `null` |
| `12.345.678-4` | `ErrorKind::Checksum` |
| `5` | `ErrorKind::Length` |
| `12.345.678-k` | `ErrorKind::Characters` |
| `1-9` | `null` |
| `100008-K` | `null` |
| `100002-0` | `null` |
| `100008-k` | `ErrorKind::Characters` |
| `12.345.678-0` | `ErrorKind::Checksum` |
| `§2.345.678-5` | `ErrorKind::Characters` |

## Format

Seven or eight digits plus a trailing check character. The check character is computed with a Modulus-11 algorithm: each body digit, read right to left, is multiplied by a repeating weight sequence 2,3,4,5,6,7; the products are summed; the check value is 11 minus the sum's Modulus-11 remainder, where a result of 11 maps to 0 and a result of 10 maps to the letter K.

## Validation rules

One to eight digits and a check digit or K: weights 2 to 7 repeating from the right, 11 minus the sum modulo 11 (11 is 0, 10 is K). Upper case K only.

The rules run in order, and the first one broken is reported:

| Kind | Meaning for this identifier | Example input |
|---|---|---|
| `ErrorKind::Characters` | a character outside the identifier's alphabet, such as a letter where only digits belong, a lower-case letter, or a symbol | `12.345.678-k` |
| `ErrorKind::Length` | too few or too many characters once separators are removed | `5` |
| `ErrorKind::Checksum` | the check digit or check letter does not match the rest of the number, which usually means a typing mistake | `12.345.678-4` |

Nothing is repaired: a value is never trimmed, padded, re-cased or guessed. A value that breaks a
rule is reported, so the person who typed it can correct it.

## API

| Item | Purpose |
|---|---|
| `ChileRolUnicoNacional::validate(string $value): ?ErrorKind` | Check a value; on failure, name the rule it broke. |
| `ChileRolUnicoNacional::isValid(string $value): bool` | Check a value when only yes or no matters. |
| `ChileRolUnicoNacional::compact(string $value): string` | The normalized form that is validated and stored. |
| `ChileRolUnicoNacional` | A validated value: `parse` (throws), `tryParse` (returns `null`), `value`, `__toString`, `equals`, `jsonSerialize`. |
| `ErrorKind` | A string-backed enum: `Characters`, `Length`, `Checksum`, `Date`, `Structure`; `description()` gives a fixed description. |
| `IdentifierException` | Thrown by `parse`; `kind()` names the rule. Extends `InvalidArgumentException`. |

Every method takes a `string` under `declare(strict_types=1)`; a non-string is a `TypeError`, not invalid data. Full documentation is in the PHPDoc comments.

## Design

- **Specification first.** [spec/index.md](spec/index.md) is the contract. A change to a rule
  changes the spec, the code, the PHPDoc and the tests together.
- **Report, never repair.** Invalid input is reported, not corrected.
- **Total.** Validation returns for every string, including empty strings and any Unicode. A
  test feeds it multi-byte characters at every position.
- **Standalone.** No runtime dependencies, and no code shared with the other identifier
  packages in its family: it carries its own copy of every helper it uses.
- **Strict.** `declare(strict_types=1)` in every file; checked by PHPStan at its highest level; the class is final and immutable.
- **Bytes, like Rust.** PHP strings are bytes, as Rust's are, so the validator reads them byte by byte with ASCII-only tests; no `mbstring` needed.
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
composer install
vendor/bin/phpunit   # unit tests, worked examples and the README examples
```

## References

- [RUT](https://en.wikipedia.org/wiki/RUT)
- [Specification](spec/index.md)
- Lily Design System `chile-rol-unico-nacional-input` and `chile-rol-unico-nacional-view` components, whose documented format
  and validator this package follows.

## License

MIT, Apache-2.0, BSD-3-Clause, GPL-2.0-only, GPL-3.0-only, OGL-UK-3.0, CC-BY-SA-4.0; see [LICENSE.md](LICENSE.md).
