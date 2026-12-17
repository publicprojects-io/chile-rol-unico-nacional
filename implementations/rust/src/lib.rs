//! # Unique National Role (RUN) — Chile
//!
//! Validate the Unique National Role (RUN) of Chile (Rol Único Nacional (RUN)).
//!
//! Seven or eight digits plus a trailing check character. The check character is computed with a
//! Modulus-11 algorithm: each body digit, read right to left, is multiplied by a repeating weight
//! sequence 2,3,4,5,6,7; the products are summed; the check value is 11 minus the sum's Modulus-11
//! remainder, where a result of 11 maps to 0 and a result of 10 maps to the letter K.
//!
//! **Where to find it:** Printed on the Cédula de Identidad national ID card and required to
//! register with FONASA (Fondo Nacional de Salud), Chile's public health-insurance fund, or a
//! private Isapre.
//!
//! |  |  |
//! |---|---|
//! | Country | Chile, ISO 3166 code `CL` |
//! | Identifier | Unique National Role (RUN) |
//! | Native name | Rol Único Nacional (RUN) |
//! | Check digit | yes, verified by this crate |
//! | Errors this crate can report | [`Error::Characters`], [`Error::Length`], [`Error::Checksum`] |
//!
//! ## Format
//!
//! Seven or eight digits plus a trailing check character. The check character is computed with a
//! Modulus-11 algorithm: each body digit, read right to left, is multiplied by a repeating weight
//! sequence 2,3,4,5,6,7; the products are summed; the check value is 11 minus the sum's Modulus-11
//! remainder, where a result of 11 maps to 0 and a result of 10 maps to the letter K.
//!
//! ## Validation rules
//!
//! One to eight digits and a check digit or K: weights 2 to 7 repeating from the right, 11 minus
//! the sum modulo 11 (11 is 0, 10 is K). Upper case K only.
//!
//! The rules are tried in order and the first one broken is reported:
//!
//! - [`Error::Characters`]: a character outside the identifier's alphabet, such as a letter where only digits belong, a lower-case letter, or a symbol.
//! - [`Error::Length`]: too few or too many characters once separators are removed.
//! - [`Error::Checksum`]: the check digit or check letter does not match the rest of the number, which usually means a typing mistake.
//!
//! A string that breaks a rule is invalid data, so it is reported, never repaired: nothing is
//! trimmed to length, padded, re-cased or guessed. A value that passes is well formed; it does not
//! prove that the identifier was issued, or that it belongs to the person presenting it.
//!
//! ## Normalization
//!
//! The identifier with its separators (space, dot, dash, slash) removed; nothing else is touched.
//! See [`compact`].
//!
//! ## Quick start
//!
//! ```
//! use chile_rol_unico_nacional::{is_valid, validate, Error};
//!
//! assert_eq!(validate("12.345.678-5"), Ok(()));
//! assert!(is_valid("12.345.678-5"));
//! assert_eq!(validate("§2.345.678-5"), Err(Error::Characters));
//! ```
//!
//! ## Handling errors
//!
//! Every [`Error`] variant names the rule that failed, so a form can say exactly what is wrong.
//!
//! ```
//! use chile_rol_unico_nacional::{validate, Error};
//!
//! match validate("12.345.678-5") {
//!     Ok(()) => println!("valid"),
//!     Err(Error::Characters) => println!("characters: {error_text}", error_text = Error::Characters),
//!     Err(Error::Length) => println!("length: {error_text}", error_text = Error::Length),
//!     Err(Error::Checksum) => println!("checksum: {error_text}", error_text = Error::Checksum),
//!     Err(other) => println!("invalid: {other}"),
//! }
//! ```
//!
//! ## Keeping a validated value
//!
//! [`ChileRolUnicoNacional`] holds an identifier that has passed [`validate`], in its [`compact`]
//! form, so code that
//! receives one never needs to validate it again.
//!
//! ```
//! use chile_rol_unico_nacional::ChileRolUnicoNacional;
//!
//! let id: ChileRolUnicoNacional = "12.345.678-5".parse()?;
//! assert_eq!(id.as_str(), "123456785");
//! # Ok::<(), chile_rol_unico_nacional::Error>(())
//! ```
//!
//! ## Worked examples
//!
//! ```
//! use chile_rol_unico_nacional::{validate, Error};
//!
//! assert_eq!(validate("12.345.678-5"), Ok(()));
//! assert_eq!(validate("12.345.678-4"), Err(Error::Checksum));
//! assert_eq!(validate("5"), Err(Error::Length));
//! assert_eq!(validate("12.345.678-k"), Err(Error::Characters));
//! assert_eq!(validate("1-9"), Ok(()));
//! assert_eq!(validate("100008-K"), Ok(()));
//! assert_eq!(validate("100002-0"), Ok(()));
//! assert_eq!(validate("100008-k"), Err(Error::Characters));
//! assert_eq!(validate("12.345.678-0"), Err(Error::Checksum));
//! assert_eq!(validate("§2.345.678-5"), Err(Error::Characters));
//! ```
//!
//! ## Privacy
//!
//! A national identifier is personal data. Validate it where it is entered, store it only where
//! it is needed, and keep it out of logs, URLs and error messages. This crate never logs, stores or
//! transmits anything; [`Error`] values carry no part of the input.
//!
//! ## Specification
//!
//! The contract this crate implements, with every rule and worked example, is in `spec/index.md`
//! in the crate's source. The spec is the source of truth: a change to a rule changes the spec,
//! the code, this documentation and the tests together.
//!
//! ## References
//!
//! - [RUT](https://en.wikipedia.org/wiki/RUT)
//! - Lily Design System `chile-rol-unico-nacional-input` and `chile-rol-unico-nacional-view` components, whose documented format
//!   and validator this crate follows.
//!
#![forbid(unsafe_code)]
#![deny(missing_docs)]
#![deny(clippy::pedantic)]

