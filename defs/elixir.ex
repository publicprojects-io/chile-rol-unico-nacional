# ==== chile-rol-unico-nacional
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
# TESTS
test "checks short body and k or zero check" do
  expect("1-9", :ok)
  expect("100008-K", :ok)
  expect("100002-0", :ok)
  expect("100008-k", :characters)
  expect("12.345.678-0", :checksum)
end
