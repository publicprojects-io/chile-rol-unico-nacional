---
title: "Test vectors: Unique National Role (RUN) (Chile)"
identifier: chile-rol-unico-nacional
version: 0.1.1
status: accepted
---

# Test vectors: Unique National Role (RUN) (Chile)

Every row is a test that an implementation MUST pass ([REQ-30](requirements.md#req-30),
[REQ-31](requirements.md#req-31)). The same vectors are in
[test-vectors.json](../test-vectors.json). Each comes from the reference implementation's
documentation and tests and is checked against it. Inputs are shown in backticks;
"(empty string)" is the empty string, and `\|` stands for a vertical bar.

## Worked examples

`Expected` is `Ok` (valid) or the error kind `validate(input)` reports. `Compact form` is
`compact(input)`.

| ID | Input | Expected | Compact form |
|---|---|---|---|
| <a id="tv-1"></a>TV-1 | `12.345.678-5` | `Ok` | `123456785` |
| <a id="tv-2"></a>TV-2 | `12.345.678-4` | `Checksum` | `123456784` |
| <a id="tv-3"></a>TV-3 | `5` | `Length` | `5` |
| <a id="tv-4"></a>TV-4 | `12.345.678-k` | `Characters` | `12345678k` |
| <a id="tv-5"></a>TV-5 | `1-9` | `Ok` | `19` |
| <a id="tv-6"></a>TV-6 | `100008-K` | `Ok` | `100008K` |
| <a id="tv-7"></a>TV-7 | `100002-0` | `Ok` | `1000020` |
| <a id="tv-8"></a>TV-8 | `100008-k` | `Characters` | `100008k` |
| <a id="tv-9"></a>TV-9 | `12.345.678-0` | `Checksum` | `123456780` |
| <a id="tv-10"></a>TV-10 | `§2.345.678-5` | `Characters` | `§23456785` |

## Compact examples

| ID | Input | `compact(input)` |
|---|---|---|
| <a id="cv-1"></a>CV-1 | `12.345.678-5` | `123456785` |
| <a id="cv-2"></a>CV-2 | `12.345.678-4` | `123456784` |
| <a id="cv-3"></a>CV-3 | `12.345.678-k` | `12345678k` |
| <a id="cv-4"></a>CV-4 | `1-9` | `19` |
| <a id="cv-5"></a>CV-5 | `100008-K` | `100008K` |
| <a id="cv-6"></a>CV-6 | `100002-0` | `1000020` |
| <a id="cv-7"></a>CV-7 | `100008-k` | `100008k` |
| <a id="cv-8"></a>CV-8 | `12.345.678-0` | `123456780` |
