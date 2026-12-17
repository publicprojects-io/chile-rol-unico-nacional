# chile-rol-unico-nacional-with-ruby

Validate the **Unique National Role (RUN)** of **Chile** — Rol Único Nacional (RUN) (Chile) — in Ruby.

- No runtime dependencies.
- One function to check a value, one type to carry a checked value.
- Every error names the rule that failed.
- Rules and worked examples are written down in a [specification](spec/index.md).
- The Ruby twin of the Rust crate [`chile-rol-unico-nacional`](https://github.com/publicprojects-io/chile-rol-unico-nacional/tree/main/implementations/rust): same rules, same results.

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
gem install publicprojects-chile-rol-unico-nacional
```

Or in a Gemfile:

```ruby
gem "publicprojects-chile-rol-unico-nacional"
```

The gem needs Ruby 3.0 or later and has no dependencies. Load it with `require "publicprojects/chile_rol_unico_nacional"`; everything lives in the module `PublicProjects::ChileRolUnicoNacional`, so gems of this family can be loaded together.

## Quick start

```ruby
require "publicprojects/chile_rol_unico_nacional"

# A well-formed value passes.
PublicProjects::ChileRolUnicoNacional.validate("12.345.678-5") # => nil
PublicProjects::ChileRolUnicoNacional.valid?("12.345.678-5") # => true

# A malformed value fails with the rule it broke.
PublicProjects::ChileRolUnicoNacional.validate("§2.345.678-5") # => :characters
```

## Tutorial

### 1. Validate what the user typed

```ruby
require "publicprojects/chile_rol_unico_nacional"

typed = "12.345.678-5"
PublicProjects::ChileRolUnicoNacional.validate(typed) # => nil
PublicProjects::ChileRolUnicoNacional.valid?(typed) # => true
```

### 2. Tell the user what is wrong

```ruby
require "publicprojects/chile_rol_unico_nacional"

messages = {
  characters: "This number contains characters that are not allowed.",
  length: "This number has the wrong number of characters.",
  checksum: "This number looks mistyped: its check digit does not match.",
  date: "The date of birth in this number is not a real date.",
  structure: "This number does not follow the issuing rules."
}

error = PublicProjects::ChileRolUnicoNacional.validate("§2.345.678-5")
error # => :characters
messages.fetch(error) # => "This number contains characters that are not allowed."
```

### 3. Keep the validated value

```ruby
require "publicprojects/chile_rol_unico_nacional"

number = PublicProjects::ChileRolUnicoNacional::Identifier.parse("12.345.678-5")
number.value # => "123456785"
number.to_s # => "123456785"
"stored #{number.value.length} characters" # => "stored 9 characters"
```

### 4. Normalize before storing

```ruby
require "publicprojects/chile_rol_unico_nacional"

PublicProjects::ChileRolUnicoNacional.compact("12.345.678-5") # => "123456785"
```

### 5. Check many values at once

```ruby
require "publicprojects/chile_rol_unico_nacional"

inputs = ["12.345.678-5", "§2.345.678-5", ""]
inputs.select { |value| PublicProjects::ChileRolUnicoNacional.valid?(value) } # => ["12.345.678-5"]
inputs.count { |value| PublicProjects::ChileRolUnicoNacional.validate(value) } # => 2
```

### 6. Catch an invalid value

```ruby
require "publicprojects/chile_rol_unico_nacional"

error =
  begin
    PublicProjects::ChileRolUnicoNacional::Identifier.parse("§2.345.678-5")
  rescue PublicProjects::ChileRolUnicoNacional::Error => e
    e
  end
error.kind # => :characters
error.message # => "characters that cannot appear in this identifier"
PublicProjects::ChileRolUnicoNacional.describe(:characters) # => "characters that cannot appear in this identifier"

PublicProjects::ChileRolUnicoNacional::Identifier.try_parse("§2.345.678-5") # => nil
```

## Examples

Every row below is a test in this package.

| Input | Result |
|---|---|
| `12.345.678-5` | `nil` |
| `12.345.678-4` | `:checksum` |
| `5` | `:length` |
| `12.345.678-k` | `:characters` |
| `1-9` | `nil` |
| `100008-K` | `nil` |
| `100002-0` | `nil` |
| `100008-k` | `:characters` |
| `12.345.678-0` | `:checksum` |
| `§2.345.678-5` | `:characters` |

## Format

Seven or eight digits plus a trailing check character. The check character is computed with a Modulus-11 algorithm: each body digit, read right to left, is multiplied by a repeating weight sequence 2,3,4,5,6,7; the products are summed; the check value is 11 minus the sum's Modulus-11 remainder, where a result of 11 maps to 0 and a result of 10 maps to the letter K.

## Validation rules

One to eight digits and a check digit or K: weights 2 to 7 repeating from the right, 11 minus the sum modulo 11 (11 is 0, 10 is K). Upper case K only.

The rules run in order, and the first one broken is reported:

| Kind | Meaning for this identifier | Example input |
|---|---|---|
| `:characters` | a character outside the identifier's alphabet, such as a letter where only digits belong, a lower-case letter, or a symbol | `12.345.678-k` |
| `:length` | too few or too many characters once separators are removed | `5` |
| `:checksum` | the check digit or check letter does not match the rest of the number, which usually means a typing mistake | `12.345.678-4` |

Nothing is repaired: a value is never trimmed, padded, re-cased or guessed. A value that breaks a
rule is reported, so the person who typed it can correct it.

## API

| Item | Purpose |
|---|---|
| `PublicProjects::ChileRolUnicoNacional.validate(value) -> Symbol or nil` | Check a value; on failure, name the rule it broke. |
| `PublicProjects::ChileRolUnicoNacional.valid?(value) -> true or false` | Check a value when only yes or no matters. |
| `PublicProjects::ChileRolUnicoNacional.compact(value) -> String` | The normalized form that is validated and stored. |
| `PublicProjects::ChileRolUnicoNacional.describe(kind) -> String` | A fixed description of an error kind. |
| `PublicProjects::ChileRolUnicoNacional::Identifier` | A validated, frozen value: `.parse(value)` or `.new(value)` (raise `Error`), `.try_parse(value)` (returns `nil`), `#value`, `#to_s`; `==`, `eql?`, `hash` and `<=>` use the compact form. |
| `PublicProjects::ChileRolUnicoNacional::Error` | Raised by `parse`; `#kind` names the rule (`:characters`, `:length`, `:checksum`, `:date`, `:structure`). Subclass of `ArgumentError`. |
| `PublicProjects::ChileRolUnicoNacional::KINDS` | The five error kinds, in order. |

A value that is not a `String` is a programming error, not invalid data: every function raises `TypeError` for it. Input is read as UTF-8: a string in another encoding is converted, and invalid bytes never raise (they are reported as `:characters` like any other character outside the scheme). Full documentation is in the YARD comments (`yard doc`).

## Design

- **Specification first.** [spec/index.md](spec/index.md) is the contract. A change to a rule
  changes the spec, the code, the YARD documentation comments and the tests together.
- **Report, never repair.** Invalid input is reported, not corrected.
- **Total.** Validation returns for every string, including empty strings and any Unicode. A
  test feeds it multi-byte characters at every position.
- **Standalone.** No runtime dependencies, and no code shared with the other identifier
  packages in its family: it carries its own copy of every helper it uses.
- **Strict.** Warning-free under `ruby -w`; frozen string literals; ASCII-only character tests (explicit ranges such as `[0-9]`, never `[[:digit:]]`, which accepts other scripts), as the Rust crate's byte tests.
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
rake test               # unit tests, worked examples and the README examples
ruby -wc lib/**/*.rb     # syntax and warnings
gem build *.gemspec
```

## References

- [RUT](https://en.wikipedia.org/wiki/RUT)
- [Specification](spec/index.md)
- Lily Design System `chile-rol-unico-nacional-input` and `chile-rol-unico-nacional-view` components, whose documented format
  and validator this package follows.

## License

MIT, Apache-2.0, BSD-3-Clause, GPL-2.0-only, GPL-3.0-only, OGL-UK-3.0, CC-BY-SA-4.0; see [LICENSE.md](LICENSE.md).
