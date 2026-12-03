using UserApp.ViewModels;

namespace UserApp.Views;

/// <summary>
/// Displays full event information, filterable sessions, and cloud-backed registration.
/// </summary>
public partial class EventDetailPage : ContentPage
{
    public EventDetailPage(EventDetailViewModel viewModel)
    {
        InitializeComponent();
        BindingContext = viewModel;
    }
}
