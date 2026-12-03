using UserApp.ViewModels;

namespace UserApp.Views;

/// <summary>
/// Favourites tab displaying persisted bookmarked events bound to <see cref="FavouritesViewModel"/>.
/// </summary>
public partial class FavouritesPage : ContentPage
{
    public FavouritesViewModel ViewModel { get; }

    public FavouritesPage(FavouritesViewModel viewModel)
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
