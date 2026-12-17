// ==== chile-rol-unico-nacional
private func validateCompact(_ s: [UInt8]) -> ErrorKind? {
    // Character set: every character but the last is a digit (the RUT body), and the last is
    // the check character, a digit or the letter K standing for the value 10.
    let shape = !s.isEmpty
        && s[..<(s.count - 1)].allSatisfy { $0 >= UInt8(ascii: "0") && $0 <= UInt8(ascii: "9") }
        && ((s[s.count - 1] >= UInt8(ascii: "0") && s[s.count - 1] <= UInt8(ascii: "9"))
            || s[s.count - 1] == UInt8(ascii: "K"))
    // Any other character (a lower-case k included) is reported as Characters.
    if !shape {
        return .characters
    }
    // The body has one to eight digits, so with the check character the length is 2 to 9.
    if !(2...9).contains(s.count) {
        return .length
    }
    // Modulo 11 checksum: walk the body from its rightmost digit leftwards with the weights
    // 2 3 4 5 6 7, starting again at 2 after 7 (i % 6 cycles through the six weights).
    var sum = 0
    for (i, n) in digitsOf(s[..<(s.count - 1)]).reversed().enumerated() {
        sum += n * (2 + i % 6)
    }
    // The check value is 11 minus the remainder. Two values do not fit in one digit: 11 (a
    // remainder of 0) is written 0, and 10 is written K; 1 to 9 are written as that digit.
    let expected: UInt8
    switch 11 - sum % 11 {
    case 11:
        expected = UInt8(ascii: "0")
    case 10:
        expected = UInt8(ascii: "K")
    case let n:
        expected = UInt8(ascii: "0") + UInt8(n)
    }
    // The computed character must equal the last character as given, else Checksum.
    return expected == s[s.count - 1] ? nil : .checksum
}
// TESTS
func testChecksShortBodyAndKOrZeroCheck() {
    expect("1-9", nil)
    expect("100008-K", nil)
    expect("100002-0", nil)
    expect("100008-k", .characters)
    expect("12.345.678-0", .checksum)
}
