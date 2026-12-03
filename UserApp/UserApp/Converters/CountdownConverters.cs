using System.Globalization;

namespace UserApp.Converters;

/// <summary>
/// Maps live countdown text (<c>"Today!"</c>, <c>"Tomorrow"</c>, <c>"In X days"</c>, <c>"Passed"</c>)
/// to an appropriate pill background color.
/// </summary>
public sealed class CountdownToBackgroundColorConverter : IValueConverter
{
    public object Convert(object? value, Type targetType, object? parameter, CultureInfo culture)
    {
        var text = value?.ToString()?.Trim() ?? string.Empty;
        if (text.Equals("Today!", StringComparison.OrdinalIgnoreCase) ||
            text.Equals("Tomorrow", StringComparison.OrdinalIgnoreCase))
        {
            return Color.FromArgb("#FEF3C7");
        }

        if (text.Equals("Passed", StringComparison.OrdinalIgnoreCase))
        {
            return Color.FromArgb("#F1F5F9");
        }

        return Color.FromArgb("#E0E7FF");
    }

    public object ConvertBack(object? value, Type targetType, object? parameter, CultureInfo culture)
        => throw new NotSupportedException();
}

/// <summary>
/// Maps live countdown text to a high-contrast foreground text color.
/// </summary>
public sealed class CountdownToTextColorConverter : IValueConverter
{
    public object Convert(object? value, Type targetType, object? parameter, CultureInfo culture)
    {
        var text = value?.ToString()?.Trim() ?? string.Empty;
        if (text.Equals("Today!", StringComparison.OrdinalIgnoreCase) ||
            text.Equals("Tomorrow", StringComparison.OrdinalIgnoreCase))
        {
            return Color.FromArgb("#B45309");
        }

        if (text.Equals("Passed", StringComparison.OrdinalIgnoreCase))
        {
            return Color.FromArgb("#64748B");
        }

        return Color.FromArgb("#4338CA");
    }

    public object ConvertBack(object? value, Type targetType, object? parameter, CultureInfo culture)
        => throw new NotSupportedException();
}
