## Steps

The input `s` is the compact form of the value (see [Normalization](format.md#normalization)).

1. **Characters.** `s` must be non-empty, every character except the last must be an ASCII
   digit, and the last character must be an ASCII digit or the upper-case letter `K`; else report
   `Characters`. A lower-case `k` is `Characters`.
2. **Length.** `len(s)` must be 2 to 9 (a body of one to eight digits plus the check
   character), else report `Length`. After step 1 `s` is all ASCII, so bytes and characters
   coincide; a lone `K` or a lone digit is `Length`.
3. **Check character.** Let `body = s[0..len(s) - 1]` and `d = digits_of(body)`. Walk the body
   from its rightmost digit leftwards; the digit at distance `i` from the right (`i = 0` for the
   rightmost) has weight `2 + (i mod 6)`, so the weights run 2 3 4 5 6 7 2 3. Let `n` be 11
   minus (the weighted sum mod 11), a value from 1 to 11. The expected check character is `0`
   when `n` is 11, `K` when `n` is 10, and the digit `n` otherwise. It must equal the last
   character of `s`, else report `Checksum`.
4. Accept.

## Pseudocode

```text
function validate_compact(s):
    if len(s) == 0:
        report Characters                      # Characters
    for each character c in s[0..len(s) - 1]:
        if c is not an ASCII digit:
            report Characters                  # Characters
    last = s[len(s) - 1]
    if last is not an ASCII digit and last != 'K':
        report Characters                      # Characters
    if len(s) < 2 or len(s) > 9:
        report Length                          # Length
    d = digits_of(s[0..len(s) - 1])
    sum = 0
    for i from 0 to len(d) - 1:
        sum = sum + d[len(d) - 1 - i] * (2 + (i mod 6))
    n = 11 - (sum mod 11)
    if n == 11: expected = '0'
    else if n == 10: expected = 'K'
    else: expected = the digit character for n
    if expected != last:
        report Checksum                        # Checksum
    accept
```

## Notes

- The character test is byte-wise: any non-ASCII character (whose UTF-8 bytes are never ASCII
  digits or `K`) fails step 1, so non-ASCII input is always reported as `Characters`, whatever
  its length.
- Leading zeros in the body are allowed and simply contribute 0 to the sum.
- Worked example: `12.345.678-5` compacts to `123456785`; body digits from the right
  8 7 6 5 4 3 2 1 times 2 3 4 5 6 7 2 3 sum to 16 + 21 + 24 + 25 + 24 + 21 + 4 + 3 = 138;
  138 mod 11 = 6; 11 - 6 = 5, matching the last character.
