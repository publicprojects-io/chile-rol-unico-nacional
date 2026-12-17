<?php

declare(strict_types=1);

namespace PublicProjects\ChileRolUnicoNacional;

use JsonSerializable;
use Stringable;

/**
 * A Unique National Role (RUN) (Chile) that has passed validate(), held in its compact form,
 * together with the static methods that validate one.
 *
 * Rol Único Nacional (RUN) (Chile). One to eight digits and a check digit or K: weights 2 to 7
 * repeating from the right, 11 minus the sum modulo 11 (11 is 0, 10 is K). Upper case K only.
 *
 * The constructor is private: the only ways to make a value are parse() and tryParse(), and both
 * validate first, so holding one proves the value is well formed. Equality uses the compact
 * form, so two spellings of the same identifier are equal.
 *
 * Nothing is repaired: a value is never trimmed to length, padded, re-cased or guessed. A value
 * that passes is well formed; it does not prove that the identifier was issued.
 *
 * This package is the PHP twin of the Rust crate chile-rol-unico-nacional: same rules, same error
 * kinds, same worked examples. The contract is in spec/index.md.
 *
 * ```php
 * ChileRolUnicoNacional::validate('12.345.678-5'); // null
 * ChileRolUnicoNacional::parse('12.345.678-5')->value(); // '123456785'
 * ```
 */
final class ChileRolUnicoNacional implements JsonSerializable, Stringable
{
    private function __construct(private readonly string $value)
    {
    }

    /**
     * Validates a Unique National Role (RUN) (Chile). The value is first reduced to its compact()
     * form; the rules then run in order and the first one broken is returned. The errors this
     * identifier can report, in that order:
     *
     * - ErrorKind::Characters: a character outside the identifier's alphabet, such as a letter where only digits belong, a lower-case letter, or a symbol.
     * - ErrorKind::Length: too few or too many characters once separators are removed.
     * - ErrorKind::Checksum: the check digit or check letter does not match the rest of the number, which usually means a typing mistake.
     *
     * @param string $value the identifier as typed or stored, with or without separators
     * @return ErrorKind|null null when every rule passes, otherwise the first rule broken. A
     *     passing value is well formed; it is not proof that the identifier was issued.
     */
    public static function validate(string $value): ?ErrorKind
    {
        // Separators are removed first, then the identifier's own rules run on what remains.
        return self::validateCompact(self::compactUnchecked($value));
    }

    /**
     * True when validate() accepts the identifier.
     *
     * @param string $value the identifier as typed or stored
     */
    public static function isValid(string $value): bool
    {
        return self::validate($value) === null;
    }

    /**
     * The identifier with its separators (space, dot, dash, slash) removed; nothing else is
     * touched.
     *
     * validate() calls this first, and ChileRolUnicoNacional stores its result. It never fails on a string:
     * validation, not normalization, decides whether a value is acceptable. Applying it twice
     * gives the same result as applying it once.
     *
     * @param string $value the identifier as typed or stored
     */
    public static function compact(string $value): string
    {
        return self::compactUnchecked($value);
    }

    /**
     * Validates the identifier and keeps its compact() form.
     *
     * @param string $value the identifier as typed or stored
     * @throws IdentifierException naming the first rule broken
     */
    public static function parse(string $value): self
    {
        $error = self::validate($value);
        if ($error !== null) {
            throw new IdentifierException($error);
        }
        return new self(self::compactUnchecked($value));
    }

    /**
     * Like parse(), but returns null instead of throwing for an invalid value.
     *
     * @param string $value the identifier as typed or stored
     */
    public static function tryParse(string $value): ?self
    {
        return self::isValid($value) ? new self(self::compactUnchecked($value)) : null;
    }

    /**
     * The identifier in its compact() form.
     */
    public function value(): string
    {
        return $this->value;
    }

    /**
     * True when $other is a ChileRolUnicoNacional holding the same compact form.
     */
    public function equals(mixed $other): bool
    {
        return $other instanceof self && $other->value === $this->value;
    }

    /**
     * The compact() form, without separators.
     */
    public function __toString(): string
    {
        return $this->value;
    }

    /**
     * The compact() form, so json_encode() writes the identifier as a string.
     */
    public function jsonSerialize(): string
    {
        return $this->value;
    }

    // -----------------------------------------------------------------------------------------
    // The validator. It receives the compact form and applies the scheme's rules in order,
    // returning the first rule broken, or null when every rule passes. It returns exactly what
    // the Rust crate's validator returns for the same input.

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

    /**
     * Separators removed; see compact().
     */
    private static function compactUnchecked(string $value): string
    {
        return self::stripSeparators($value);
    }

    // -----------------------------------------------------------------------------------------
    // Private helpers. Each identifier package carries its own copy of the helpers it uses, so
    // the packages share no code and have no dependencies.

    /**
     * The identifier with its separators (space, dot, dash, slash) removed; nothing else is touched.
     */
    private static function stripSeparators(string $value): string
    {
        return str_replace([' ', '.', '-', '/'], '', $value);
    }

    /**
     * True when $s is non-empty and every byte is an ASCII digit.
     */
    private static function isDigits(string $s): bool
    {
        $n = strlen($s);
        if ($n === 0) {
            return false;
        }
        for ($i = 0; $i < $n; $i++) {
            $b = ord($s[$i]);
            if ($b < 0x30 || $b > 0x39) {
                return false;
            }
        }
        return true;
    }

    /**
     * The value of each byte of an all-digit string (any other byte wraps as Rust's u8 does).
     *
     * @return list<int>
     */
    private static function digitsOf(string $s): array
    {
        $digits = [];
        $n = strlen($s);
        for ($i = 0; $i < $n; $i++) {
            $digits[] = (ord($s[$i]) - 0x30) & 0xFF;
        }
        return $digits;
    }
}
