// ==== chile-rol-unico-nacional
// EXAMPLE: "12.345.678-5"
/// One to eight digits and a check digit or K: weights 2 to 7 repeating from the right, 11 minus
/// the sum modulo 11 (11 is 0, 10 is K). Upper case K only.
fn validate_compact(s: &str) -> Result<(), E> {
    let b = s.as_bytes();
    // Character set: every character but the last is a digit (the RUT body), and the last is
    // the check character, a digit or the letter K standing for the value 10.
    let shape = !b.is_empty()
        && b[..b.len() - 1].iter().all(u8::is_ascii_digit)
        && (b[b.len() - 1].is_ascii_digit() || b[b.len() - 1] == b'K');
    // Any other character (a lower-case k included) is reported as Characters.
    if !shape {
        return Err(E::Characters);
    }
    // The body has one to eight digits, so with the check character the length is 2 to 9.
    if !(2..=9).contains(&b.len()) {
        return Err(E::Length);
    }
    // Modulo 11 checksum: walk the body from its rightmost digit leftwards with the weights
    // 2 3 4 5 6 7, starting again at 2 after 7 (i % 6 cycles through the six weights).
    let sum: u32 = digits_of(&s[..s.len() - 1])
        .iter()
        .rev()
        .enumerate()
        .map(|(i, n)| n * (2 + u32::try_from(i % 6).unwrap_or(0)))
        .sum();
    // The check value is 11 minus the remainder. Two values do not fit in one digit: 11 (a
    // remainder of 0) is written 0, and 10 is written K; 1 to 9 are written as that digit.
    let expected = match 11 - sum % 11 {
        11 => b'0',
        10 => b'K',
        n => b'0' + u8::try_from(n).unwrap_or(0),
    };
    // The computed character must equal the last character as given, else Checksum.
    if expected == b[b.len() - 1] { Ok(()) } else { Err(E::Checksum) }
}
// TESTS
#[test]
fn checks_short_body_and_k_or_zero_check() {
    assert_eq!(validate("1-9"), Ok(()));
    assert_eq!(validate("100008-K"), Ok(()));
    assert_eq!(validate("100002-0"), Ok(()));
    assert_eq!(validate("100008-k"), Err(E::Characters));
    assert_eq!(validate("12.345.678-0"), Err(E::Checksum));
}
