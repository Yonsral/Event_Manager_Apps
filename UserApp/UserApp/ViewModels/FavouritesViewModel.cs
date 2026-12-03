using System.Collections.ObjectModel;
using CommunityToolkit.Mvvm.ComponentModel;
using CommunityToolkit.Mvvm.Input;
using CommunityToolkit.Mvvm.Messaging;
using UserApp.Models;
using UserApp.Services;
using UserApp.Views;

namespace UserApp.ViewModels;

/// <summary>
/// ViewModel for the Favourites tab (<see cref="FavouritesPage"/>).
/// Displays events bookmarked by the user and stays synchronized in real time via
/// <see cref="WeakReferenceMessenger"/> and <see cref="ILocalStorageService"/>.
/// </summary>
public partial class FavouritesViewModel : BaseViewModel
{
    private readonly IEventRepository _eventRepository;
    private readonly ILocalStorageService _localStorageService;
    private bool _isNavigating;

    /// <summary>Collection of events currently marked as favourites.</summary>
    [ObservableProperty]
    public partial ObservableCollection<Event> FavouriteEvents { get; set; } = [];

    [ObservableProperty]
    public partial bool IsRefreshing { get; set; }

    [ObservableProperty]
    public partial bool IsEmpty { get; set; } = true;

    [ObservableProperty]
    public partial string FavouritesSummary { get; set; } = "0 saved events";

    public FavouritesViewModel(IEventRepository eventRepository, ILocalStorageService localStorageService)
    {
        _eventRepository = eventRepository;
        _localStorageService = localStorageService;
        Title = "Favourites";

        WeakReferenceMessenger.Default.Register<FavoriteChangedMessage>(this, (_, _) =>
        {
            MainThread.BeginInvokeOnMainThread(SyncFromRepository);
        });

        WeakReferenceMessenger.Default.Register<EventsRefreshedMessage>(this, (_, _) =>
        {
            MainThread.BeginInvokeOnMainThread(SyncFromRepository);
        });

        WeakReferenceMessenger.Default.Register<RegistrationChangedMessage>(this, (_, msg) =>
        {
            MainThread.BeginInvokeOnMainThread(() =>
            {
                var match = FavouriteEvents.FirstOrDefault(e => string.Equals(e.Id, msg.Value, StringComparison.Ordinal));
                if (match is not null)
                    match.IsRegistered = true;
            });
        });
    }

    /// <summary>
    /// Ensures cached events are loaded and updates the displayed favourites list when the tab appears.
    /// </summary>
    public async Task InitializeAsync()
    {
        if (!_eventRepository.HasLoadedOnce && !IsBusy)
        {
            IsBusy = true;
            try
            {
                var result = await _eventRepository.GetEventsAsync(forceRefresh: false);
                if (!result.IsSuccess)
                {
                    HasError = true;
                    ErrorMessage = result.ErrorMessage;
                }
                else
                {
                    HasError = false;
                    ErrorMessage = string.Empty;
                }
            }
            finally
            {
                IsBusy = false;
            }
        }

        await MainThread.InvokeOnMainThreadAsync(SyncFromRepository);
    }

    /// <summary>
    /// Refreshes events from Firebase and updates the favourites list.
    /// </summary>
    [RelayCommand]
    private async Task RefreshFavouritesAsync()
    {
        try
        {
            HasError = false;
            ErrorMessage = string.Empty;

            var result = await _eventRepository.GetEventsAsync(forceRefresh: true);
            if (!result.IsSuccess)
            {
                HasError = true;
                ErrorMessage = result.ErrorMessage;
            }

            await MainThread.InvokeOnMainThreadAsync(() =>
            {
                IsRefreshing = false;
                SyncFromRepository();
            });
        }
        finally
        {
            await MainThread.InvokeOnMainThreadAsync(() => IsRefreshing = false);
        }
    }

    /// <summary>
    /// Unmarks an event as a favourite and removes it from the Favourites tab.
    /// </summary>
    [RelayCommand]
    private void ToggleFavourite(Event? item)
    {
        if (item is null)
            return;

        _eventRepository.ToggleFavourite(item);
    }

    /// <summary>
    /// Navigates to <see cref="EventDetailPage"/> for the selected favourite event.
    /// </summary>
    [RelayCommand]
    private async Task NavigateToDetailAsync(Event? item)
    {
        if (item is null || _isNavigating || Shell.Current is null)
            return;

        _isNavigating = true;
        try
        {
            await Shell.Current.GoToAsync(
                nameof(EventDetailPage),
                new Dictionary<string, object> { ["Event"] = item });
        }
        catch (Exception ex)
        {
            await Shell.Current.DisplayAlertAsync("Navigation Error", $"Could not open event details: {ex.Message}", "OK");
        }
        finally
        {
            _isNavigating = false;
        }
    }

    /// <summary>
    /// Switches the active Shell tab back to Explore when the user taps the empty-state CTA.
    /// </summary>
    [RelayCommand]
    private async Task GoToExploreAsync()
    {
        await Shell.Current.GoToAsync("//ExplorePage");
    }

    /// <summary>
    /// Rebuilds <see cref="FavouriteEvents"/> from the repository cache using persisted favourite IDs.
    /// </summary>
    public void SyncFromRepository()
    {
        var favouriteIds = _localStorageService.GetFavouriteIds().ToHashSet(StringComparer.Ordinal);
        var matches = _eventRepository.CachedEvents
            .Where(e => favouriteIds.Contains(e.Id))
            .ToList();

        foreach (var evt in matches)
        {
            evt.IsFavourite = true;
            evt.IsRegistered = _localStorageService.IsRegistered(evt.Id);
        }

        FavouriteEvents = new ObservableCollection<Event>(matches);

        IsEmpty = FavouriteEvents.Count == 0;
        FavouritesSummary = FavouriteEvents.Count == 1
            ? "1 saved event"
            : $"{FavouriteEvents.Count} saved events";
    }
}
