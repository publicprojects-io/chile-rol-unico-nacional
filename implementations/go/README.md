# chile-rol-unico-nacional-with-go

Validate the **Unique National Role (RUN)** of **Chile** — Rol Único Nacional (RUN) (Chile) — in Go.

- No runtime dependencies.
- One function to check a value, one type to carry a checked value.
- Every error names the rule that failed.
- Rules and worked examples are written down in a [specification](spec/index.md).
- The Go twin of the Rust crate [`chile-rol-unico-nacional`](https://github.com/publicprojects-io/chile-rol-unico-nacional/tree/main/implementations/rust): same rules, same results.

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
go get github.com/publicprojects-io/chile-rol-unico-nacional/implementations/go
```

The module needs Go 1.22 or later. Import it as `chile_rol_unico_nacional "github.com/publicprojects-io/chile-rol-unico-nacional/implementations/go"`.

## Quick start

```go
// A well-formed value passes.
chile_rol_unico_nacional.Validate("12.345.678-5") // nil
chile_rol_unico_nacional.IsValid("12.345.678-5") // true

// A malformed value fails with the rule it broke.
errors.Is(chile_rol_unico_nacional.Validate("§2.345.678-5"), chile_rol_unico_nacional.Characters) // true
```

## Tutorial

### 1. Validate what the user typed

```go
package main

import (
	"fmt"

	chile_rol_unico_nacional "github.com/publicprojects-io/chile-rol-unico-nacional/implementations/go"
)

func main() {
	typed := "12.345.678-5"
	if err := chile_rol_unico_nacional.Validate(typed); err == nil {
		// Accept the value.
		fmt.Println("accepted")
	}
	// Output:
	// accepted
}
```

### 2. Tell the user what is wrong

```go
package main

import (
	"errors"
	"fmt"

	chile_rol_unico_nacional "github.com/publicprojects-io/chile-rol-unico-nacional/implementations/go"
)

func main() {
	message := func(err error) string {
		switch {
		case errors.Is(err, chile_rol_unico_nacional.Characters):
			return "This number contains characters that are not allowed."
		case errors.Is(err, chile_rol_unico_nacional.Length):
			return "This number has the wrong number of characters."
		case errors.Is(err, chile_rol_unico_nacional.Checksum):
			return "This number looks mistyped: its check digit does not match."
		case errors.Is(err, chile_rol_unico_nacional.Date):
			return "The date of birth in this number is not a real date."
		case errors.Is(err, chile_rol_unico_nacional.Structure):
			return "This number does not follow the issuing rules."
		}
		return "This number is not valid."
	}

	fmt.Println(message(chile_rol_unico_nacional.Validate("§2.345.678-5")))
	// Output:
	// This number contains characters that are not allowed.
}
```

### 3. Keep the validated value

```go
package main

import (
	"fmt"

	chile_rol_unico_nacional "github.com/publicprojects-io/chile-rol-unico-nacional/implementations/go"
)

func main() {
	id, err := chile_rol_unico_nacional.Parse("12.345.678-5")
	if err != nil {
		panic(err)
	}
	fmt.Println(id)
	fmt.Printf("stored %d characters\n", len(id.String()))
	// Output:
	// 123456785
	// stored 9 characters
}
```

### 4. Normalize before storing

```go
package main

import (
	"fmt"

	chile_rol_unico_nacional "github.com/publicprojects-io/chile-rol-unico-nacional/implementations/go"
)

func main() {
	fmt.Println(chile_rol_unico_nacional.Compact("12.345.678-5"))
	// Output:
	// 123456785
}
```

### 5. Check many values at once

```go
package main

import (
	"fmt"

	chile_rol_unico_nacional "github.com/publicprojects-io/chile-rol-unico-nacional/implementations/go"
)

func main() {
	inputs := []string{"12.345.678-5", "§2.345.678-5", ""}
	var accepted []string
	problems := 0
	for _, value := range inputs {
		if chile_rol_unico_nacional.IsValid(value) {
			accepted = append(accepted, value)
		} else {
			problems++
		}
	}
	fmt.Println(len(accepted), problems)
	// Output:
	// 1 2
}
```

### 6. Catch an invalid value

```go
package main

import (
	"errors"
	"fmt"

	chile_rol_unico_nacional "github.com/publicprojects-io/chile-rol-unico-nacional/implementations/go"
)

func main() {
	_, err := chile_rol_unico_nacional.Parse("§2.345.678-5")
	var kind chile_rol_unico_nacional.ErrorKind
	fmt.Println(errors.As(err, &kind), kind == chile_rol_unico_nacional.Characters)
	fmt.Println(err)
	// Output:
	// true true
	// characters that cannot appear in this identifier
}
```

## Examples

Every row below is a test in this package.

| Input | Result |
|---|---|
| `12.345.678-5` | `nil` |
| `12.345.678-4` | `chile_rol_unico_nacional.Checksum` |
| `5` | `chile_rol_unico_nacional.Length` |
| `12.345.678-k` | `chile_rol_unico_nacional.Characters` |
| `1-9` | `nil` |
| `100008-K` | `nil` |
| `100002-0` | `nil` |
| `100008-k` | `chile_rol_unico_nacional.Characters` |
| `12.345.678-0` | `chile_rol_unico_nacional.Checksum` |
| `§2.345.678-5` | `chile_rol_unico_nacional.Characters` |

## Format

Seven or eight digits plus a trailing check character. The check character is computed with a Modulus-11 algorithm: each body digit, read right to left, is multiplied by a repeating weight sequence 2,3,4,5,6,7; the products are summed; the check value is 11 minus the sum's Modulus-11 remainder, where a result of 11 maps to 0 and a result of 10 maps to the letter K.

## Validation rules

One to eight digits and a check digit or K: weights 2 to 7 repeating from the right, 11 minus the sum modulo 11 (11 is 0, 10 is K). Upper case K only.

The rules run in order, and the first one broken is reported:

| Kind | Meaning for this identifier | Example input |
|---|---|---|
| `Characters` | a character outside the identifier's alphabet, such as a letter where only digits belong, a lower-case letter, or a symbol | `12.345.678-k` |
| `Length` | too few or too many characters once separators are removed | `5` |
| `Checksum` | the check digit or check letter does not match the rest of the number, which usually means a typing mistake | `12.345.678-4` |

Nothing is repaired: a value is never trimmed, padded, re-cased or guessed. A value that breaks a
rule is reported, so the person who typed it can correct it.

## API

| Item | Purpose |
|---|---|
| `Validate(value string) error` | Check a value; on failure, return the `ErrorKind` of the rule it broke. |
| `IsValid(value string) bool` | Check a value when only yes or no matters. |
| `Compact(value string) string` | The normalized form that is validated and stored. |
| `ChileRolUnicoNacional` | A validated value: `Parse` (returns an error), `String`, `MarshalText`, `UnmarshalText`; comparable with `==`. |
| `ErrorKind` | `Characters`, `Length`, `Checksum`, `Date`, `Structure`; implements `error`, so `errors.Is` and `errors.As` work. |

Every exported function is total over strings: none panics. Full documentation is in the Go doc comments (`go doc`).

## Design

- **Specification first.** [spec/index.md](spec/index.md) is the contract. A change to a rule
  changes the spec, the code, the Go doc comments and the tests together.
- **Report, never repair.** Invalid input is reported, not corrected.
- **Total.** Validation returns for every string, including empty strings and any Unicode. A
  test feeds it multi-byte characters at every position.
- **Standalone.** No runtime dependencies, and no code shared with the other identifier
  packages in its family: it carries its own copy of every helper it uses.
- **Strict.** `go vet` clean; byte-level ASCII tests, as the Rust crate's.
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
go test ./...   # unit tests, worked examples and the README examples
go vet ./...
```

## References

- [RUT](https://en.wikipedia.org/wiki/RUT)
- [Specification](spec/index.md)
- Lily Design System `chile-rol-unico-nacional-input` and `chile-rol-unico-nacional-view` components, whose documented format
  and validator this package follows.

## License

MIT, Apache-2.0, BSD-3-Clause, GPL-2.0-only, GPL-3.0-only, OGL-UK-3.0, CC-BY-SA-4.0; see [LICENSE.md](LICENSE.md).
