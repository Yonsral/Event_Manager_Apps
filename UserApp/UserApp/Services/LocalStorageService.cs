using System.Text.Json;
using CommunityToolkit.Mvvm.Messaging;
using UserApp.Models;

namespace UserApp.Services;

/// <summary>
/// Implements persistent storage for favourite events and local registration records
/// by serializing collections as JSON into <see cref="Preferences.Default"/>.
/// </summary>
public sealed class LocalStorageService : ILocalStorageService
{
    private const string FavouriteEventIdsKey = "favourite_event_ids";
    private const string RegisteredEventIdsKey = "registered_event_ids";
    private const string RegisteredDetailsKey = "registered_event_details";

    private readonly object _syncLock = new();
    private readonly HashSet<string> _favouriteIds;
    private readonly HashSet<string> _registeredIds;
    private readonly Dictionary<string, EventRegistration> _registrationDetails;

    /// <summary>
    /// Loads previously saved favourites and registrations from <see cref="Preferences.Default"/>.
    /// </summary>
    public LocalStorageService()
    {
        _favouriteIds = LoadStringSet(FavouriteEventIdsKey);
        _registeredIds = LoadStringSet(RegisteredEventIdsKey);
        _registrationDetails = LoadRegistrationsMap();
    }

    /// <inheritdoc />
    public IReadOnlyCollection<string> GetFavouriteIds()
    {
        lock (_syncLock)
        {
            return _favouriteIds.ToArray();
        }
    }

    /// <inheritdoc />
    public bool IsFavourite(string eventId)
    {
        if (string.IsNullOrWhiteSpace(eventId))
            return false;

        lock (_syncLock)
        {
            return _favouriteIds.Contains(eventId);
        }
    }

    /// <inheritdoc />
    public bool ToggleFavourite(string eventId)
    {
        if (string.IsNullOrWhiteSpace(eventId))
            return false;

        bool isNowFavourite;
        lock (_syncLock)
        {
            if (!_favouriteIds.Add(eventId))
            {
                _favouriteIds.Remove(eventId);
                isNowFavourite = false;
            }
            else
            {
                isNowFavourite = true;
            }

            SaveStringSet(FavouriteEventIdsKey, _favouriteIds);
        }

        WeakReferenceMessenger.Default.Send(new FavoriteChangedMessage(eventId, isNowFavourite));
        return isNowFavourite;
    }

    /// <inheritdoc />
    public IReadOnlyCollection<string> GetRegisteredIds()
    {
        lock (_syncLock)
        {
            return _registeredIds.ToArray();
        }
    }

    /// <inheritdoc />
    public bool IsRegistered(string eventId)
    {
        if (string.IsNullOrWhiteSpace(eventId))
            return false;

        lock (_syncLock)
        {
            return _registeredIds.Contains(eventId);
        }
    }

    /// <inheritdoc />
    public void MarkAsRegistered(string eventId, EventRegistration? registration = null)
    {
        if (string.IsNullOrWhiteSpace(eventId))
            return;

        lock (_syncLock)
        {
            _registeredIds.Add(eventId);
            SaveStringSet(RegisteredEventIdsKey, _registeredIds);

            if (registration is not null)
            {
                _registrationDetails[eventId] = registration;
                var json = JsonSerializer.Serialize(_registrationDetails);
                Preferences.Default.Set(RegisteredDetailsKey, json);
            }
        }

        WeakReferenceMessenger.Default.Send(new RegistrationChangedMessage(eventId));
    }

    /// <inheritdoc />
    public EventRegistration? GetRegistration(string eventId)
    {
        if (string.IsNullOrWhiteSpace(eventId))
            return null;

        lock (_syncLock)
        {
            return _registrationDetails.GetValueOrDefault(eventId);
        }
    }

    /// <summary>
    /// Deserializes a JSON string list stored in <see cref="Preferences"/> into a case-sensitive <see cref="HashSet{T}"/>.
    /// </summary>
    private static HashSet<string> LoadStringSet(string preferenceKey)
    {
        var rawJson = Preferences.Default.Get(preferenceKey, string.Empty);
        if (string.IsNullOrWhiteSpace(rawJson))
            return [];

        try
        {
            var items = JsonSerializer.Deserialize<List<string>>(rawJson);
            return items is null ? [] : new HashSet<string>(items.Where(id => !string.IsNullOrWhiteSpace(id)));
        }
        catch (JsonException)
        {
            return [];
        }
    }

    /// <summary>
    /// Serializes an ID set as a JSON array and persists it in <see cref="Preferences"/>.
    /// </summary>
    private static void SaveStringSet(string preferenceKey, HashSet<string> values)
    {
        var json = JsonSerializer.Serialize(values.ToList());
        Preferences.Default.Set(preferenceKey, json);
    }

    private static Dictionary<string, EventRegistration> LoadRegistrationsMap()
    {
        var rawJson = Preferences.Default.Get(RegisteredDetailsKey, string.Empty);
        if (string.IsNullOrWhiteSpace(rawJson))
            return [];

        try
        {
            return JsonSerializer.Deserialize<Dictionary<string, EventRegistration>>(rawJson) ?? [];
        }
        catch (JsonException)
        {
            return [];
        }
    }
}