use core::fmt;
use core::str::FromStr;

/// Why an identifier failed validation: which rule it broke.
///
/// [`validate`] reports the first rule broken. The variants are the same in every identifier
/// crate of this family, so code that handles several identifiers can treat their errors alike.
/// An `Error` carries no part of the rejected input, so it is safe to log.
///
/// # Examples
///
/// ```
/// use chile_rol_unico_nacional::{validate, Error};
///
/// let error = validate("§2.345.678-5").unwrap_err();
/// assert_eq!(error, Error::Characters);
/// assert_eq!(error.to_string(), "characters that cannot appear in this identifier");
/// ```
#[derive(Debug, Clone, Copy, PartialEq, Eq, Hash, PartialOrd, Ord)]
pub enum Error {
    /// Characters that cannot appear in this identifier. This crate reports it for a character
    /// outside the identifier's alphabet, such as a letter where only digits belong, a lower-case
    /// letter, or a symbol.
    ///
    /// ```
    /// assert_eq!(chile_rol_unico_nacional::validate("12.345.678-k"), Err(chile_rol_unico_nacional::Error::Characters));
    /// ```
    Characters,

    /// The wrong number of characters. This crate reports it for too few or too many characters
    /// once separators are removed.
    ///
    /// ```
    /// assert_eq!(chile_rol_unico_nacional::validate("5"), Err(chile_rol_unico_nacional::Error::Length));
    /// ```
    Length,

    /// The check digit or check letter does not match. This crate reports it for the check digit or
    /// check letter does not match the rest of the number, which usually means a typing mistake.
    ///
    /// ```
    /// assert_eq!(chile_rol_unico_nacional::validate("12.345.678-4"), Err(chile_rol_unico_nacional::Error::Checksum));
    /// ```
    Checksum,

    /// An embedded date of birth that is not a real calendar date. This identifier's rules never
    /// report this variant; it exists so that every identifier crate has the same error type.
    Date,

    /// Another structural rule of the scheme (an unassigned prefix, a reserved block, an impossible
    /// serial). This identifier's rules never report this variant; it exists so that every
    /// identifier crate has the same error type.
    Structure,
}

