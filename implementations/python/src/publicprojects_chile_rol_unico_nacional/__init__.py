"""
Validate the Unique National Role (RUN) of Chile (Rol Único Nacional (RUN)).

Seven or eight digits plus a trailing check character. The check character is computed with a
Modulus-11 algorithm: each body digit, read right to left, is multiplied by a repeating weight
sequence 2,3,4,5,6,7; the products are summed; the check value is 11 minus the sum's Modulus-11
remainder, where a result of 11 maps to 0 and a result of 10 maps to the letter K.

One to eight digits and a check digit or K: weights 2 to 7 repeating from the right, 11 minus the
sum modulo 11 (11 is 0, 10 is K). Upper case K only.

The rules are tried in order and the first one broken is reported:

- ``CHARACTERS``: a character outside the identifier's alphabet, such as a letter where only digits
  belong, a lower-case letter, or a symbol.
- ``LENGTH``: too few or too many characters once separators are removed.
- ``CHECKSUM``: the check digit or check letter does not match the rest of the number, which usually
  means a typing mistake.

Nothing is repaired: a value is never trimmed to length, padded, re-cased or guessed. A value
that passes is well formed; it does not prove that the identifier was issued.

Example::

    from publicprojects_chile_rol_unico_nacional import (
        ChileRolUnicoNacional,
        validate,
    )

    validate("12.345.678-5")  # None
    number = ChileRolUnicoNacional.parse("12.345.678-5")
    number.value  # "123456785"

This package is the Python twin of the Rust crate chile-rol-unico-nacional: same rules, same error
kinds, same worked examples. The contract is in spec/index.md.
"""

from __future__ import annotations

import enum
import functools
from typing import final

__all__ = [
    "ChileRolUnicoNacional",
    "ErrorKind",
    "IdentifierError",
    "compact",
    "is_valid",
    "validate",
]

__version__ = "0.1.1"


class ErrorKind(enum.Enum):
    """
    Why an identifier failed validation: which rule it broke.

    :func:`validate` reports the first rule broken. The members are the same in every
    identifier package of this family, and match the Rust crates' ``Error`` variants; a
    member's value is the Rust variant name. A member carries no part of the rejected input,
    so it is safe to log.
    """

    #: Characters that cannot appear in this identifier. For this identifier: a character outside
    #: the identifier's alphabet, such as a letter where only digits belong, a lower-case letter, or
    #: a symbol.
    CHARACTERS = "Characters"

    #: The wrong number of characters. For this identifier: too few or too many characters once
    #: separators are removed.
    LENGTH = "Length"

    #: The check digit or check letter does not match. For this identifier: the check digit or check
    #: letter does not match the rest of the number, which usually means a typing mistake.
    CHECKSUM = "Checksum"

    #: An embedded date of birth that is not a real calendar date. Never reported by this
    #: identifier; it exists so that every identifier package has the same error kinds.
    DATE = "Date"

    #: Another structural rule of the scheme (an unassigned prefix, a reserved block, an impossible
    #: serial). Never reported by this identifier; it exists so that every identifier package has
    #: the same error kinds.
    STRUCTURE = "Structure"

    @property
    def description(self) -> str:
        """
        A short lower-case description of the rule, the same text as the Rust crate's
        ``Display``. It never contains any part of the input.
        """
        return _DESCRIPTIONS[self]


_DESCRIPTIONS: dict[ErrorKind, str] = {
    ErrorKind.CHARACTERS: "characters that cannot appear in this identifier",
    ErrorKind.LENGTH: "the wrong number of characters",
    ErrorKind.CHECKSUM: "the check digit or check letter does not match",
    ErrorKind.DATE: "an embedded date that is not a real calendar date",
    ErrorKind.STRUCTURE: "a structural rule of the scheme is broken",
}


class IdentifierError(ValueError):
    """
    Raised by :meth:`ChileRolUnicoNacional.parse` for a value that :func:`validate` rejects.

    Its :attr:`kind` names the rule broken and its message is that rule's
    :attr:`ErrorKind.description`; neither contains any part of the input, so it is safe to log.
    """

    kind: ErrorKind
    """The rule the value broke."""

    def __init__(self, kind: ErrorKind) -> None:
        super().__init__(kind.description)
        self.kind = kind

    def __reduce__(self) -> tuple[type[IdentifierError], tuple[ErrorKind]]:
        return (IdentifierError, (self.kind,))


def _require_str(value: object) -> None:
    """Raise TypeError for a value that is not a string, without echoing the value."""
    if not isinstance(value, str):
        raise TypeError(f"expected str, got {type(value).__name__}")


def validate(value: str) -> ErrorKind | None:
    """
    Validate a Unique National Role (RUN) (Chile). The value is first reduced to its compact form;
    the rules then run in order and the first one broken is returned.

    Returns None when every rule passes. A passing value is well formed; it is not proof that
    the identifier was issued.

    :raises TypeError: if ``value`` is not a ``str``.
    """
    _require_str(value)
    # Separators are removed first, then the identifier's own rules run on what remains.
    return _validate_compact(_compact_unchecked(value))


def is_valid(value: str) -> bool:
    """
    True when :func:`validate` accepts the identifier.

    :raises TypeError: if ``value`` is not a ``str``.
    """
    return validate(value) is None


