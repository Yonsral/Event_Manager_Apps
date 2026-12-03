using UserApp.Models;

namespace UserApp.Services;

/// <summary>
/// Coordinates cloud event loading with local persisted state (favourites and registrations)
/// so all ViewModels share a single consistent in-memory event list.
/// </summary>
public interface IEventRepository
{
    /// <summary>Gets the latest cached events fetched from Firebase.</summary>
    IReadOnlyList<Event> CachedEvents { get; }

    /// <summary>Gets whether events have already been loaded at least once in this session.</summary>
    bool HasLoadedOnce { get; }

    /// <summary>
    /// Loads events from Firebase (or returns cached events when <paramref name="forceRefresh"/> is <c>false</c>
    /// and events are already cached), then hydrates <see cref="Event.IsFavourite"/> and <see cref="Event.IsRegistered"/>.
    /// </summary>
    Task<FirebaseResult<List<Event>>> GetEventsAsync(bool forceRefresh = false, CancellationToken cancellationToken = default);

    /// <summary>
    /// Toggles the favourite status of <paramref name="evt"/> and persists it locally.
    /// </summary>
    void ToggleFavourite(Event evt);

    /// <summary>
    /// Submits an attendee registration to Firebase and updates local state upon success.
    /// </summary>
    Task<FirebaseResult<string>> RegisterForEventAsync(Event evt, string attendeeName, string attendeeEmail, CancellationToken cancellationToken = default);
}