/// Writes a short lower-case description of the rule that failed, suitable for a log line or
/// as the basis of a user-facing message.
impl fmt::Display for Error {
    fn fmt(&self, f: &mut fmt::Formatter<'_>) -> fmt::Result {
        f.write_str(match self {
            Self::Characters => "characters that cannot appear in this identifier",
            Self::Length => "the wrong number of characters",
            Self::Checksum => "the check digit or check letter does not match",
            Self::Date => "an embedded date that is not a real calendar date",
            Self::Structure => "a structural rule of the scheme is broken",
        })
    }
}

/// `Error` is a standard error, so it works with `?`, `Box<dyn std::error::Error>` and error
/// reporting crates.
impl std::error::Error for Error {}

/// Short alias used by the validator below, so that each rule reads `Err(E::Checksum)`.
type E = Error;

/// Validates a Unique National Role (RUN) (Chile).
///
/// One to eight digits and a check digit or K: weights 2 to 7 repeating from the right, 11 minus
/// the sum modulo 11 (11 is 0, 10 is K). Upper case K only.
///
/// The value is first reduced to its [`compact`] form; the rules then run in order and the
/// first one broken is returned.
///
/// # Arguments
///
/// * `value` — the identifier as typed or stored, with or without separators.
///
/// # Returns
///
/// `Ok(())` when every rule passes. A passing value is well formed; it is not proof that the
/// identifier was issued.
///
/// # Errors
///
/// - [`Error::Characters`]: a character outside the identifier's alphabet, such as a letter where only digits belong, a lower-case letter, or a symbol.
/// - [`Error::Length`]: too few or too many characters once separators are removed.
/// - [`Error::Checksum`]: the check digit or check letter does not match the rest of the number, which usually means a typing mistake.
///
/// # Examples
///
/// ```
/// use chile_rol_unico_nacional::{validate, Error};
///
/// assert_eq!(validate("12.345.678-5"), Ok(()));
/// assert_eq!(validate("§2.345.678-5"), Err(Error::Characters));
/// ```
pub fn validate(value: &str) -> Result<(), Error> {
    // Separators are removed first, then the identifier's own rules run on what remains.
    validate_compact(&compact(value))
}

/// True when [`validate`] accepts the identifier.
///
/// Use it where only a yes or no is needed, such as filtering a list; use [`validate`] when the
/// reason for a rejection matters.
///
/// # Examples
///
/// ```
/// use chile_rol_unico_nacional::is_valid;
///
/// assert!(is_valid("12.345.678-5"));
/// assert!(!is_valid(""));
/// ```
#[must_use]
pub fn is_valid(value: &str) -> bool {
    validate(value).is_ok()
}

/// A Unique National Role (RUN) (Chile) that has passed [`validate`], held in its
/// [`compact`] form.
///
/// The only ways to make one are [`ChileRolUnicoNacional::parse`], [`str::parse`] and [`TryFrom<&str>`], and each
/// validates first, so holding a `ChileRolUnicoNacional` proves the value is well formed. Equality, ordering
/// and hashing use the compact form, so two spellings of the same identifier compare equal.
///
/// # Examples
///
/// ```
/// use chile_rol_unico_nacional::ChileRolUnicoNacional;
///
/// let id: ChileRolUnicoNacional = "12.345.678-5".parse()?;
/// assert_eq!(id.as_str(), "123456785");
/// assert_eq!(id.to_string(), "123456785");
/// # Ok::<(), chile_rol_unico_nacional::Error>(())
/// ```
#[derive(Debug, Clone, PartialEq, Eq, Hash, PartialOrd, Ord)]
pub struct ChileRolUnicoNacional(String);

impl ChileRolUnicoNacional {
    /// Validates the identifier and keeps its [`compact`] form.
    ///
    /// # Errors
    ///
    /// The first rule the identifier breaks, as an [`Error`]; see [`validate`].
    ///
    /// # Examples
    ///
    /// ```
    /// use chile_rol_unico_nacional::{ChileRolUnicoNacional, Error};
    ///
    /// assert!(ChileRolUnicoNacional::parse("12.345.678-5").is_ok());
    /// assert_eq!(ChileRolUnicoNacional::parse("§2.345.678-5"), Err(Error::Characters));
    /// ```
    pub fn parse(value: &str) -> Result<Self, Error> {
        let normalized = compact(value);
        validate_compact(&normalized)?;
        Ok(Self(normalized))
    }

