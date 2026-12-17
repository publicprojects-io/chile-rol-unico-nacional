# chile-rol-unico-nacional-with-cpp

Validate the **Unique National Role (RUN)** of **Chile** — Rol Único Nacional (RUN) (Chile) — in C++.

- No runtime dependencies.
- One function to check a value, one type to carry a checked value.
- Every error names the rule that failed.
- Rules and worked examples are written down in a [specification](spec/index.md).
- The C++ twin of the Rust crate [`chile-rol-unico-nacional`](https://github.com/publicprojects-io/chile-rol-unico-nacional/tree/main/implementations/rust): same rules, same results.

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

The library is a single header, `include/publicprojects/chile_rol_unico_nacional.hpp`: copy it into your
project, or let CMake fetch it and link the target `publicprojects::chile_rol_unico_nacional`:

```cmake
include(FetchContent)
FetchContent_Declare(chile_rol_unico_nacional
  GIT_REPOSITORY https://github.com/publicprojects-io/chile-rol-unico-nacional.git
  GIT_TAG implementations/cpp/v0.1.1
  SOURCE_SUBDIR implementations/cpp)
FetchContent_MakeAvailable(chile_rol_unico_nacional)
target_link_libraries(your_target PRIVATE publicprojects::chile_rol_unico_nacional)
```

After `cmake --install`, `find_package(chile_rol_unico_nacional CONFIG REQUIRED)` provides the same target.

The library needs C++17 or later and only the standard library. Include it as `#include <publicprojects/chile_rol_unico_nacional.hpp>`; everything is in the namespace `publicprojects::chile_rol_unico_nacional`, so it can be used alongside the other identifier libraries of this family.

## Quick start

```cpp
#include <publicprojects/chile_rol_unico_nacional.hpp>

namespace id = publicprojects::chile_rol_unico_nacional;

// A well-formed value passes.
id::validate("12.345.678-5"); // std::nullopt
id::is_valid("12.345.678-5"); // true

// A malformed value fails with the rule it broke.
id::validate("§2.345.678-5"); // id::error_kind::characters
```

## Tutorial

### 1. Validate what the user typed

```cpp
#include <publicprojects/chile_rol_unico_nacional.hpp>

#include <cassert>
#include <string>
#include <string_view>
#include <vector>

namespace id = publicprojects::chile_rol_unico_nacional;

int main() {
    const std::string typed = "12.345.678-5";
    if (const auto error = id::validate(typed); !error) {
        // No rule is broken: accept the value.
    }
    assert(id::is_valid(typed));
}
```

### 2. Tell the user what is wrong

```cpp
#include <publicprojects/chile_rol_unico_nacional.hpp>

#include <cassert>
#include <string>
#include <string_view>
#include <vector>

namespace id = publicprojects::chile_rol_unico_nacional;

int main() {
    const auto message = [](id::error_kind error) -> std::string_view {
        switch (error) {
        case id::error_kind::characters:
            return "This number contains characters that are not allowed.";
        case id::error_kind::length:
            return "This number has the wrong number of characters.";
        case id::error_kind::checksum:
            return "This number looks mistyped: its check digit does not match.";
        case id::error_kind::date:
            return "The date of birth in this number is not a real date.";
        case id::error_kind::structure:
            return "This number does not follow the issuing rules.";
        }
        return "This number is not valid.";
    };

    const auto error = id::validate("§2.345.678-5");
    assert(error && message(*error) == "This number contains characters that are not allowed.");
}
```

### 3. Keep the validated value

```cpp
#include <publicprojects/chile_rol_unico_nacional.hpp>

#include <cassert>
#include <string>
#include <string_view>
#include <vector>

namespace id = publicprojects::chile_rol_unico_nacional;

int main() {
    const id::identifier parsed = id::identifier::parse("12.345.678-5");
    assert(parsed.value() == "123456785");
    assert(parsed.value().size() == 9);
}
```

### 4. Normalize before storing

```cpp
#include <publicprojects/chile_rol_unico_nacional.hpp>

#include <cassert>
#include <string>
#include <string_view>
#include <vector>

namespace id = publicprojects::chile_rol_unico_nacional;

int main() {
    assert(id::compact("12.345.678-5") == "123456785");
}
```

### 5. Check many values at once

```cpp
#include <publicprojects/chile_rol_unico_nacional.hpp>

#include <cassert>
#include <string>
#include <string_view>
#include <vector>

namespace id = publicprojects::chile_rol_unico_nacional;

int main() {
    const std::vector<std::string> inputs = {"12.345.678-5", "§2.345.678-5", ""};
    std::vector<std::string> accepted;
    int problems = 0;
    for (const std::string& value : inputs) {
        if (id::is_valid(value)) {
            accepted.push_back(value);
        } else {
            ++problems;
        }
    }
    assert(accepted.size() == 1 && accepted[0] == "12.345.678-5");
    assert(problems == 2);
}
```

### 6. Catch an invalid value

```cpp
#include <publicprojects/chile_rol_unico_nacional.hpp>

#include <cassert>
#include <string>
#include <string_view>
#include <vector>

namespace id = publicprojects::chile_rol_unico_nacional;

int main() {
    try {
        static_cast<void>(id::identifier::parse("§2.345.678-5"));
        assert(false && "parse accepted an invalid value");
    } catch (const id::identifier_error& e) {
        assert(e.kind() == id::error_kind::characters);
        assert(std::string_view(e.what()) == "characters that cannot appear in this identifier");
    }
    assert(!id::identifier::try_parse("§2.345.678-5"));
}
```

## Examples

Every row below is a test in this package.

| Input | Result |
|---|---|
| `12.345.678-5` | `std::nullopt` |
| `12.345.678-4` | `error_kind::checksum` |
| `5` | `error_kind::length` |
| `12.345.678-k` | `error_kind::characters` |
| `1-9` | `std::nullopt` |
| `100008-K` | `std::nullopt` |
| `100002-0` | `std::nullopt` |
| `100008-k` | `error_kind::characters` |
| `12.345.678-0` | `error_kind::checksum` |
| `§2.345.678-5` | `error_kind::characters` |

## Format

Seven or eight digits plus a trailing check character. The check character is computed with a Modulus-11 algorithm: each body digit, read right to left, is multiplied by a repeating weight sequence 2,3,4,5,6,7; the products are summed; the check value is 11 minus the sum's Modulus-11 remainder, where a result of 11 maps to 0 and a result of 10 maps to the letter K.

## Validation rules

One to eight digits and a check digit or K: weights 2 to 7 repeating from the right, 11 minus the sum modulo 11 (11 is 0, 10 is K). Upper case K only.

The rules run in order, and the first one broken is reported:

| Kind | Meaning for this identifier | Example input |
|---|---|---|
| `error_kind::characters` | a character outside the identifier's alphabet, such as a letter where only digits belong, a lower-case letter, or a symbol | `12.345.678-k` |
| `error_kind::length` | too few or too many characters once separators are removed | `5` |
| `error_kind::checksum` | the check digit or check letter does not match the rest of the number, which usually means a typing mistake | `12.345.678-4` |

Nothing is repaired: a value is never trimmed, padded, re-cased or guessed. A value that breaks a
rule is reported, so the person who typed it can correct it.

## API

| Item | Purpose |
|---|---|
| `validate(std::string_view) -> std::optional<error_kind>` | Check a value; on failure, name the rule it broke. |
| `is_valid(std::string_view) -> bool` | Check a value when only yes or no matters. |
| `compact(std::string_view) -> std::string` | The normalized form that is validated and stored. |
| `identifier` | A validated value: `parse` (throws), `try_parse` (returns `std::optional`), `value`, `==`, `!=`, `<`, `<=`, `>`, `>=`, `std::hash`. |
| `error_kind` | `characters`, `length`, `checksum`, `date`, `structure`; `describe(error_kind)` gives a fixed description. |
| `identifier_error` | Thrown by `identifier::parse`; derives from `std::invalid_argument`; `kind()` names the rule broken. |

Every function is total over strings: only `identifier::parse` throws, and only `identifier_error` (or `std::bad_alloc`). The input is read as bytes, as Rust reads a `&str`; UTF-8 is expected but never required. Full documentation is in the header's Doxygen comments.

## Design

- **Specification first.** [spec/index.md](spec/index.md) is the contract. A change to a rule
  changes the spec, the code, the Doxygen comments and the tests together.
- **Report, never repair.** Invalid input is reported, not corrected.
- **Total.** Validation returns for every string, including empty strings and any Unicode. A
  test feeds it multi-byte characters at every position.
- **Standalone.** No runtime dependencies, and no code shared with the other identifier
  packages in its family: it carries its own copy of every helper it uses.
- **Header-only.** One header, no dependencies beyond the C++17 standard library, no macros, no global state; private helpers live in the namespace `detail`.
- **Strict.** Built and tested with `-Wall -Wextra -Wpedantic -Werror -Wconversion -Wsign-conversion -Wshadow`, and again under AddressSanitizer and UndefinedBehaviorSanitizer; byte-level ASCII tests that never consult the locale, as the Rust crate's.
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
make test   # strict warnings, then AddressSanitizer and UBSan; unit tests, worked examples and the README examples
cmake -S . -B build/cmake && cmake --build build/cmake && ctest --test-dir build/cmake
```

## References

- [RUT](https://en.wikipedia.org/wiki/RUT)
- [Specification](spec/index.md)
- Lily Design System `chile-rol-unico-nacional-input` and `chile-rol-unico-nacional-view` components, whose documented format
  and validator this package follows.

## License

MIT, Apache-2.0, BSD-3-Clause, GPL-2.0-only, GPL-3.0-only, OGL-UK-3.0, CC-BY-SA-4.0; see [LICENSE.md](LICENSE.md).
