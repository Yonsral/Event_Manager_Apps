using UserApp.ViewModels;

namespace UserApp.Views;

/// <summary>
/// Browse and search events page bound to <see cref="EventsViewModel"/>.
/// </summary>
public partial class ExplorePage : ContentPage
{
    public EventsViewModel ViewModel { get; }

    public ExplorePage(EventsViewModel viewModel)
    {
        InitializeComponent();
        ViewModel = viewModel;
        BindingContext = ViewModel;
    }

    protected override async void OnAppearing()
    {
        base.OnAppearing();
        await ViewModel.InitializeAsync();
    }
}
