// ==== chile-rol-unico-nacional
private static function validateCompact(string $s): ?ErrorKind
{
    $n = strlen($s);
    // Character set: every character but the last is a digit (the RUT body), and the last is
    // the check character, a digit or the letter K standing for the value 10.
    $shape = $n > 0
        && ($n === 1 || self::isDigits(substr($s, 0, $n - 1)))
        && (self::isDigits($s[$n - 1]) || $s[$n - 1] === 'K');
    // Any other character (a lower-case k included) is reported as Characters.
    if (!$shape) {
        return ErrorKind::Characters;
    }
    // The body has one to eight digits, so with the check character the length is 2 to 9.
    if ($n < 2 || $n > 9) {
        return ErrorKind::Length;
    }
    // Modulo 11 checksum: walk the body from its rightmost digit leftwards with the weights
    // 2 3 4 5 6 7, starting again at 2 after 7 (i % 6 cycles through the six weights).
    $body = self::digitsOf(substr($s, 0, $n - 1));
    $sum = 0;
    $count = count($body);
    for ($i = 0; $i < $count; $i++) {
        $sum += $body[$count - 1 - $i] * (2 + $i % 6);
    }
    // The check value is 11 minus the remainder. Two values do not fit in one digit: 11 (a
    // remainder of 0) is written 0, and 10 is written K; 1 to 9 are written as that digit.
    $value = 11 - $sum % 11;
    $expected = match ($value) {
        11 => '0',
        10 => 'K',
        default => chr(0x30 + $value),
    };
    // The computed character must equal the last character as given, else Checksum.
    return $expected === $s[$n - 1] ? null : ErrorKind::Checksum;
}
// TESTS
public function testChecksShortBodyAndKOrZeroCheck(): void
{
    $this->expect('1-9', null);
    $this->expect('100008-K', null);
    $this->expect('100002-0', null);
    $this->expect('100008-k', ErrorKind::Characters);
    $this->expect('12.345.678-0', ErrorKind::Checksum);
}