    /// The identifier in its [`compact`] form.
    ///
    /// # Examples
    ///
    /// ```
    /// let id = chile_rol_unico_nacional::ChileRolUnicoNacional::parse("12.345.678-5").unwrap();
    /// assert_eq!(id.as_str(), "123456785");
    /// ```
    #[must_use]
    pub fn as_str(&self) -> &str {
        &self.0
    }

    /// The identifier in its [`compact`] form, as an owned string.
    ///
    /// # Examples
    ///
    /// ```
    /// let id = chile_rol_unico_nacional::ChileRolUnicoNacional::parse("12.345.678-5").unwrap();
    /// assert_eq!(id.into_string(), "123456785");
    /// ```
    #[must_use]
    pub fn into_string(self) -> String {
        self.0
    }
}

/// Parses with [`ChileRolUnicoNacional::parse`], so `"...".parse::<ChileRolUnicoNacional>()` validates.
impl FromStr for ChileRolUnicoNacional {
    type Err = Error;

    fn from_str(value: &str) -> Result<Self, Error> {
        Self::parse(value)
    }
}

/// Converts with [`ChileRolUnicoNacional::parse`], so `ChileRolUnicoNacional::try_from("...")` validates.
impl TryFrom<&str> for ChileRolUnicoNacional {
    type Error = Error;

    fn try_from(value: &str) -> Result<Self, Error> {
        Self::parse(value)
    }
}

/// Writes the [`compact`] form, without separators.
impl fmt::Display for ChileRolUnicoNacional {
    fn fmt(&self, f: &mut fmt::Formatter<'_>) -> fmt::Result {
        f.write_str(&self.0)
    }
}

/// Borrows the [`compact`] form.
impl AsRef<str> for ChileRolUnicoNacional {
    fn as_ref(&self) -> &str {
        &self.0
    }
}

/// The identifier with its separators (space, dot, dash, slash) removed; nothing else is touched.
///
/// [`validate`] calls this first, and [`ChileRolUnicoNacional`] stores its result. It never fails and never
/// panics: validation, not normalization, decides whether the value is acceptable. Applying it
/// twice gives the same result as applying it once.
///
/// # Examples
///
/// ```
/// assert_eq!(chile_rol_unico_nacional::compact("12.345.678-5"), "123456785");
/// ```
#[must_use]
pub fn compact(value: &str) -> String {
    strip_separators(value)
}

// ---------------------------------------------------------------------------------------------
// The validator. It receives the compact form and applies the scheme's rules in order,
// returning the first rule broken. Every slice it takes is preceded by a character or
// length check, so slicing never splits a multi-byte character and never panics.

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
    if expected == b[b.len() - 1] {
        Ok(())
    } else {
        Err(E::Checksum)
    }
}

// ---------------------------------------------------------------------------------------------
// Private helpers. Each identifier crate carries its own copy of the helpers it uses, so the
// crates share no code and have no dependencies.

/// The identifier with its separators (space, dot, dash, slash) removed; nothing else is touched.
fn strip_separators(value: &str) -> String {
    value
        .chars()
        .filter(|c| !matches!(c, ' ' | '.' | '-' | '/'))
        .collect()
}

/// The value of each character of an all-digit string.
fn digits_of(s: &str) -> Vec<u32> {
    s.bytes().map(|b| u32::from(b.wrapping_sub(b'0'))).collect()
}

/// The README's code examples, compiled and run as doctests so that the README cannot drift
/// from the code.
#[cfg(doctest)]
#[doc = include_str!("../README.md")]
pub struct ReadmeDoctests;

#[cfg(test)]
mod tests {
    use super::*;

    /// The documented example is valid, and every constructor agrees with `validate`.
    #[test]
    fn example_is_valid() {
        assert_eq!(validate("12.345.678-5"), Ok(()));
        assert!(is_valid("12.345.678-5"));
        let id = ChileRolUnicoNacional::parse("12.345.678-5").unwrap();
        assert_eq!(id.as_str(), compact("12.345.678-5"));
        assert_eq!(id.as_str(), "123456785");
        assert_eq!(id.to_string(), id.as_ref());
        assert_eq!(
            ChileRolUnicoNacional::try_from("12.345.678-5"),
            Ok(id.clone())
        );
        assert_eq!(
            "12.345.678-5".parse::<ChileRolUnicoNacional>(),
            Ok(id.clone())
        );
        assert_eq!(id.into_string(), compact("12.345.678-5"));
    }