def compact(value: str) -> str:
    """
    The identifier with its separators (space, dot, dash, slash) removed; nothing else is touched.

    :func:`validate` calls this first, and :class:`ChileRolUnicoNacional` stores its result. It
    never fails on a string: validation, not normalization, decides whether a value is acceptable.
    Applying it twice gives the same result as applying it once.

    :raises TypeError: if ``value`` is not a ``str``.
    """
    _require_str(value)
    return _compact_unchecked(value)


@final
@functools.total_ordering
class ChileRolUnicoNacional:
    """
    A Unique National Role (RUN) (Chile) that has passed validate, held in its compact form.

    One to eight digits and a check digit or K: weights 2 to 7 repeating from the right, 11 minus
    the sum modulo 11 (11 is 0, 10 is K). Upper case K only.

    Constructing one validates first (``ChileRolUnicoNacional(value)`` and :meth:`parse` raise
    :class:`IdentifierError`; :meth:`try_parse` returns None), so holding one proves the value is
    well formed. Instances are immutable. Equality, hashing and ordering use the compact form, so
    two spellings of the same identifier are equal.
    """

    __slots__ = ("_value",)

    _value: str

    def __init__(self, value: str) -> None:
        """
        Validate ``value`` and keep its compact form.

        :raises IdentifierError: naming the first rule broken.
        :raises TypeError: if ``value`` is not a ``str``.
        """
        kind = validate(value)
        if kind is not None:
            raise IdentifierError(kind)
        object.__setattr__(self, "_value", _compact_unchecked(value))

    @classmethod
    def parse(cls, value: str) -> ChileRolUnicoNacional:
        """
        Validate the identifier and keep its compact form.

        :raises IdentifierError: naming the first rule broken.
        :raises TypeError: if ``value`` is not a ``str``.
        """
        return cls(value)

    @classmethod
    def try_parse(cls, value: str) -> ChileRolUnicoNacional | None:
        """
        Like :meth:`parse`, but return None instead of raising for an invalid value.

        :raises TypeError: if ``value`` is not a ``str``.
        """
        return cls(value) if is_valid(value) else None

    @property
    def value(self) -> str:
        """The identifier in its compact form."""
        return self._value

    def __str__(self) -> str:
        """The compact form, without separators."""
        return self._value

    def __repr__(self) -> str:
        return f"ChileRolUnicoNacional({self._value!r})"

    def __eq__(self, other: object) -> bool:
        """True when both hold the same compact form."""
        if not isinstance(other, ChileRolUnicoNacional):
            return NotImplemented
        return self._value == other._value

    def __lt__(self, other: object) -> bool:
        """Orders by the compact form."""
        if not isinstance(other, ChileRolUnicoNacional):
            return NotImplemented
        return self._value < other._value

    def __hash__(self) -> int:
        return hash(self._value)

    def __setattr__(self, name: str, value: object) -> None:
        raise AttributeError("ChileRolUnicoNacional is immutable")

    def __delattr__(self, name: str) -> None:
        raise AttributeError("ChileRolUnicoNacional is immutable")

    def __reduce__(self) -> tuple[type[ChileRolUnicoNacional], tuple[str]]:
        return (ChileRolUnicoNacional, (self._value,))


# ---------------------------------------------------------------------------------------------
# The validator. It receives the compact form and applies the scheme's rules in order,
# returning the first rule broken, or None when every rule passes. It returns exactly what the
# Rust crate's validator returns for the same input.


def _validate_compact(s: str) -> ErrorKind | None:
    # Character set: every character but the last is a digit (the RUT body), and the last is
    # the check character, a digit or the letter K standing for the value 10. (A non-ASCII
    # character fails here, so from now on len(s) is the Rust byte length.)
    shape = (
        s != "" and all("0" <= c <= "9" for c in s[:-1]) and ("0" <= s[-1] <= "9" or s[-1] == "K")
    )
    # Any other character (a lower-case k included) is reported as Characters.
    if not shape:
        return ErrorKind.CHARACTERS
    # The body has one to eight digits, so with the check character the length is 2 to 9.
    if not 2 <= len(s) <= 9:
        return ErrorKind.LENGTH
    # Modulo 11 checksum: walk the body from its rightmost digit leftwards with the weights
    # 2 3 4 5 6 7, starting again at 2 after 7 (i % 6 cycles through the six weights).
    total = sum(n * (2 + i % 6) for i, n in enumerate(reversed(_digits_of(s[:-1]))))
    # The check value is 11 minus the remainder. Two values do not fit in one digit: 11 (a
    # remainder of 0) is written 0, and 10 is written K; 1 to 9 are written as that digit.
    n = 11 - total % 11
    expected = "0" if n == 11 else "K" if n == 10 else chr(48 + n)
    # The computed character must equal the last character as given, else Checksum.
    return None if expected == s[-1] else ErrorKind.CHECKSUM


def _compact_unchecked(value: str) -> str:
    """Separators removed; see compact."""
    return _strip_separators(value)


# ---------------------------------------------------------------------------------------------
# Private helpers. Each identifier package carries its own copy of the helpers it uses, so the
# packages share no code and have no dependencies.


def _strip_separators(value: str) -> str:
    """The identifier with its separators (space, dot, dash, slash) removed; nothing else is
    touched."""
    return "".join(c for c in value if c not in " .-/")


def _digits_of(s: str) -> list[int]:
    """The value of each character of an all-digit string."""
    return [ord(c) - 48 for c in s]
