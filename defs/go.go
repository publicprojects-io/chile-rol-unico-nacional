// ==== chile-rol-unico-nacional
func validateCompact(s string) ErrorKind {
	// Character set: every character but the last is a digit (the RUT body), and the last is
	// the check character, a digit or the letter K standing for the value 10.
	shape := len(s) > 0
	if shape {
		for i := 0; i < len(s)-1; i++ {
			if s[i] < '0' || s[i] > '9' {
				shape = false
			}
		}
		last := s[len(s)-1]
		if !((last >= '0' && last <= '9') || last == 'K') {
			shape = false
		}
	}
	// Any other character (a lower-case k included) is reported as Characters.
	if !shape {
		return Characters
	}
	// The body has one to eight digits, so with the check character the length is 2 to 9.
	if len(s) < 2 || len(s) > 9 {
		return Length
	}
	// Modulo 11 checksum: walk the body from its rightmost digit leftwards with the weights
	// 2 3 4 5 6 7, starting again at 2 after 7 (i % 6 cycles through the six weights).
	body := digitsOf(s[:len(s)-1])
	sum := 0
	for i := 0; i < len(body); i++ {
		sum += body[len(body)-1-i] * (2 + i%6)
	}
	// The check value is 11 minus the remainder. Two values do not fit in one digit: 11 (a
	// remainder of 0) is written 0, and 10 is written K; 1 to 9 are written as that digit.
	var expected byte
	switch n := 11 - sum%11; n {
	case 11:
		expected = '0'
	case 10:
		expected = 'K'
	default:
		expected = byte('0' + n)
	}
	// The computed character must equal the last character as given, else Checksum.
	if expected == s[len(s)-1] {
		return none
	}
	return Checksum
}
// TESTS
func TestChecksShortBodyAndKOrZeroCheck(t *testing.T) {
	expect(t, "1-9", none)
	expect(t, "100008-K", none)
	expect(t, "100002-0", none)
	expect(t, "100008-k", Characters)
	expect(t, "12.345.678-0", Checksum)
}
