# ==== chile-rol-unico-nacional
def validate_compact(s)
  # Character set: every character but the last is a digit (the RUT body), and the last is
  # the check character, a digit or the letter K standing for the value 10. (A non-ASCII
  # character fails here, so from now on s.length is the Rust byte length.)
  shape = s.match?(/\A[0-9]*[0-9K]\z/)
  # Any other character (a lower-case k included) is reported as Characters.
  return :characters unless shape
  # The body has one to eight digits, so with the check character the length is 2 to 9.
  return :length unless s.length.between?(2, 9)

  # Modulo 11 checksum: walk the body from its rightmost digit leftwards with the weights
  # 2 3 4 5 6 7, starting again at 2 after 7 (i % 6 cycles through the six weights).
  sum = digits_of(s[0...-1]).reverse.each_with_index.sum { |n, i| n * (2 + (i % 6)) }
  # The check value is 11 minus the remainder. Two values do not fit in one digit: 11 (a
  # remainder of 0) is written 0, and 10 is written K; 1 to 9 are written as that digit.
  n = 11 - (sum % 11)
  expected =
    case n
    when 11 then "0"
    when 10 then "K"
    else (48 + n).chr
    end
  # The computed character must equal the last character as given, else Checksum.
  expected == s[-1] ? nil : :checksum
end
# TESTS
def test_checks_short_body_and_k_or_zero_check
  assert_kind "1-9", nil
  assert_kind "100008-K", nil
  assert_kind "100002-0", nil
  assert_kind "100008-k", :characters
  assert_kind "12.345.678-0", :checksum
end
