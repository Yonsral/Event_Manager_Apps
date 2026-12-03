using System.Net;
using System.Text;
using System.Text.Json;
using UserApp.Models;

namespace UserApp.Services;

/// <summary>
/// Handles direct HTTP REST communication with the shared Firebase Realtime Database
/// used by the Android Admin Application.
/// </summary>
public sealed class FirebaseService : IFirebaseService
{
    /// <summary>
    /// Base URL of the Firebase Realtime Database. Update this single constant to point to another RTDB instance.
    /// </summary>
    public const string FirebaseBaseUrl = "https://eventdata-b0169-default-rtdb.firebaseio.com/";

    private static readonly JsonSerializerOptions JsonOptions = new()
    {
        PropertyNameCaseInsensitive = true
    };

    private readonly HttpClient _httpClient;

    /// <summary>
    /// Initializes a new instance of <see cref="FirebaseService"/> using the injected <see cref="HttpClient"/>.
    /// </summary>
    public FirebaseService(HttpClient httpClient)
    {
        _httpClient = httpClient;
        if (_httpClient.Timeout == Timeout.InfiniteTimeSpan || _httpClient.Timeout > TimeSpan.FromSeconds(30))
        {
            _httpClient.Timeout = TimeSpan.FromSeconds(15);
        }
    }

    private static string EventsEndpoint => $"{FirebaseBaseUrl.TrimEnd('/')}/events.json";
    private static string RegistrationsEndpoint => $"{FirebaseBaseUrl.TrimEnd('/')}/registrations.json";

    /// <summary>
    /// Checks <see cref="Connectivity.Current"/> and retrieves events from <c>GET {FirebaseBaseUrl}/events.json</c>.
    /// Supports both Firebase RTDB dictionary maps (<c>{ "key": { ... } }</c>) and sparse JSON arrays
    /// (<c>[ null, { ... } ]</c>), as well as nested <c>sessions</c> stored as lists or maps.
    /// </summary>
    public async Task<FirebaseResult<List<Event>>> GetEventsAsync(CancellationToken cancellationToken = default)
    {
        if (Connectivity.Current.NetworkAccess != NetworkAccess.Internet)
        {
            return FirebaseResult<List<Event>>.Offline();
        }

        try
        {
            using var response = await _httpClient.GetAsync(EventsEndpoint, cancellationToken).ConfigureAwait(false);
            var content = await response.Content.ReadAsStringAsync(cancellationToken).ConfigureAwait(false);

            if (!response.IsSuccessStatusCode)
            {
                return FirebaseResult<List<Event>>.Failure(FormatHttpError(response.StatusCode, content));
            }

            if (string.IsNullOrWhiteSpace(content) || content.Trim().Equals("null", StringComparison.OrdinalIgnoreCase))
            {
                return FirebaseResult<List<Event>>.Success([]);
            }

            var events = ParseEventsJson(content);
            return FirebaseResult<List<Event>>.Success(events);
        }
        catch (OperationCanceledException)
        {
            return FirebaseResult<List<Event>>.Failure("The request timed out while connecting to the cloud database. Please try again.");
        }
        catch (HttpRequestException)
        {
            return FirebaseResult<List<Event>>.Offline("Unable to reach Firebase. Please check your internet connection or database URL.");
        }
        catch (JsonException)
        {
            return FirebaseResult<List<Event>>.Failure("Received unexpected data format from Firebase while loading events.");
        }
        catch (Exception ex)
        {
            return FirebaseResult<List<Event>>.Failure($"An unexpected error occurred: {ex.Message}");
        }
    }

    /// <summary>
    /// Submits an <see cref="EventRegistration"/> record to <c>POST {FirebaseBaseUrl}/registrations.json</c>.
    /// </summary>
    public async Task<FirebaseResult<string>> SubmitRegistrationAsync(EventRegistration registration, CancellationToken cancellationToken = default)
    {
        ArgumentNullException.ThrowIfNull(registration);

        if (Connectivity.Current.NetworkAccess != NetworkAccess.Internet)
        {
            return FirebaseResult<string>.Offline("You are currently offline. Connect to the internet to complete your registration.");
        }

        try
        {
            var payloadJson = JsonSerializer.Serialize(registration, JsonOptions);
            using var content = new StringContent(payloadJson, Encoding.UTF8, "application/json");
            using var response = await _httpClient.PostAsync(RegistrationsEndpoint, content, cancellationToken).ConfigureAwait(false);
            var responseBody = await response.Content.ReadAsStringAsync(cancellationToken).ConfigureAwait(false);

            if (!response.IsSuccessStatusCode)
            {
                return FirebaseResult<string>.Failure(FormatHttpError(response.StatusCode, responseBody));
            }

            // Firebase RTDB POST returns {"name": "-NxyzPushKey"}
            var generatedKey = ExtractFirebasePushKey(responseBody);
            return FirebaseResult<string>.Success(generatedKey);
        }
        catch (OperationCanceledException)
        {
            return FirebaseResult<string>.Failure("Registration request timed out. Please try again.");
        }
        catch (HttpRequestException)
        {
            return FirebaseResult<string>.Offline("Network error while submitting registration. Please check your connection.");
        }
        catch (Exception ex)
        {
            return FirebaseResult<string>.Failure($"Could not submit registration: {ex.Message}");
        }
    }