    /// Every worked example in the spec gives the documented result.
    #[test]
    fn worked_examples() {
        assert_eq!(validate("12.345.678-5"), Ok(()));
        assert_eq!(validate("12.345.678-4"), Err(E::Checksum));
        assert_eq!(validate("5"), Err(E::Length));
        assert_eq!(validate("12.345.678-k"), Err(E::Characters));
        assert_eq!(validate("1-9"), Ok(()));
        assert_eq!(validate("100008-K"), Ok(()));
        assert_eq!(validate("100002-0"), Ok(()));
        assert_eq!(validate("100008-k"), Err(E::Characters));
        assert_eq!(validate("12.345.678-0"), Err(E::Checksum));
        assert_eq!(validate("§2.345.678-5"), Err(E::Characters));
    }

    /// Invariant: `compact` is idempotent, and validating a value or its compact form agrees.
    #[test]
    fn compact_is_idempotent() {
        for (value, _) in WORKED {
            let once = compact(value);
            assert_eq!(compact(&once), once);
            assert_eq!(validate(value), validate(&once));
        }
    }

    /// Invariant: validation is total. No input panics, including multi-byte characters at
    /// every position and strings of every length up to well past the identifier's.
    #[test]
    fn never_panics() {
        let example: Vec<char> = "12.345.678-5".chars().collect();
        for i in 0..example.len() {
            for replacement in ['é', '€', '𝟘', '\u{0}', 'a', 'Z', '-', ' '] {
                let mut chars = example.clone();
                chars[i] = replacement;
                let value: String = chars.iter().collect();
                let _ = validate(&value);
                let _ = compact(&value);
            }
        }
        // A two-byte character in place of two one-byte characters keeps the byte length the
        // same, which catches a validator that checks the length in bytes and then slices.
        for i in 0..example.len().saturating_sub(1) {
            for replacement in ['é', 'ß', 'Ñ'] {
                let mut chars = example.clone();
                chars[i] = replacement;
                chars.remove(i + 1);
                let _ = validate(&chars.iter().collect::<String>());
            }
        }
        for n in 0..40 {
            for c in ['0', '9', 'A', 'é', '€', '§'] {
                let _ = validate(&c.to_string().repeat(n));
            }
        }
    }

    /// Invariant: an `Error` displays as a fixed description and never echoes the input.
    #[test]
    fn errors_do_not_echo_input() {
        let error = validate("§2.345.678-5").unwrap_err();
        assert_eq!(error, E::Characters);
        assert!(!error.to_string().contains('§'));
        assert_eq!(
            E::Checksum.to_string(),
            "the check digit or check letter does not match"
        );
    }

    /// The worked examples, shared by the tests above.
    const WORKED: &[(&str, Result<(), Error>)] = &[
        ("12.345.678-5", Ok(())),
        ("12.345.678-4", Err(Error::Checksum)),
        ("5", Err(Error::Length)),
        ("12.345.678-k", Err(Error::Characters)),
        ("1-9", Ok(())),
        ("100008-K", Ok(())),
        ("100002-0", Ok(())),
        ("100008-k", Err(Error::Characters)),
        ("12.345.678-0", Err(Error::Checksum)),
        ("§2.345.678-5", Err(Error::Characters)),
    ];

    /// The `WORKED` table and the assertions in `worked_examples` agree.
    #[test]
    fn worked_table() {
        for (value, expected) in WORKED {
            assert_eq!(validate(value), *expected, "{value}");
        }
    }

    #[test]
    fn checks_short_body_and_k_or_zero_check() {
        assert_eq!(validate("1-9"), Ok(()));
        assert_eq!(validate("100008-K"), Ok(()));
        assert_eq!(validate("100002-0"), Ok(()));
        assert_eq!(validate("100008-k"), Err(E::Characters));
        assert_eq!(validate("12.345.678-0"), Err(E::Checksum));
    }
}
