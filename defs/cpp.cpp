// ==== chile-rol-unico-nacional
inline std::optional<error_kind> validate_compact(std::string_view s) {
    // Character set: every character but the last is a digit (the RUT body), and the last is
    // the check character, a digit or the letter K standing for the value 10.
    bool shape = !s.empty();
    if (shape) {
        for (std::size_t i = 0; i + 1 < s.size(); ++i) {
            if (!is_ascii_digit(s[i])) {
                shape = false;
            }
        }
        const char last = s[s.size() - 1];
        if (!is_ascii_digit(last) && last != 'K') {
            shape = false;
        }
    }
    // Any other character (a lower-case k included) is reported as Characters.
    if (!shape) {
        return error_kind::characters;
    }
    // The body has one to eight digits, so with the check character the length is 2 to 9.
    if (s.size() < 2 || s.size() > 9) {
        return error_kind::length;
    }
    // Modulo 11 checksum: walk the body from its rightmost digit leftwards with the weights
    // 2 3 4 5 6 7, starting again at 2 after 7 (i % 6 cycles through the six weights).
    const auto body = digits_of(s.substr(0, s.size() - 1));
    long long sum = 0;
    for (std::size_t i = 0; i < body.size(); ++i) {
        sum += body[body.size() - 1 - i] * static_cast<long long>(2 + i % 6);
    }
    // The check value is 11 minus the remainder. Two values do not fit in one digit: 11 (a
    // remainder of 0) is written 0, and 10 is written K; 1 to 9 are written as that digit.
    const long long n = 11 - sum % 11;
    const char expected = n == 11 ? '0' : n == 10 ? 'K' : static_cast<char>('0' + n);
    // The computed character must equal the last character as given, else Checksum.
    if (expected == s[s.size() - 1]) {
        return std::nullopt;
    }
    return error_kind::checksum;
}
// TESTS
void test_checks_short_body_and_k_or_zero_check() {
    expect("1-9", std::nullopt);
    expect("100008-K", std::nullopt);
    expect("100002-0", std::nullopt);
    expect("100008-k", error_kind::characters);
    expect("12.345.678-0", error_kind::checksum);
}
