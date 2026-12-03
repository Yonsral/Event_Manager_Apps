using System.Globalization;

namespace UserApp.Converters;

/// <summary>
/// Converts a boolean <c>IsFavourite</c> flag into the corresponding SVG-generated heart image resource.
/// </summary>
public sealed class FavouriteToIconConverter : IValueConverter
{
    public object Convert(object? value, Type targetType, object? parameter, CultureInfo culture)
        => value is true ? "heart_filled.png" : "heart_outline.png";

    public object ConvertBack(object? value, Type targetType, object? parameter, CultureInfo culture)
        => throw new NotSupportedException();
}

/// <summary>
/// Negates a boolean value for XAML visibility or enabled-state bindings.
/// </summary>
public sealed class InverseBoolConverter : IValueConverter
{
    public object Convert(object? value, Type targetType, object? parameter, CultureInfo culture)
        => value is bool b ? !b : true;

    public object ConvertBack(object? value, Type targetType, object? parameter, CultureInfo culture)
        => value is bool b ? !b : false;
}

/// <summary>
/// Converts <c>IsFavourite</c> into a descriptive label for action buttons.
/// </summary>
public sealed class FavouriteToLabelConverter : IValueConverter
{
    public object Convert(object? value, Type targetType, object? parameter, CultureInfo culture)
        => value is true ? "Saved in Favourites" : "Add to Favourites";

    public object ConvertBack(object? value, Type targetType, object? parameter, CultureInfo culture)
        => throw new NotSupportedException();
}
