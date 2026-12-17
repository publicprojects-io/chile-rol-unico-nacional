# ==== chile-rol-unico-nacional
def _validate_compact(s: str) -> ErrorKind | None:
    # Character set: every character but the last is a digit (the RUT body), and the last is
    # the check character, a digit or the letter K standing for the value 10. (A non-ASCII
    # character fails here, so from now on len(s) is the Rust byte length.)
    shape = (
        s != ""
        and all("0" <= c <= "9" for c in s[:-1])
        and ("0" <= s[-1] <= "9" or s[-1] == "K")
    )
    # Any other character (a lower-case k included) is reported as Characters.
    if not shape:
        return ErrorKind.CHARACTERS
    # The body has one to eight digits, so with the check character the length is 2 to 9.
    if not 2 <= len(s) <= 9:
        return ErrorKind.LENGTH
    # Modulo 11 checksum: walk the body from its rightmost digit leftwards with the weights
    # 2 3 4 5 6 7, starting again at 2 after 7 (i % 6 cycles through the six weights).
    total = sum(n * (2 + i % 6) for i, n in enumerate(reversed(_digits_of(s[:-1]))))
    # The check value is 11 minus the remainder. Two values do not fit in one digit: 11 (a
    # remainder of 0) is written 0, and 10 is written K; 1 to 9 are written as that digit.
    n = 11 - total % 11
    expected = "0" if n == 11 else "K" if n == 10 else chr(48 + n)
    # The computed character must equal the last character as given, else Checksum.
    return None if expected == s[-1] else ErrorKind.CHECKSUM
# TESTS
def test_checks_short_body_and_k_or_zero_check() -> None:
    expect("1-9", None)
    expect("100008-K", None)
    expect("100002-0", None)
    expect("100008-k", ErrorKind.CHARACTERS)
    expect("12.345.678-0", ErrorKind.CHECKSUM)
