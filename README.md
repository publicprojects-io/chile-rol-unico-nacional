# Unique National Role (RUN) (Chile)

Validate the **Unique National Role (RUN)** of **Chile** — Rol Único Nacional (RUN) (Chile) across
15 programming languages, backed by a single language-neutral specification.

## At a glance

| | |
|---|---|
| Country | Chile, ISO 3166 code `CL` |
| Identifier | Unique National Role (RUN) |
| Native name | Rol Único Nacional (RUN) |
| Example | `12.345.678-5` (compact form `123456785`) |
| Check digit | yes, verified by every package |
| Error kinds reported | `Characters`, `Length`, `Checksum` |

Seven or eight digits plus a trailing check character. The check character is computed with a Modulus-11 algorithm: each body digit, read right to left, is multiplied by a repeating weight sequence 2,3,4,5,6,7; the products are summed; the check value is 11 minus the sum's Modulus-11 remainder, where a result of 11 maps to 0 and a result of 10 maps to the letter K.

**Where to find it:** Printed on the Cédula de Identidad national ID card and required to register with FONASA (Fondo Nacional de Salud), Chile's public health-insurance fund, or a private Isapre.

## Format and validation rules

**Format:** Seven or eight digits plus a trailing check character. The check character is computed with a Modulus-11 algorithm: each body digit, read right to left, is multiplied by a repeating weight sequence 2,3,4,5,6,7; the products are summed; the check value is 11 minus the sum's Modulus-11 remainder, where a result of 11 maps to 0 and a result of 10 maps to the letter K.

**Rules:** One to eight digits and a check digit or K: weights 2 to 7 repeating from the right, 11 minus the sum modulo 11 (11 is 0, 10 is K). Upper case K only.

Validation is not verification: a valid value is well formed, not proof that the identifier was
issued or belongs to a particular person.

## Specification

- [Language-neutral specification](../specifications/chile-rol-unico-nacional-with-specifications/spec/index.md)
- [Algorithm (pseudocode)](../specifications/chile-rol-unico-nacional-with-specifications/spec/algorithm.md)
- [Test vectors (JSON)](../specifications/chile-rol-unico-nacional-with-specifications/test-vectors.json)
- [RUT](https://en.wikipedia.org/wiki/RUT)

## Implementations

Every package is standalone, has zero runtime dependencies, and agrees with the Rust reference
crate on every input:

| Language | Package | Documentation | Package spec |
|---|---|---|---|
| C | [`chile-rol-unico-nacional-c`](chile-rol-unico-nacional-c/) | [README](chile-rol-unico-nacional-c/README.md) | [spec](chile-rol-unico-nacional-c/spec/index.md) |
| C++ | [`chile-rol-unico-nacional-cpp`](chile-rol-unico-nacional-cpp/) | [README](chile-rol-unico-nacional-cpp/README.md) | [spec](chile-rol-unico-nacional-cpp/spec/index.md) |
| C# | [`chile-rol-unico-nacional-csharp`](chile-rol-unico-nacional-csharp/) | [README](chile-rol-unico-nacional-csharp/README.md) | [spec](chile-rol-unico-nacional-csharp/spec/index.md) |
| Elixir | [`chile-rol-unico-nacional-elixir`](chile-rol-unico-nacional-elixir/) | [README](chile-rol-unico-nacional-elixir/README.md) | [spec](chile-rol-unico-nacional-elixir/spec/index.md) |
| Go | [`chile-rol-unico-nacional-go`](chile-rol-unico-nacional-go/) | [README](chile-rol-unico-nacional-go/README.md) | [spec](chile-rol-unico-nacional-go/spec/index.md) |
| Java | [`chile-rol-unico-nacional-java`](chile-rol-unico-nacional-java/) | [README](chile-rol-unico-nacional-java/README.md) | [spec](chile-rol-unico-nacional-java/spec/index.md) |
| JavaScript | [`chile-rol-unico-nacional-javascript`](chile-rol-unico-nacional-javascript/) | [README](chile-rol-unico-nacional-javascript/README.md) | [spec](chile-rol-unico-nacional-javascript/spec/index.md) |
| Kotlin | [`chile-rol-unico-nacional-kotlin`](chile-rol-unico-nacional-kotlin/) | [README](chile-rol-unico-nacional-kotlin/README.md) | [spec](chile-rol-unico-nacional-kotlin/spec/index.md) |
| PHP | [`chile-rol-unico-nacional-php`](chile-rol-unico-nacional-php/) | [README](chile-rol-unico-nacional-php/README.md) | [spec](chile-rol-unico-nacional-php/spec/index.md) |
| Python | [`chile-rol-unico-nacional-python`](chile-rol-unico-nacional-python/) | [README](chile-rol-unico-nacional-python/README.md) | [spec](chile-rol-unico-nacional-python/spec/index.md) |
| Ruby | [`chile-rol-unico-nacional-ruby`](chile-rol-unico-nacional-ruby/) | [README](chile-rol-unico-nacional-ruby/README.md) | [spec](chile-rol-unico-nacional-ruby/spec/index.md) |
| Rust | [`chile-rol-unico-nacional-rust`](chile-rol-unico-nacional-rust/) | [README](chile-rol-unico-nacional-rust/README.md) | [spec](chile-rol-unico-nacional-rust/spec/index.md) |
| Swift | [`chile-rol-unico-nacional-swift`](chile-rol-unico-nacional-swift/) | [README](chile-rol-unico-nacional-swift/README.md) | [spec](chile-rol-unico-nacional-swift/spec/index.md) |
| TypeScript | [`chile-rol-unico-nacional-typescript`](chile-rol-unico-nacional-typescript/) | [README](chile-rol-unico-nacional-typescript/README.md) | [spec](chile-rol-unico-nacional-typescript/spec/index.md) |
| Zig | [`chile-rol-unico-nacional-zig`](chile-rol-unico-nacional-zig/) | [README](chile-rol-unico-nacional-zig/README.md) | [spec](chile-rol-unico-nacional-zig/spec/index.md) |

## Privacy and security

A national identifier is personal data. Validate it at the point of entry, store it only where
needed, and keep it out of logs, URLs, analytics, and error messages. None of these packages log,
store, or transmit input, and their errors carry no part of the rejected value.

## License

MIT, Apache-2.0, BSD-3-Clause, GPL-2.0-only, GPL-3.0-only, OGL-UK-3.0, CC-BY-SA-4.0; see [LICENSE.md](../LICENSE.md).
