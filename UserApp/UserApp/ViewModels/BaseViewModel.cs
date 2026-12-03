using CommunityToolkit.Mvvm.ComponentModel;

namespace UserApp.ViewModels;

/// <summary>
/// Base ViewModel providing common busy, error, and page title state properties
/// powered by <see cref="ObservableObject"/> from <c>CommunityToolkit.Mvvm</c>.
/// </summary>
public abstract partial class BaseViewModel : ObservableObject
{
    [ObservableProperty]
    [NotifyPropertyChangedFor(nameof(IsNotBusy))]
    public partial bool IsBusy { get; set; }

    [ObservableProperty]
    public partial string Title { get; set; } = string.Empty;

    [ObservableProperty]
    public partial string ErrorMessage { get; set; } = string.Empty;

    [ObservableProperty]
    public partial bool HasError { get; set; }

    /// <summary>Gets the inverse of <see cref="IsBusy"/> for XAML enabled/visibility bindings.</summary>
    public bool IsNotBusy => !IsBusy;
}