    /// <summary>
    /// Deserializes the root <c>/events.json</c> payload from Firebase RTDB.
    /// Handles both JSON objects keyed by Firebase ID and JSON arrays (ignoring <c>null</c> slots).
    /// </summary>
    internal static List<Event> ParseEventsJson(string json)
    {
        using var document = JsonDocument.Parse(json);
        var root = document.RootElement;
        var events = new List<Event>();

        if (root.ValueKind == JsonValueKind.Object)
        {
            foreach (var property in root.EnumerateObject())
            {
                if (property.Value.ValueKind != JsonValueKind.Object)
                    continue;

                var evt = DeserializeEventElement(property.Value, property.Name);
                if (evt is not null)
                    events.Add(evt);
            }
        }
        else if (root.ValueKind == JsonValueKind.Array)
        {
            var index = 0;
            foreach (var element in root.EnumerateArray())
            {
                if (element.ValueKind == JsonValueKind.Object)
                {
                    var evt = DeserializeEventElement(element, index.ToString());
                    if (evt is not null)
                        events.Add(evt);
                }

                index++;
            }
        }

        return events;
    }

    private static Event? DeserializeEventElement(JsonElement element, string fallbackKey)
    {
        var evt = element.Deserialize<Event>(JsonOptions);
        if (evt is null)
            return null;

        if (string.IsNullOrWhiteSpace(evt.Id))
            evt.Id = fallbackKey;

        // Fallback if the Admin app wrote American spelling "organizer"
        if (string.IsNullOrWhiteSpace(evt.Organiser) &&
            TryGetPropertyIgnoreCase(element, "organizer", out var organizerEl) &&
            organizerEl.ValueKind == JsonValueKind.String)
        {
            evt.Organiser = organizerEl.GetString() ?? string.Empty;
        }

        evt.Sessions = ParseSessionsElement(element);
        return evt;
    }

    /// <summary>
    /// Extracts nested <c>sessions</c> from an event JSON element whether stored as an array or a Firebase key-value map.
    /// </summary>
    private static List<Session> ParseSessionsElement(JsonElement eventElement)
    {
        var sessions = new List<Session>();

        if (!TryGetPropertyIgnoreCase(eventElement, "sessions", out var sessionsElement))
            return sessions;

        if (sessionsElement.ValueKind == JsonValueKind.Array)
        {
            var index = 0;
            foreach (var item in sessionsElement.EnumerateArray())
            {
                if (item.ValueKind == JsonValueKind.Object)
                {
                    var session = DeserializeSessionElement(item, index.ToString());
                    if (session is not null)
                        sessions.Add(session);
                }

                index++;
            }
        }
        else if (sessionsElement.ValueKind == JsonValueKind.Object)
        {
            foreach (var prop in sessionsElement.EnumerateObject())
            {
                if (prop.Value.ValueKind != JsonValueKind.Object)
                    continue;

                var session = DeserializeSessionElement(prop.Value, prop.Name);
                if (session is not null)
                    sessions.Add(session);
            }
        }

        return sessions;
    }

    private static Session? DeserializeSessionElement(JsonElement element, string fallbackKey)
    {
        var session = element.Deserialize<Session>(JsonOptions);
        if (session is null)
            return null;

        if (string.IsNullOrWhiteSpace(session.Id))
            session.Id = fallbackKey;

        // Fallback if a session uses "title" instead of "name"
        if (string.IsNullOrWhiteSpace(session.Name) &&
            TryGetPropertyIgnoreCase(element, "title", out var titleEl) &&
            titleEl.ValueKind == JsonValueKind.String)
        {
            session.Name = titleEl.GetString() ?? string.Empty;
        }

        return session;
    }

    private static bool TryGetPropertyIgnoreCase(JsonElement element, string propertyName, out JsonElement value)
    {
        if (element.TryGetProperty(propertyName, out value))
            return true;

        foreach (var prop in element.EnumerateObject())
        {
            if (string.Equals(prop.Name, propertyName, StringComparison.OrdinalIgnoreCase))
            {
                value = prop.Value;
                return true;
            }
        }

        value = default;
        return false;
    }

    private static string ExtractFirebasePushKey(string json)
    {
        if (string.IsNullOrWhiteSpace(json))
            return string.Empty;

        try
        {
            using var doc = JsonDocument.Parse(json);
            if (doc.RootElement.ValueKind == JsonValueKind.Object &&
                doc.RootElement.TryGetProperty("name", out var nameProp) &&
                nameProp.ValueKind == JsonValueKind.String)
            {
                return nameProp.GetString() ?? string.Empty;
            }
        }
        catch (JsonException)
        {
            // Ignore malformed response metadata on an otherwise 200 OK POST
        }

        return string.Empty;
    }

    private static string FormatHttpError(HttpStatusCode statusCode, string responseBody)
    {
        var firebaseError = string.Empty;
        if (!string.IsNullOrWhiteSpace(responseBody))
        {
            try
            {
                using var doc = JsonDocument.Parse(responseBody);
                if (doc.RootElement.ValueKind == JsonValueKind.Object &&
                    doc.RootElement.TryGetProperty("error", out var errProp) &&
                    errProp.ValueKind == JsonValueKind.String)
                {
                    firebaseError = errProp.GetString() ?? string.Empty;
                }
            }
            catch (JsonException)
            {
                // Ignore non-JSON error payloads
            }
        }

        return statusCode switch
        {
            HttpStatusCode.Unauthorized or HttpStatusCode.Forbidden =>
                $"Firebase access denied ({(int)statusCode}). Please check your Realtime Database security rules or URL.",
            HttpStatusCode.NotFound =>
                "Firebase endpoint not found (404). Please verify FirebaseBaseUrl in Services/FirebaseService.cs.",
            _ => string.IsNullOrWhiteSpace(firebaseError)
                ? $"Server returned error {(int)statusCode} ({statusCode})."
                : $"Firebase error ({(int)statusCode}): {firebaseError}"
        };
    }
}
