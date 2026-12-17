# PublicProjects.ChileRolUnicoNacional

Validate the **Unique National Role (RUN)** of **Chile** — Rol Único Nacional (RUN) (Chile) — in C#.

- No runtime dependencies.
- One function to check a value, one type to carry a checked value.
- Every error names the rule that failed.
- Rules and worked examples are written down in a [specification](spec/index.md).
- The C# twin of the Rust crate [`chile-rol-unico-nacional`](https://github.com/publicprojects-io/chile-rol-unico-nacional/tree/main/implementations/rust): same rules, same results.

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
dotnet add package PublicProjects.ChileRolUnicoNacional
```

The package targets .NET 8 or later. Everything is in the `PublicProjects` namespace, under names unique to this identifier, so it can be used alongside the other identifier packages of this family.

## Quick start

```csharp
using PublicProjects;

// A well-formed value passes.
ChileRolUnicoNacional.Validate("12.345.678-5"); // null
ChileRolUnicoNacional.IsValid("12.345.678-5"); // true

// A malformed value fails with the rule it broke.
ChileRolUnicoNacional.Validate("\u00a72.345.678-5"); // ChileRolUnicoNacionalError.Characters
```

## Tutorial

### 1. Validate what the user typed

```csharp
using PublicProjects;
using Xunit;

var typed = "12.345.678-5";
if (ChileRolUnicoNacional.Validate(typed) is null)
{
    // Accept the value.
}
Assert.True(ChileRolUnicoNacional.IsValid(typed));
```

### 2. Tell the user what is wrong

```csharp
using PublicProjects;
using Xunit;

static string Message(ChileRolUnicoNacionalError error) => error switch
{
        ChileRolUnicoNacionalError.Characters => "This number contains characters that are not allowed.",
        ChileRolUnicoNacionalError.Length => "This number has the wrong number of characters.",
        ChileRolUnicoNacionalError.Checksum => "This number looks mistyped: its check digit does not match.",
        ChileRolUnicoNacionalError.Date => "The date of birth in this number is not a real date.",
        ChileRolUnicoNacionalError.Structure => "This number does not follow the issuing rules.",
    _ => "This number is not valid.",
};

var error = ChileRolUnicoNacional.Validate("\u00a72.345.678-5");
Assert.Equal("This number contains characters that are not allowed.", error is { } e ? Message(e) : "");
```

### 3. Keep the validated value

```csharp
using PublicProjects;
using Xunit;

static string Record(ChileRolUnicoNacional id) => $"stored {id.Value.Length} characters";

var id = ChileRolUnicoNacional.Parse("12.345.678-5");
Assert.Equal("123456785", id.Value);
Assert.Equal("stored 9 characters", Record(id));
```

### 4. Normalize before storing

```csharp
using PublicProjects;
using Xunit;

Assert.Equal("123456785", ChileRolUnicoNacional.Compact("12.345.678-5"));
```

### 5. Check many values at once

```csharp
using PublicProjects;
using Xunit;

string[] inputs = ["12.345.678-5", "\u00a72.345.678-5", ""];
var accepted = inputs.Where(ChileRolUnicoNacional.IsValid).ToArray();
Assert.Equal(new[] { "12.345.678-5" }, accepted);

var problems = inputs.Select(ChileRolUnicoNacional.Validate).Where(error => error is not null).ToArray();
Assert.Equal(2, problems.Length);
```

### 6. Catch an invalid value

```csharp
using PublicProjects;
using Xunit;

var thrown = Assert.Throws<ChileRolUnicoNacionalException>(() => ChileRolUnicoNacional.Parse("\u00a72.345.678-5"));
Assert.Equal(ChileRolUnicoNacionalError.Characters, thrown.Error);
Assert.False(ChileRolUnicoNacional.TryParse("\u00a72.345.678-5", out _));
```

## Examples

Every row below is a test in this package.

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

## Format

Seven or eight digits plus a trailing check character. The check character is computed with a Modulus-11 algorithm: each body digit, read right to left, is multiplied by a repeating weight sequence 2,3,4,5,6,7; the products are summed; the check value is 11 minus the sum's Modulus-11 remainder, where a result of 11 maps to 0 and a result of 10 maps to the letter K.

## Validation rules

One to eight digits and a check digit or K: weights 2 to 7 repeating from the right, 11 minus the sum modulo 11 (11 is 0, 10 is K). Upper case K only.

The rules run in order, and the first one broken is reported:

| Kind | Meaning for this identifier | Example input |
|---|---|---|
| `ChileRolUnicoNacionalError.Characters` | a character outside the identifier's alphabet, such as a letter where only digits belong, a lower-case letter, or a symbol | `12.345.678-k` |
| `ChileRolUnicoNacionalError.Length` | too few or too many characters once separators are removed | `5` |
| `ChileRolUnicoNacionalError.Checksum` | the check digit or check letter does not match the rest of the number, which usually means a typing mistake | `12.345.678-4` |

Nothing is repaired: a value is never trimmed, padded, re-cased or guessed. A value that breaks a
rule is reported, so the person who typed it can correct it.

## API

| Item | Purpose |
|---|---|
| `ChileRolUnicoNacional.Validate(string) : ChileRolUnicoNacionalError?` | Check a value; on failure, name the rule it broke. |
| `ChileRolUnicoNacional.IsValid(string?) : bool` | Check a value when only yes or no matters. |
| `ChileRolUnicoNacional.Compact(string) : string` | The normalized form that is validated and stored. |
| `ChileRolUnicoNacional` | A validated value: `Parse` (throws), `TryParse`, `Value`, `ToString`, equality; implements `IParsable`. |
| `ChileRolUnicoNacionalError` | `Characters`, `Length`, `Checksum`, `Date`, `Structure`. |
| `ChileRolUnicoNacional.Describe(ChileRolUnicoNacionalError) : string` | A fixed description of each error kind. |
| `ChileRolUnicoNacionalException` | Thrown by `Parse`; `Error` names the rule. Extends `FormatException`. |

A null string is a programming error, not invalid data: `Validate`, `Compact` and `Parse` throw `ArgumentNullException`, while `IsValid` and `TryParse` return false. Full documentation is in the XML documentation comments.

## Design

- **Specification first.** [spec/index.md](spec/index.md) is the contract. A change to a rule
  changes the spec, the code, the XML documentation and the tests together.
- **Report, never repair.** Invalid input is reported, not corrected.
- **Total.** Validation returns for every string, including empty strings and any Unicode. A
  test feeds it multi-byte characters at every position.
- **Standalone.** No runtime dependencies, and no code shared with the other identifier
  packages in its family: it carries its own copy of every helper it uses.
- **Strict.** Nullable reference types, warnings as errors, and the recommended .NET analyzers; trimming- and AOT-compatible.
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
dotnet test     # unit tests, worked examples and the README examples
dotnet pack -c Release
```

## References

- [RUT](https://en.wikipedia.org/wiki/RUT)
- [Specification](spec/index.md)
- Lily Design System `chile-rol-unico-nacional-input` and `chile-rol-unico-nacional-view` components, whose documented format
  and validator this package follows.

## License

MIT, Apache-2.0, BSD-3-Clause, GPL-2.0-only, GPL-3.0-only, OGL-UK-3.0, CC-BY-SA-4.0; see [LICENSE.md](LICENSE.md).
