// The README's code examples, run as tests so that the README cannot drift from the code.
// Generated from the same snippets as the README.
using System.Linq;
using Xunit;

namespace PublicProjects.Tests;

public class ChileRolUnicoNacionalReadmeTests
{
    /// <summary>README: 1. Validate what the user typed</summary>
    [Fact]
    public void Tutorial1()
    {
        var typed = "12.345.678-5";
        if (ChileRolUnicoNacional.Validate(typed) is null)
        {
            // Accept the value.
        }
        Assert.True(ChileRolUnicoNacional.IsValid(typed));
    }

    /// <summary>README: 2. Tell the user what is wrong</summary>
    [Fact]
    public void Tutorial2()
    {
        static string Message(ChileRolUnicoNacionalError error) => error switch
        {
                ChileRolUnicoNacionalError.Characters => "This number contains characters that are not allowed.",
                ChileRolUnicoNacionalError.Length => "This number has the wrong number of characters.",
                ChileRolUnicoNacionalError.Checksum => "This number looks mistyped: its check digit does not match.",
                ChileRolUnicoNacionalError.Date => "The date of birth in this number is not a real date.",
                ChileRolUnicoNacionalError.Structure => "This number does not follow the issuing rules.",
            _ => "This number is not valid.",
        };

        var error = ChileRolUnicoNacional.Validate("\u00a72.345.678-5");
        Assert.Equal("This number contains characters that are not allowed.", error is { } e ? Message(e) : "");
    }

    /// <summary>README: 3. Keep the validated value</summary>
    [Fact]
    public void Tutorial3()
    {
        static string Record(ChileRolUnicoNacional id) => $"stored {id.Value.Length} characters";

        var id = ChileRolUnicoNacional.Parse("12.345.678-5");
        Assert.Equal("123456785", id.Value);
        Assert.Equal("stored 9 characters", Record(id));
    }

    /// <summary>README: 4. Normalize before storing</summary>
    [Fact]
    public void Tutorial4()
    {
        Assert.Equal("123456785", ChileRolUnicoNacional.Compact("12.345.678-5"));
    }

    /// <summary>README: 5. Check many values at once</summary>
    [Fact]
    public void Tutorial5()
    {
        string[] inputs = ["12.345.678-5", "\u00a72.345.678-5", ""];
        var accepted = inputs.Where(ChileRolUnicoNacional.IsValid).ToArray();
        Assert.Equal(new[] { "12.345.678-5" }, accepted);

        var problems = inputs.Select(ChileRolUnicoNacional.Validate).Where(error => error is not null).ToArray();
        Assert.Equal(2, problems.Length);
    }

    /// <summary>README: 6. Catch an invalid value</summary>
    [Fact]
    public void Tutorial6()
    {
        var thrown = Assert.Throws<ChileRolUnicoNacionalException>(() => ChileRolUnicoNacional.Parse("\u00a72.345.678-5"));
        Assert.Equal(ChileRolUnicoNacionalError.Characters, thrown.Error);
        Assert.False(ChileRolUnicoNacional.TryParse("\u00a72.345.678-5", out _));
    }
}
