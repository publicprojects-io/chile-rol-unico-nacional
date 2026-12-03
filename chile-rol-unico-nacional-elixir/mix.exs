defmodule PublicProjects.ChileRolUnicoNacional.MixProject do
  use Mix.Project

  @version "0.1.0"
  @source_url "https://github.com/publicprojects-io/chile-rol-unico-nacional-with-elixir"

  def project do
    [
      app: :chile_rol_unico_nacional,
      version: @version,
      elixir: "~> 1.15",
      start_permanent: Mix.env() == :prod,
      deps: [],
      name: "chile-rol-unico-nacional-with-elixir",
      description:
        "Validate the Unique National Role (RUN) of Chile: format, embedded date and check digit where published.",
      source_url: @source_url,
      homepage_url: @source_url,
      package: package(),
      docs: docs()
    ]
  end

  def application do
    [extra_applications: []]
  end

  defp package do
    [
      licenses: [
        "MIT",
        "Apache-2.0",
        "BSD-3-Clause",
        "GPL-2.0-only",
        "GPL-3.0-only",
        "OGL-UK-3.0",
        "CC-BY-SA-4.0"
      ],
      maintainers: ["Joel Parker Henderson"],
      links: %{"GitHub" => @source_url},
      files: ~w(lib spec mix.exs .formatter.exs README.md LICENSE.md LICENSES)
    ]
  end

  defp docs do
    [
      main: "readme",
      extras: ["README.md", "spec/index.md", "LICENSE.md"],
      source_ref: "v#{@version}",
      source_url: @source_url
    ]
  end
end
