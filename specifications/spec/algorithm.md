---
title: "Algorithm: Unique National Role (RUN) (Chile)"
identifier: chile-rol-unico-nacional
version: 0.1.0
status: accepted
---

# Algorithm: Unique National Role (RUN) (Chile)

This document defines `validate` and `compact` exactly. It is written from the reference
implementation, the Rust crate [`chile-rol-unico-nacional`](https://github.com/publicprojects-io/chile-rol-unico-nacional/tree/main/implementations/rust) (validator `chile-rol-unico-nacional`), and
its comments; an implementation that follows it gives the same result as the Rust crate for every
input ([REQ-11](requirements.md#req-11)).

## Conventions

- Strings are sequences of characters (Unicode scalar values). `len(s)` is the number of
  **bytes** of the UTF-8 encoding of `s`; once a step has established that `s` is all ASCII,
  bytes and characters coincide. Where a length is measured before the ASCII check, the steps
  say so.
- Positions are 0-based. `s[i]` is the character at position `i`; `s[a..b]` is the characters
  at positions `a` to `b - 1`; `s[a..]` runs to the end.
- `report K` stops and returns the error kind `K`; `accept` stops and returns success. `x mod n`
  is the non-negative remainder. Integer arithmetic is exact unless a step says otherwise.
- `code(c)` is the code point of a character; `utf8(s)` is the sequence of bytes of the UTF-8
  encoding of `s`. Character tests are ASCII-only: a digit is `0`-`9`,
  an upper-case letter is `A`-`Z`, and no other Unicode digit or letter qualifies.
- Helpers called by name are defined in [Helpers](#helpers) at the end.

## Overview

```text
function validate(value):
    return validate_compact(compact(value))

function is_valid(value):
    return validate(value) is success
```

Normalization: `compact(value) = strip_separators(value)`: every space, full stop `.`, hyphen-minus `-` and solidus `/` is removed; nothing else is touched. See [strip_separators](#strip_separators).

Summary of the rules: One to eight digits and a check digit or K: weights 2 to 7 repeating from the right, 11 minus the sum modulo 11 (11 is 0, 10 is K). Upper case K only.

The error kinds this identifier can report, in the order its rules first reach them:

1. `Characters`: a character outside the identifier's alphabet, such as a letter where only digits belong, a lower-case letter, or a symbol.
2. `Length`: too few or too many characters once separators are removed.
3. `Checksum`: the check digit or check letter does not match the rest of the number, which usually means a typing mistake.

## Steps

The input `s` is the compact form of the value (see [Normalization](format.md#normalization)).

1. **Characters.** `s` must be non-empty, every character except the last must be an ASCII
   digit, and the last character must be an ASCII digit or the upper-case letter `K`; else report
   `Characters`. A lower-case `k` is `Characters`.
2. **Length.** `len(s)` must be 2 to 9 (a body of one to eight digits plus the check
   character), else report `Length`. After step 1 `s` is all ASCII, so bytes and characters
   coincide; a lone `K` or a lone digit is `Length`.
3. **Check character.** Let `body = s[0..len(s) - 1]` and `d = digits_of(body)`. Walk the body
   from its rightmost digit leftwards; the digit at distance `i` from the right (`i = 0` for the
   rightmost) has weight `2 + (i mod 6)`, so the weights run 2 3 4 5 6 7 2 3. Let `n` be 11
   minus (the weighted sum mod 11), a value from 1 to 11. The expected check character is `0`
   when `n` is 11, `K` when `n` is 10, and the digit `n` otherwise. It must equal the last
   character of `s`, else report `Checksum`.
4. Accept.

## Pseudocode

```text
function validate_compact(s):
    if len(s) == 0:
        report Characters                      # Characters
    for each character c in s[0..len(s) - 1]:
        if c is not an ASCII digit:
            report Characters                  # Characters
    last = s[len(s) - 1]
    if last is not an ASCII digit and last != 'K':
        report Characters                      # Characters
    if len(s) < 2 or len(s) > 9:
        report Length                          # Length
    d = digits_of(s[0..len(s) - 1])
    sum = 0
    for i from 0 to len(d) - 1:
        sum = sum + d[len(d) - 1 - i] * (2 + (i mod 6))
    n = 11 - (sum mod 11)
    if n == 11: expected = '0'
    else if n == 10: expected = 'K'
    else: expected = the digit character for n
    if expected != last:
        report Checksum                        # Checksum
    accept
```

## Notes

- The character test is byte-wise: any non-ASCII character (whose UTF-8 bytes are never ASCII
  digits or `K`) fails step 1, so non-ASCII input is always reported as `Characters`, whatever
  its length.
- Leading zeros in the body are allowed and simply contribute 0 to the sum.
- Worked example: `12.345.678-5` compacts to `123456785`; body digits from the right
  8 7 6 5 4 3 2 1 times 2 3 4 5 6 7 2 3 sum to 16 + 21 + 24 + 25 + 24 + 21 + 4 + 3 = 138;
  138 mod 11 = 6; 11 - 6 = 5, matching the last character.

## Helpers

The shared helpers this algorithm uses, with the same names and meaning as in the reference
implementation.

### strip_separators

`strip_separators(value) -> string`

The value with every space (U+0020), full stop `.`, hyphen-minus `-` and solidus `/` removed. Every
other character, including other whitespace and non-ASCII characters, is kept in order.

```text
function strip_separators(value):
    out = ""
    for each character c of value:
        if c is not one of ' ', '.', '-', '/':
            out = out + c
    return out
```

### digits_of

`digits_of(s) -> list of integers`

The value 0-9 of each character of an all-digit string, in order. Precisely, for each UTF-8
byte `b` of `s` the value is `(b - 48) mod 256`: meaningful for the digits `0`-`9`, and for an
ASCII letter its distance from `0` (`A` gives 17).

```text
function digits_of(s):
    return [(b - 48) mod 256 for each byte b of utf8(s)]
```

## Source

The reference implementation is section `chile-rol-unico-nacional` of `generator/defs/chile-rol-unico-nacional/defs/rust.rs` in the Rust
generator, emitted as the crate [`chile-rol-unico-nacional`](https://github.com/publicprojects-io/chile-rol-unico-nacional/tree/main/implementations/rust).
