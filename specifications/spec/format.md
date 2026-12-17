---
title: "Format: Unique National Role (RUN) (Chile)"
identifier: chile-rol-unico-nacional
version: 0.1.1
status: accepted
---

# Format: Unique National Role (RUN) (Chile)

## Written format

Seven or eight digits plus a trailing check character. The check character is computed with a Modulus-11 algorithm: each body digit, read right to left, is multiplied by a repeating weight sequence 2,3,4,5,6,7; the products are summed; the check value is 11 minus the sum's Modulus-11 remainder, where a result of 11 maps to 0 and a result of 10 maps to the letter K.

## Rules in brief

One to eight digits and a check digit or K: weights 2 to 7 repeating from the right, 11 minus the sum modulo 11 (11 is 0, 10 is K). Upper case K only.

The rules are defined exactly, and in order, in [algorithm.md](algorithm.md).

## Normalization

`compact(value)` returns the form that is validated and stored.

The identifier with its separators (space, dot, dash, slash) removed; nothing else is touched.

Precisely: every space (U+0020), full stop `.`, hyphen-minus `-` and solidus `/` is removed, wherever it appears; every other character, including other whitespace, letters of any case and non-ASCII characters, is kept in order. See [`strip_separators`](algorithm.md#strip_separators).

`compact` is total (it returns for every string and never fails) and idempotent
(`compact(compact(x)) == compact(x)`). It decides nothing: whether the value is acceptable is
decided by `validate`, which reads `compact(value)`.

| Example | Input | `compact(input)` |
|---|---|---|
| [CV-1](test-vectors.md#cv-1) | `12.345.678-5` | `123456785` |
| [CV-2](test-vectors.md#cv-2) | `12.345.678-4` | `123456784` |
| [CV-3](test-vectors.md#cv-3) | `12.345.678-k` | `12345678k` |
| [CV-4](test-vectors.md#cv-4) | `1-9` | `19` |
| [CV-5](test-vectors.md#cv-5) | `100008-K` | `100008K` |
| [CV-6](test-vectors.md#cv-6) | `100002-0` | `1000020` |
| [CV-7](test-vectors.md#cv-7) | `100008-k` | `100008k` |
| [CV-8](test-vectors.md#cv-8) | `12.345.678-0` | `123456780` |

## Example

`12.345.678-5` is valid; its compact form is `123456785`.
