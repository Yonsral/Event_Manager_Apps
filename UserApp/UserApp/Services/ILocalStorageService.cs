using UserApp.Models;

namespace UserApp.Services;

/// <summary>
/// Persists user-specific local state (favourite event IDs and local event registrations)
/// across app restarts using <see cref="Microsoft.Maui.Storage.Preferences"/>.
/// </summary>
public interface ILocalStorageService
{
    /// <summary>Returns all persisted favourite event IDs.</summary>
    IReadOnlyCollection<string> GetFavouriteIds();

    /// <summary>Checks whether the specified event ID is currently marked as a favourite.</summary>
    bool IsFavourite(string eventId);

    /// <summary>
    /// Toggles the favourite state of an event ID, persists the updated JSON list to
    /// <see cref="Preferences"/>, and broadcasts <see cref="FavoriteChangedMessage"/>.
    /// </summary>
    bool ToggleFavourite(string eventId);

    /// <summary>Returns all locally recorded registered event IDs.</summary>
    IReadOnlyCollection<string> GetRegisteredIds();

    /// <summary>Checks whether the user has registered for the specified event ID.</summary>
    bool IsRegistered(string eventId);

    /// <summary>
    /// Marks an event as registered locally in <see cref="Preferences"/> and broadcasts
    /// <see cref="RegistrationChangedMessage"/>.
    /// </summary>
    void MarkAsRegistered(string eventId, EventRegistration? registration = null);

    /// <summary>Retrieves the saved local registration details for an event, if available.</summary>
    EventRegistration? GetRegistration(string eventId);
}
