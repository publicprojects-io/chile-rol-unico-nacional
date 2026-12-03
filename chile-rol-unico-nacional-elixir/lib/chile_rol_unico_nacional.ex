defmodule PublicProjects.ChileRolUnicoNacional do
  @moduledoc ~S"""
  Validates the Unique National Role (RUN) of Chile (Rol Único Nacional (RUN)).

  Seven or eight digits plus a trailing check character. The check character is computed with a
  Modulus-11 algorithm: each body digit, read right to left, is multiplied by a repeating weight
  sequence 2,3,4,5,6,7; the products are summed; the check value is 11 minus the sum's Modulus-11
  remainder, where a result of 11 maps to 0 and a result of 10 maps to the letter K.

  One to eight digits and a check digit or K: weights 2 to 7 repeating from the right, 11 minus
  the sum modulo 11 (11 is 0, 10 is K). Upper case K only.

  The rules are tried in order and the first one broken is reported:

  * `:characters`: a character outside the identifier's alphabet, such as a letter where only
    digits belong, a lower-case letter, or a symbol.
  * `:length`: too few or too many characters once separators are removed.
  * `:checksum`: the check digit or check letter does not match the rest of the number, which
    usually means a typing mistake.

  Nothing is repaired: a value is never trimmed to length, padded, re-cased or guessed. A value
  that passes is well formed; it does not prove that the identifier was issued.

  ## Examples

      iex> PublicProjects.ChileRolUnicoNacional.validate("12.345.678-5")
      :ok
      iex> PublicProjects.ChileRolUnicoNacional.validate("§2.345.678-5")
      {:error, :characters}
      iex> PublicProjects.ChileRolUnicoNacional.compact("12.345.678-5")
      "123456785"

  This module is the Elixir twin of the Rust crate `chile-rol-unico-nacional`: same rules, same
  error kinds, same worked examples. The contract is in `spec/index.md`.
  """

  @enforce_keys [:value]
  defstruct [:value]

  @typedoc """
  A Unique National Role (RUN) (Chile) that has passed `validate/1`, held in its compact form.
  Make one with `parse/1` or `parse!/1`; two spellings of one identifier give equal structs.
  """
  @type t :: %__MODULE__{value: String.t()}

  @typedoc """
  Why an identifier failed validation: which rule it broke. The kinds are the same in every
  identifier package of this family, and match the Rust crates' `Error` variants:

  * `:characters`: Characters that cannot appear in this identifier. For this identifier: a
    character outside the identifier's alphabet, such as a letter where only digits belong, a
    lower-case letter, or a symbol.
  * `:length`: The wrong number of characters. For this identifier: too few or too many characters
    once separators are removed.
  * `:checksum`: The check digit or check letter does not match. For this identifier: the check
    digit or check letter does not match the rest of the number, which usually means a typing
    mistake.
  * `:date`: An embedded date of birth that is not a real calendar date. Never reported by this
    identifier; it exists so that every identifier package has the same error kinds.
  * `:structure`: Another structural rule of the scheme (an unassigned prefix, a reserved block,
    an impossible serial). Never reported by this identifier; it exists so that every identifier
    package has the same error kinds.
  """
  @type kind :: :characters | :length | :checksum | :date | :structure

  defmodule Error do
    @moduledoc """
    Raised by `PublicProjects.ChileRolUnicoNacional.parse!/1` when a value fails validation. The
    `:kind` field is the rule broken; the message is
    `PublicProjects.ChileRolUnicoNacional.describe(kind)` and never contains any part of the
    input, so it is safe to log.
    """
    defexception [:kind]

    @type t :: %__MODULE__{kind: PublicProjects.ChileRolUnicoNacional.kind()}

    @impl true
    def message(%__MODULE__{kind: kind}), do: PublicProjects.ChileRolUnicoNacional.describe(kind)
  end

  @doc ~S"""
  Validates a Unique National Role (RUN) (Chile). The value is first reduced to its compact form;
  the rules then run in order and the first one broken is returned as `{:error, kind}`. Returns
  `:ok` when every rule passes. A passing value is well formed; it is not proof that the
  identifier was issued.

  ## Examples

      iex> PublicProjects.ChileRolUnicoNacional.validate("12.345.678-5")
      :ok
      iex> PublicProjects.ChileRolUnicoNacional.validate("§2.345.678-5")
      {:error, :characters}
  """
  @spec validate(String.t()) :: :ok | {:error, kind()}
  def validate(value) when is_binary(value) do
    # Separators are removed first, then the identifier's own rules run on what remains.
    validate_compact(compact_unchecked(value))
  end

  @doc ~S"""
  Returns `true` when `validate/1` accepts the identifier.

  ## Examples

      iex> PublicProjects.ChileRolUnicoNacional.valid?("12.345.678-5")
      true
      iex> PublicProjects.ChileRolUnicoNacional.valid?("")
      false
  """
  @spec valid?(String.t()) :: boolean()
  def valid?(value) when is_binary(value), do: validate(value) == :ok

  @doc ~S"""
  Returns the form that is validated and stored. The identifier with its separators (space, dot,
  dash, slash) removed; nothing else is touched. It never fails: validation, not normalization,
  decides whether a value is acceptable. Applying it twice gives the same result as applying it
  once.

  ## Examples

      iex> PublicProjects.ChileRolUnicoNacional.compact("12.345.678-5")
      "123456785"
  """
  @spec compact(String.t()) :: String.t()
  def compact(value) when is_binary(value), do: compact_unchecked(value)

  @doc ~S"""
  Returns the fixed, lower-case description of an error kind, the same text as the Rust crate's
  `Display`. It never contains any part of the input.

  ## Examples

      iex> PublicProjects.ChileRolUnicoNacional.describe(:checksum)
      "the check digit or check letter does not match"
  """
  @spec describe(kind()) :: String.t()
  def describe(:characters), do: "characters that cannot appear in this identifier"

  def describe(:length), do: "the wrong number of characters"

  def describe(:checksum), do: "the check digit or check letter does not match"

  def describe(:date), do: "an embedded date that is not a real calendar date"

  def describe(:structure), do: "a structural rule of the scheme is broken"

  @doc ~S"""
  Validates the identifier and keeps its compact form in a `PublicProjects.ChileRolUnicoNacional` struct.

  ## Examples

      iex> PublicProjects.ChileRolUnicoNacional.parse("12.345.678-5")
      {:ok, %PublicProjects.ChileRolUnicoNacional{value: "123456785"}}
      iex> PublicProjects.ChileRolUnicoNacional.parse("§2.345.678-5")
      {:error, :characters}
  """
  @spec parse(String.t()) :: {:ok, t()} | {:error, kind()}
  def parse(value) when is_binary(value) do
    case validate(value) do
      :ok -> {:ok, %__MODULE__{value: compact_unchecked(value)}}
      {:error, kind} -> {:error, kind}
    end
  end

  @doc ~S"""
  Like `parse/1`, but returns the struct itself and raises `PublicProjects.ChileRolUnicoNacional.Error` when the value
  is not valid.

  ## Examples

      iex> to_string(PublicProjects.ChileRolUnicoNacional.parse!("12.345.678-5"))
      "123456785"
      iex> PublicProjects.ChileRolUnicoNacional.parse!("§2.345.678-5")
      ** (PublicProjects.ChileRolUnicoNacional.Error) characters that cannot appear in this identifier
  """
  @spec parse!(String.t()) :: t()
  def parse!(value) when is_binary(value) do
    case parse(value) do
      {:ok, id} -> id
      {:error, kind} -> raise Error, kind: kind
    end
  end

  defimpl String.Chars do
    def to_string(%{value: value}), do: value
  end

  # -------------------------------------------------------------------------------------------
  # The validator. It receives the compact form and applies the scheme's rules in order,
  # returning the first rule broken as {:error, kind}, or :ok when every rule passes. It
  # returns exactly what the Rust crate's validator returns for the same input.

  defp validate_compact(s) do
    n = byte_size(s)
    # Character set: every character but the last is a digit (the RUT body), and the last is
    # the check character, a digit or the letter K standing for the value 10.
    shape =
      n > 0 and
        Enum.all?(:binary.bin_to_list(binary_part(s, 0, n - 1)), &(&1 in ?0..?9)) and
        (:binary.at(s, n - 1) in ?0..?9 or :binary.at(s, n - 1) == ?K)

    cond do
      # Any other character (a lower-case k included) is reported as Characters.
      not shape ->
        {:error, :characters}

      # The body has one to eight digits, so with the check character the length is 2 to 9.
      n < 2 or n > 9 ->
        {:error, :length}

      true ->
        # Modulo 11 checksum: walk the body from its rightmost digit leftwards with the weights
        # 2 3 4 5 6 7, starting again at 2 after 7 (i % 6 cycles through the six weights).
        sum =
          digits_of(binary_part(s, 0, n - 1))
          |> Enum.reverse()
          |> Enum.with_index()
          |> Enum.map(fn {d, i} -> d * (2 + rem(i, 6)) end)
          |> Enum.sum()

        # The check value is 11 minus the remainder. Two values do not fit in one digit: 11 (a
        # remainder of 0) is written 0, and 10 is written K; 1 to 9 are written as that digit.
        expected =
          case 11 - rem(sum, 11) do
            11 -> ?0
            10 -> ?K
            v -> ?0 + v
          end

        # The computed character must equal the last character as given, else Checksum.
        if expected == :binary.at(s, n - 1), do: :ok, else: {:error, :checksum}
    end
  end

  # Removes separators; see compact/1.
  defp compact_unchecked(value) do
    strip_separators(value)
  end

  # -------------------------------------------------------------------------------------------
  # Private helpers. Each identifier package carries its own copy of the helpers it uses, so
  # the packages share no code and have no dependencies.

  # The identifier with its separators (space, dot, dash, slash) removed; nothing else is touched.
  # The separators are ASCII, so working on bytes leaves every multi-byte character intact.
  defp strip_separators(value) do
    for <<b <- value>>, b not in [?\s, ?., ?-, ?/], into: "", do: <<b>>
  end

  # The value of each byte of an all-digit string, as a list.
  defp digits_of(s) do
    for <<b <- s>>, do: rem(b + 208, 256)
  end
end
