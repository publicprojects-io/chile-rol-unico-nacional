// ==== chile-rol-unico-nacional
/// The longest compact form a valid value can have.
const max_compact_length: usize = 9;

fn validateCompact(s: []const u8) ?ErrorKind {
    // Character set: every character but the last is a digit (the RUT body), and the last is
    // the check character, a digit or the letter K standing for the value 10.
    var shape = s.len != 0;
    if (shape) {
        for (s[0 .. s.len - 1]) |c| {
            if (!isAsciiDigit(c)) shape = false;
        }
        const last = s[s.len - 1];
        if (!isAsciiDigit(last) and last != 'K') shape = false;
    }
    // Any other character (a lower-case k included) is reported as Characters.
    if (!shape) return .characters;
    // The body has one to eight digits, so with the check character the length is 2 to 9.
    if (s.len < 2 or s.len > 9) return .length;
    // Modulo 11 checksum: walk the body from its rightmost digit leftwards with the weights
    // 2 3 4 5 6 7, starting again at 2 after 7 (i % 6 cycles through the six weights).
    const body = s[0 .. s.len - 1];
    var sum: i64 = 0;
    for (0..body.len) |i| {
        sum += digitValue(body[body.len - 1 - i]) * (2 + @as(i64, @intCast(i % 6)));
    }
    // The check value is 11 minus the remainder. Two values do not fit in one digit: 11 (a
    // remainder of 0) is written 0, and 10 is written K; 1 to 9 are written as that digit.
    const n = 11 - @mod(sum, 11);
    const expected: u8 = switch (n) {
        11 => '0',
        10 => 'K',
        else => '0' + @as(u8, @intCast(n)),
    };
    // The computed character must equal the last character as given, else Checksum.
    if (expected == s[s.len - 1]) return null;
    return .checksum;
}
// TESTS
test "checks_short_body_and_k_or_zero_check" {
    try expect("1-9", null);
    try expect("100008-K", null);
    try expect("100002-0", null);
    try expect("100008-k", .characters);
    try expect("12.345.678-0", .checksum);
}
