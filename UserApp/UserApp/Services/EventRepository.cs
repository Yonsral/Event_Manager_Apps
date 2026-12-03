using CommunityToolkit.Mvvm.Messaging;
using UserApp.Models;

namespace UserApp.Services;

/// <summary>
/// Singleton repository unifying <see cref="IFirebaseService"/> cloud data and
/// <see cref="ILocalStorageService"/> user preferences across Explore, Favourites, and Detail ViewModels.
/// </summary>
public sealed class EventRepository : IEventRepository
{
    private readonly IFirebaseService _firebaseService;
    private readonly ILocalStorageService _localStorageService;
    private List<Event> _cachedEvents = [];

    public EventRepository(IFirebaseService firebaseService, ILocalStorageService localStorageService)
    {
        _firebaseService = firebaseService;
        _localStorageService = localStorageService;
    }

    /// <inheritdoc />
    public IReadOnlyList<Event> CachedEvents => _cachedEvents;

    /// <inheritdoc />
    public bool HasLoadedOnce { get; private set; }

    /// <inheritdoc />
    public async Task<FirebaseResult<List<Event>>> GetEventsAsync(bool forceRefresh = false, CancellationToken cancellationToken = default)
    {
        if (!forceRefresh && HasLoadedOnce && _cachedEvents.Count > 0)
        {
            ApplyLocalFlags(_cachedEvents);
            return FirebaseResult<List<Event>>.Success(_cachedEvents);
        }

        var result = await _firebaseService.GetEventsAsync(cancellationToken).ConfigureAwait(false);
        if (result.IsSuccess && result.Data is not null)
        {
            ApplyLocalFlags(result.Data);

            // Sort upcoming events first by parsed date, then remaining events
            var sorted = result.Data
                .OrderByDescending(e => e.IsUpcoming)
                .ThenBy(e => e.ParsedDate ?? DateTime.MaxValue)
                .ThenBy(e => e.Name, StringComparer.OrdinalIgnoreCase)
                .ToList();

            _cachedEvents = sorted;
            HasLoadedOnce = true;

            WeakReferenceMessenger.Default.Send(new EventsRefreshedMessage(true));
            return FirebaseResult<List<Event>>.Success(_cachedEvents);
        }

        WeakReferenceMessenger.Default.Send(new EventsRefreshedMessage(false));
        return result;
    }

    /// <inheritdoc />
    public void ToggleFavourite(Event evt)
    {
        ArgumentNullException.ThrowIfNull(evt);
        var isFav = _localStorageService.ToggleFavourite(evt.Id);
        evt.IsFavourite = isFav;

        // Ensure any matching cached instance reflects the updated state
        var cached = _cachedEvents.FirstOrDefault(e => string.Equals(e.Id, evt.Id, StringComparison.Ordinal));
        if (cached is not null && !ReferenceEquals(cached, evt))
        {
            cached.IsFavourite = isFav;
        }
    }

    /// <inheritdoc />
    public async Task<FirebaseResult<string>> RegisterForEventAsync(
        Event evt,
        string attendeeName,
        string attendeeEmail,
        CancellationToken cancellationToken = default)
    {
        ArgumentNullException.ThrowIfNull(evt);

        var registration = new EventRegistration
        {
            EventId = evt.Id,
            EventName = evt.Name,
            AttendeeName = attendeeName.Trim(),
            AttendeeEmail = attendeeEmail.Trim(),
            RegisteredAt = DateTime.UtcNow.ToString("O")
        };

        var result = await _firebaseService.SubmitRegistrationAsync(registration, cancellationToken).ConfigureAwait(false);
        if (result.IsSuccess)
        {
            _localStorageService.MarkAsRegistered(evt.Id, registration);
            evt.IsRegistered = true;

            var cached = _cachedEvents.FirstOrDefault(e => string.Equals(e.Id, evt.Id, StringComparison.Ordinal));
            if (cached is not null && !ReferenceEquals(cached, evt))
            {
                cached.IsRegistered = true;
            }
        }

        return result;
    }

    private void ApplyLocalFlags(IEnumerable<Event> events)
    {
        foreach (var evt in events)
        {
            evt.IsFavourite = _localStorageService.IsFavourite(evt.Id);
            evt.IsRegistered = _localStorageService.IsRegistered(evt.Id);
        }
    }
}
