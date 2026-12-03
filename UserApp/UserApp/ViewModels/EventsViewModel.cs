using System.Collections.ObjectModel;
using System.Globalization;
using CommunityToolkit.Mvvm.ComponentModel;
using CommunityToolkit.Mvvm.Input;
using CommunityToolkit.Mvvm.Messaging;
using UserApp.Models;
using UserApp.Services;
using UserApp.Views;

namespace UserApp.ViewModels;

/// <summary>
/// ViewModel for the Explore tab (<see cref="ExplorePage"/>).
/// Fetches events from Firebase, supports pull-to-refresh, real-time search by name,
/// <c>DD/MM/YYYY</c> date filtering, favourite toggling, and navigation to <see cref="EventDetailPage"/>.
/// </summary>
public partial class EventsViewModel : BaseViewModel
{
    private readonly IEventRepository _eventRepository;
    private readonly List<Event> _allEvents = [];
    private bool _suppressDateAutoEnable;
    private bool _isNavigating;

    /// <summary>Filtered events currently displayed in the <see cref="CollectionView"/>.</summary>
    [ObservableProperty]
    public partial ObservableCollection<Event> FilteredEvents { get; set; } = [];

    [ObservableProperty]
    public partial string SearchQuery { get; set; } = string.Empty;

    [ObservableProperty]
    public partial DateTime SelectedDate { get; set; } = DateTime.Today;

    [ObservableProperty]
    public partial bool IsDateFilterEnabled { get; set; }

    [ObservableProperty]
    public partial bool IsRefreshing { get; set; }

    [ObservableProperty]
    public partial bool IsOffline { get; set; }

    [ObservableProperty]
    public partial bool IsEmpty { get; set; }

    [ObservableProperty]
    public partial string EmptyStateTitle { get; set; } = "No events available";

    [ObservableProperty]
    public partial string EmptyStateMessage { get; set; } = "Pull down to refresh or clear your active filters.";

    [ObservableProperty]
    public partial string ResultsSummary { get; set; } = string.Empty;

    public EventsViewModel(IEventRepository eventRepository)
    {
        _eventRepository = eventRepository;
        Title = "Explore Events";

        WeakReferenceMessenger.Default.Register<FavoriteChangedMessage>(this, (_, msg) =>
        {
            MainThread.BeginInvokeOnMainThread(() =>
            {
                var match = _allEvents.FirstOrDefault(e => string.Equals(e.Id, msg.Value.EventId, StringComparison.Ordinal));
                if (match is not null)
                    match.IsFavourite = msg.Value.IsFavourite;
            });
        });

        WeakReferenceMessenger.Default.Register<RegistrationChangedMessage>(this, (_, msg) =>
        {
            MainThread.BeginInvokeOnMainThread(() =>
            {
                var match = _allEvents.FirstOrDefault(e => string.Equals(e.Id, msg.Value, StringComparison.Ordinal));
                if (match is not null)
                    match.IsRegistered = true;
            });
        });
    }

    /// <summary>Gets whether any search query or date filter is currently active.</summary>
    public bool HasActiveFilters => !string.IsNullOrWhiteSpace(SearchQuery) || IsDateFilterEnabled;

    /// <summary>Gets the formatted <c>DD/MM/YYYY</c> string of <see cref="SelectedDate"/>.</summary>
    public string SelectedDateDisplay => SelectedDate.ToString("dd/MM/yyyy", CultureInfo.InvariantCulture);

    /// <summary>Gets whether the full-screen error/offline empty card should be displayed.</summary>
    public bool ShowErrorCard => HasError && FilteredEvents.Count == 0 && !IsBusy;

    /// <summary>Gets whether a compact warning banner should be shown above already-cached events.</summary>
    public bool ShowErrorBanner => HasError && FilteredEvents.Count > 0;

    /// <summary>Gets whether the normal empty filter/no-data state should be shown.</summary>
    public bool ShowEmptyCard => IsEmpty && !HasError && !IsBusy;

    partial void OnSearchQueryChanged(string value)
    {
        OnPropertyChanged(nameof(HasActiveFilters));
        ApplyFilters();
    }

    partial void OnSelectedDateChanged(DateTime value)
    {
        OnPropertyChanged(nameof(SelectedDateDisplay));
        if (_suppressDateAutoEnable)
            return;

        if (!IsDateFilterEnabled)
        {
            IsDateFilterEnabled = true;
        }
        else
        {
            ApplyFilters();
        }
    }

    partial void OnIsDateFilterEnabledChanged(bool value)
    {
        OnPropertyChanged(nameof(HasActiveFilters));
        ApplyFilters();
    }

    /// <summary>
    /// Ensures events are loaded when the page first appears.
    /// </summary>
    public async Task InitializeAsync()
    {
        if (!_eventRepository.HasLoadedOnce && !IsBusy)
        {
            await LoadEventsAsync();
        }
    }

