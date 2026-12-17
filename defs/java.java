// ==== chile-rol-unico-nacional
private static ErrorKind validateCompact(String s) {
    // Character set: every character but the last is a digit (the RUT body), and the last is
    // the check character, a digit or the letter K standing for the value 10.
    boolean shape = !s.isEmpty();
    for (int i = 0; shape && i < s.length() - 1; i++) {
        char c = s.charAt(i);
        shape = c >= '0' && c <= '9';
    }
    if (shape) {
        char c = s.charAt(s.length() - 1);
        shape = (c >= '0' && c <= '9') || c == 'K';
    }
    // Any other character (a lower-case k included) is reported as Characters.
    if (!shape) {
        return ErrorKind.CHARACTERS;
    }
    // The body has one to eight digits, so with the check character the length is 2 to 9.
    if (s.length() < 2 || s.length() > 9) {
        return ErrorKind.LENGTH;
    }
    // Modulo 11 checksum: walk the body from its rightmost digit leftwards with the weights
    // 2 3 4 5 6 7, starting again at 2 after 7 (i % 6 cycles through the six weights).
    int[] body = digitsOf(s.substring(0, s.length() - 1));
    int sum = 0;
    for (int i = 0; i < body.length; i++) {
        sum += body[body.length - 1 - i] * (2 + i % 6);
    }
    // The check value is 11 minus the remainder. Two values do not fit in one digit: 11 (a
    // remainder of 0) is written 0, and 10 is written K; 1 to 9 are written as that digit.
    int n = 11 - sum % 11;
    char expected = n == 11 ? '0' : n == 10 ? 'K' : (char) ('0' + n);
    // The computed character must equal the last character as given, else Checksum.
    return expected == s.charAt(s.length() - 1) ? null : ErrorKind.CHECKSUM;
}
// TESTS
@Test
void checksShortBodyAndKOrZeroCheck() {
    expect("1-9", null);
    expect("100008-K", null);
    expect("100002-0", null);
    expect("100008-k", ErrorKind.CHARACTERS);
    expect("12.345.678-0", ErrorKind.CHECKSUM);
}
