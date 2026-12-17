// ==== chile-rol-unico-nacional
private static E? ValidateCompact(string s)
{
    // Character set: every character but the last is a digit (the RUT body), and the last is
    // the check character, a digit or the letter K standing for the value 10.
    var shape = s.Length > 0
        && (s.Length == 1 || IsDigits(s[..^1]))
        && (s[^1] is (>= '0' and <= '9') or 'K');
    // Any other character (a lower-case k included) is reported as Characters.
    if (!shape)
    {
        return E.Characters;
    }
    // The body has one to eight digits, so with the check character the length is 2 to 9.
    if (s.Length < 2 || s.Length > 9)
    {
        return E.Length;
    }
    // Modulo 11 checksum: walk the body from its rightmost digit leftwards with the weights
    // 2 3 4 5 6 7, starting again at 2 after 7 (i % 6 cycles through the six weights).
    var body = DigitsOf(s[..^1]);
    var sum = 0;
    for (var i = 0; i < body.Length; i++)
    {
        sum += body[body.Length - 1 - i] * (2 + (i % 6));
    }
    // The check value is 11 minus the remainder. Two values do not fit in one digit: 11 (a
    // remainder of 0) is written 0, and 10 is written K; 1 to 9 are written as that digit.
    var n = 11 - (sum % 11);
    var expected = n switch
    {
        11 => '0',
        10 => 'K',
        _ => (char)('0' + n),
    };
    // The computed character must equal the last character as given, else Checksum.
    return expected == s[^1] ? null : E.Checksum;
}
// TESTS
/// <summary>Checks short body and k or zero check.</summary>
[Fact]
public void ChecksShortBodyAndKOrZeroCheck()
{
    Assert.Null(Id.Validate("1-9"));
    Assert.Null(Id.Validate("100008-K"));
    Assert.Null(Id.Validate("100002-0"));
    Assert.Equal(E.Characters, Id.Validate("100008-k"));
    Assert.Equal(E.Checksum, Id.Validate("12.345.678-0"));
}
