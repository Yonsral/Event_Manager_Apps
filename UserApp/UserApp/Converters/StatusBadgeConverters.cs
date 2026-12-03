using System.Globalization;

namespace UserApp.Converters;

/// <summary>
/// Maps an event status string (<c>Upcoming</c>, <c>Completed</c>, <c>Cancelled</c>)
/// to its corresponding foreground badge color.
/// </summary>
public sealed class StatusToTextColorConverter : IValueConverter
{
    public object Convert(object? value, Type targetType, object? parameter, CultureInfo culture)
    {
        var status = value?.ToString()?.Trim().ToLowerInvariant();
        return status switch
        {
            "upcoming" => Color.FromArgb("#15803D"),
            "completed" => Color.FromArgb("#475569"),
            "cancelled" or "canceled" => Color.FromArgb("#B91C1C"),
            _ => Color.FromArgb("#1D4ED8")
        };
    }

    public object ConvertBack(object? value, Type targetType, object? parameter, CultureInfo culture)
        => throw new NotSupportedException();
}

/// <summary>
/// Maps an event status string (<c>Upcoming</c>, <c>Completed</c>, <c>Cancelled</c>)
/// to a soft, high-contrast pill background color.
/// </summary>
public sealed class StatusToBackgroundColorConverter : IValueConverter
{
    public object Convert(object? value, Type targetType, object? parameter, CultureInfo culture)
    {
        var status = value?.ToString()?.Trim().ToLowerInvariant();
        return status switch
        {
            "upcoming" => Color.FromArgb("#DCFCE7"),
            "completed" => Color.FromArgb("#E2E8F0"),
            "cancelled" or "canceled" => Color.FromArgb("#FEE2E2"),
            _ => Color.FromArgb("#DBEAFE")
        };
    }

    public object ConvertBack(object? value, Type targetType, object? parameter, CultureInfo culture)
        => throw new NotSupportedException();
}
