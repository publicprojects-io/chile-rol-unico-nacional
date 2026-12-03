// Package chile_rol_unico_nacional validates the Unique National Role (RUN) of Chile (Rol Único
// Nacional (RUN)).
//
// Seven or eight digits plus a trailing check character. The check character is computed with a
// Modulus-11 algorithm: each body digit, read right to left, is multiplied by a repeating weight
// sequence 2,3,4,5,6,7; the products are summed; the check value is 11 minus the sum's Modulus-11
// remainder, where a result of 11 maps to 0 and a result of 10 maps to the letter K.
//
// One to eight digits and a check digit or K: weights 2 to 7 repeating from the right, 11 minus the
// sum modulo 11 (11 is 0, 10 is K). Upper case K only.
//
// The rules are tried in order and the first one broken is reported:
//
//   - Characters: a character outside the identifier's alphabet, such as a letter where only digits belong, a lower-case letter, or a symbol.
//   - Length: too few or too many characters once separators are removed.
//   - Checksum: the check digit or check letter does not match the rest of the number, which usually means a typing mistake.
//
// Nothing is repaired: a value is never trimmed to length, padded, re-cased or guessed. A value
// that passes is well formed; it does not prove that the identifier was issued.
//
// This module is the Go twin of the Rust crate chile-rol-unico-nacional: same rules, same error
// kinds, same worked examples. The contract is in spec/index.md.
package chile_rol_unico_nacional

// ErrorKind is why an identifier failed validation: which rule it broke. It implements error,
// and its message never contains any part of the input, so it is safe to log. The kinds are the
// same in every identifier module of this family, and match the Rust crates' Error variants.
type ErrorKind int

// none is the internal "no rule broken" result of the validator; Validate turns it into nil.
const none ErrorKind = -1

const (
	// Characters: Characters that cannot appear in this identifier. For this identifier: a character
	// outside the identifier's alphabet, such as a letter where only digits belong, a lower-case
	// letter, or a symbol.
	Characters ErrorKind = iota

	// Length: The wrong number of characters. For this identifier: too few or too many characters once
	// separators are removed.
	Length

	// Checksum: The check digit or check letter does not match. For this identifier: the check digit
	// or check letter does not match the rest of the number, which usually means a typing mistake.
	Checksum

	// Date: An embedded date of birth that is not a real calendar date. Never reported by this
	// identifier; it exists so that every identifier package has the same error kinds.
	Date

	// Structure: Another structural rule of the scheme (an unassigned prefix, a reserved block, an
	// impossible serial). Never reported by this identifier; it exists so that every identifier
	// package has the same error kinds.
	Structure
)

// Error returns a short lower-case description of the rule, the same text as the Rust crate's
// Display. It never contains any part of the input.
func (k ErrorKind) Error() string {
	switch k {
	case Characters:
		return "characters that cannot appear in this identifier"
	case Length:
		return "the wrong number of characters"
	case Checksum:
		return "the check digit or check letter does not match"
	case Date:
		return "an embedded date that is not a real calendar date"
	case Structure:
		return "a structural rule of the scheme is broken"
	}
	return "unknown error kind"
}

// String returns the kind's name, such as "Checksum".
func (k ErrorKind) String() string {
	switch k {
	case Characters:
		return "Characters"
	case Length:
		return "Length"
	case Checksum:
		return "Checksum"
	case Date:
		return "Date"
	case Structure:
		return "Structure"
	}
	return "ErrorKind(?)"
}

// Validate validates a Unique National Role (RUN) (Chile). The value is first reduced to its
// Compact form; the rules then run in order and the first one broken is returned as an ErrorKind.
// It returns nil when every rule passes. A passing value is well formed; it is not proof that the
// identifier was issued.
func Validate(value string) error {
	// Separators are removed first, then the identifier's own rules run on what remains.
	if k := validateCompact(compactUnchecked(value)); k != none {
		return k
	}
	return nil
}

// IsValid reports whether Validate accepts the identifier.
func IsValid(value string) bool {
	return Validate(value) == nil
}

// Compact returns the form that is validated and stored. The identifier with its separators (space,
// dot, dash, slash) removed; nothing else is touched. It never fails: validation, not
// normalization, decides whether a value is acceptable. Applying it twice gives the same result as
// applying it once.
func Compact(value string) string {
	return compactUnchecked(value)
}

// ChileRolUnicoNacional is a Unique National Role (RUN) (Chile) that has passed Validate, held in
// its Compact form. Make one with Parse; two spellings of one identifier give equal values. The
// zero value holds an empty string and was never validated.
type ChileRolUnicoNacional struct {
	value string
}

// Parse validates the identifier and keeps its Compact form. The error, when not nil, is the
// ErrorKind of the first rule broken.
func Parse(value string) (ChileRolUnicoNacional, error) {
	normalized := compactUnchecked(value)
	if k := validateCompact(normalized); k != none {
		return ChileRolUnicoNacional{}, k
	}
	return ChileRolUnicoNacional{value: normalized}, nil
}

// String returns the Compact form, without separators.
func (id ChileRolUnicoNacional) String() string {
	return id.value
}

// MarshalText returns the Compact form, so encoding/json writes the identifier as a string.
func (id ChileRolUnicoNacional) MarshalText() ([]byte, error) {
	return []byte(id.value), nil
}

// UnmarshalText validates the text as Parse does.
func (id *ChileRolUnicoNacional) UnmarshalText(text []byte) error {
	parsed, err := Parse(string(text))
	if err != nil {
		return err
	}
	*id = parsed
	return nil
}

// ---------------------------------------------------------------------------------------------
// The validator. It receives the compact form and applies the scheme's rules in order,
// returning the first rule broken, or none when every rule passes. It returns exactly what the
// Rust crate's validator returns for the same input.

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

// compactUnchecked removes separators; see Compact.
func compactUnchecked(value string) string {
	return stripSeparators(value)
}

// ---------------------------------------------------------------------------------------------
// Private helpers. Each identifier module carries its own copy of the helpers it uses, so the
// modules share no code and have no dependencies.

// stripSeparators returns the identifier with its separators (space, dot, dash, slash)
// removed; nothing else is touched.
func stripSeparators(value string) string {
	out := make([]byte, 0, len(value))
	for i := 0; i < len(value); i++ {
		switch value[i] {
		case ' ', '.', '-', '/':
		default:
			out = append(out, value[i])
		}
	}
	return string(out)
}

// digitsOf returns the value of each byte of an all-digit string.
func digitsOf(s string) []int {
	digits := make([]int, len(s))
	for i := 0; i < len(s); i++ {
		digits[i] = int(s[i]) - '0'
	}
	return digits
}
