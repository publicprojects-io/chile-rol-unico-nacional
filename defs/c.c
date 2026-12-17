// ==== chile-rol-unico-nacional
static E validate_compact(const char *s, size_t n) {
    // Character set: every character but the last is a digit (the RUT body), and the last is
    // the check character, a digit or the letter K standing for the value 10.
    bool shape = n > 0;
    for (size_t i = 0; shape && i + 1 < n; i++) {
        shape = is_digit(s[i]);
    }
    shape = shape && (is_digit(s[n - 1]) || s[n - 1] == 'K');
    // Any other character (a lower-case k included) is reported as Characters.
    if (!shape) {
        return E_CHARACTERS;
    }
    // The body has one to eight digits, so with the check character the length is 2 to 9.
    if (n < 2 || n > 9) {
        return E_LENGTH;
    }
    // Modulo 11 checksum: walk the body from its rightmost digit leftwards with the weights
    // 2 3 4 5 6 7, starting again at 2 after 7 (i % 6 cycles through the six weights).
    uint32_t sum = 0;
    for (size_t i = 0; i + 1 < n; i++) {
        uint32_t digit = (uint32_t)(s[n - 2 - i] - '0');
        sum += digit * (2 + (uint32_t)(i % 6));
    }
    // The check value is 11 minus the remainder. Two values do not fit in one digit: 11 (a
    // remainder of 0) is written 0, and 10 is written K; 1 to 9 are written as that digit.
    uint32_t value = 11 - sum % 11;
    char expected;
    if (value == 11) {
        expected = '0';
    } else if (value == 10) {
        expected = 'K';
    } else {
        expected = (char)('0' + value);
    }
    // The computed character must equal the last character as given, else Checksum.
    return expected == s[n - 1] ? E_OK : E_CHECKSUM;
}
// TESTS
static void test_checks_short_body_and_k_or_zero_check(void) {
    expect("1-9", E_OK);
    expect("100008-K", E_OK);
    expect("100002-0", E_OK);
    expect("100008-k", E_CHARACTERS);
    expect("12.345.678-0", E_CHECKSUM);
}
