// ==== chile-rol-unico-nacional
function validateCompact(s: string): ErrorKind | null {
    // Character set: every character but the last is a digit (the RUT body), and the last is
    // the check character, a digit or the letter K standing for the value 10.
    const last = s.slice(-1);
    const shape = s.length > 0 && /^[0-9]*$/.test(s.slice(0, -1)) && /^[0-9K]$/.test(last);
    // Any other character (a lower-case k included) is reported as Characters.
    if (!shape) return "Characters";
    // The body has one to eight digits, so with the check character the length is 2 to 9.
    if (s.length < 2 || s.length > 9) return "Length";
    // Modulo 11 checksum: walk the body from its rightmost digit leftwards with the weights
    // 2 3 4 5 6 7, starting again at 2 after 7 (i % 6 cycles through the six weights).
    const body = digitsOf(s.slice(0, -1)).reverse();
    let sum = 0;
    body.forEach((n, i) => {
        sum += n * (2 + (i % 6));
    });
    // The check value is 11 minus the remainder. Two values do not fit in one digit: 11 (a
    // remainder of 0) is written 0, and 10 is written K; 1 to 9 are written as that digit.
    const n = 11 - (sum % 11);
    const expected = n === 11 ? "0" : n === 10 ? "K" : String(n);
    // The computed character must equal the last character as given, else Checksum.
    return expected === last ? null : "Checksum";
}
// TESTS
test("checks short body and k or zero check", () => {
    expect(validate("1-9")).toEqual({ valid: true });
    expect(validate("100008-K")).toEqual({ valid: true });
    expect(validate("100002-0")).toEqual({ valid: true });
    expect(validate("100008-k")).toEqual({ valid: false, error: "Characters" });
    expect(validate("12.345.678-0")).toEqual({ valid: false, error: "Checksum" });
});