    /// <summary>
    /// Loads events from Firebase (or refreshes on retry).
    /// </summary>
    [RelayCommand]
    private async Task LoadEventsAsync()
    {
        if (IsBusy)
            return;

        try
        {
            IsBusy = true;
            HasError = false;
            IsOffline = false;
            ErrorMessage = string.Empty;
            NotifyCardStates();

            var result = await _eventRepository.GetEventsAsync(forceRefresh: true);
            await MainThread.InvokeOnMainThreadAsync(() =>
            {
                IsRefreshing = false;
                ApplyFetchResult(result);
            });
        }
        finally
        {
            await MainThread.InvokeOnMainThreadAsync(() =>
            {
                IsBusy = false;
                IsRefreshing = false;
                NotifyCardStates();
            });
        }
    }

    /// <summary>
    /// Handles pull-to-refresh from <see cref="RefreshView"/>.
    /// </summary>
    [RelayCommand]
    private async Task RefreshEventsAsync()
    {
        try
        {
            HasError = false;
            IsOffline = false;
            ErrorMessage = string.Empty;

            var result = await _eventRepository.GetEventsAsync(forceRefresh: true);
            await MainThread.InvokeOnMainThreadAsync(() =>
            {
                IsRefreshing = false;
                ApplyFetchResult(result);
            });
        }
        finally
        {
            await MainThread.InvokeOnMainThreadAsync(() =>
            {
                IsRefreshing = false;
                NotifyCardStates();
            });
        }
    }

    /// <summary>
    /// Toggles the date filter on/off without changing the selected date.
    /// </summary>
    [RelayCommand]
    private void ToggleDateFilter()
    {
        IsDateFilterEnabled = !IsDateFilterEnabled;
    }

    /// <summary>
    /// Resets both the name search bar and the date filter, restoring all events.
    /// </summary>
    [RelayCommand]
    private void ClearFilters()
    {
        _suppressDateAutoEnable = true;
        try
        {
            SearchQuery = string.Empty;
            SelectedDate = DateTime.Today;
            IsDateFilterEnabled = false;
        }
        finally
        {
            _suppressDateAutoEnable = false;
        }

        ApplyFilters();
    }

    /// <summary>
    /// Marks or unmarks an event as a favourite and persists the choice locally.
    /// </summary>
    [RelayCommand]
    private void ToggleFavourite(Event? item)
    {
        if (item is null)
            return;

        _eventRepository.ToggleFavourite(item);
    }

    /// <summary>
    /// Navigates to <see cref="EventDetailPage"/> passing the tapped <see cref="Event"/>.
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

    private void ApplyFetchResult(FirebaseResult<List<Event>> result)
    {
        if (result.IsSuccess && result.Data is not null)
        {
            HasError = false;
            IsOffline = false;
            ErrorMessage = string.Empty;

            _allEvents.Clear();
            _allEvents.AddRange(result.Data);
            ApplyFilters();
            return;
        }

        HasError = true;
        IsOffline = result.IsOffline;
        ErrorMessage = result.ErrorMessage;
        UpdateEmptyAndSummaryStates();
    }

    private void ApplyFilters()
    {
        IEnumerable<Event> query = _allEvents;

        if (!string.IsNullOrWhiteSpace(SearchQuery))
        {
            var term = SearchQuery.Trim();
            query = query.Where(e =>
                !string.IsNullOrWhiteSpace(e.Name) &&
                e.Name.Contains(term, StringComparison.OrdinalIgnoreCase));
        }

        if (IsDateFilterEnabled)
        {
            var targetDateText = SelectedDate.ToString("dd/MM/yyyy", CultureInfo.InvariantCulture);
            query = query.Where(e =>
                (e.ParsedDate.HasValue && e.ParsedDate.Value.Date == SelectedDate.Date) ||
                string.Equals(e.Date?.Trim(), targetDateText, StringComparison.OrdinalIgnoreCase));
        }

        var results = query.ToList();

        // Replace the collection instance rather than calling Clear() to prevent
        // WinUI CollectionView/RefreshView container teardown NullReferenceExceptions.
        FilteredEvents = new ObservableCollection<Event>(results);

        UpdateEmptyAndSummaryStates();
    }

    private void UpdateEmptyAndSummaryStates()
    {
        IsEmpty = FilteredEvents.Count == 0;

        if (HasActiveFilters && _allEvents.Count > 0)
        {
            EmptyStateTitle = "No matching events";
            EmptyStateMessage = "No events matched your search or date filter. Tap 'Clear Filter' to view all events.";
            ResultsSummary = $"Showing {FilteredEvents.Count} of {_allEvents.Count} events";
        }
        else if (_allEvents.Count == 0)
        {
            EmptyStateTitle = "No events published yet";
            EmptyStateMessage = "Events created in the Admin App will appear here once synced.";
            ResultsSummary = "0 events";
        }
        else
        {
            ResultsSummary = _allEvents.Count == 1
                ? "1 event available"
                : $"{_allEvents.Count} events available";
        }

        NotifyCardStates();
    }

    private void NotifyCardStates()
    {
        OnPropertyChanged(nameof(ShowErrorCard));
        OnPropertyChanged(nameof(ShowErrorBanner));
        OnPropertyChanged(nameof(ShowEmptyCard));
        OnPropertyChanged(nameof(HasActiveFilters));
    }
}
