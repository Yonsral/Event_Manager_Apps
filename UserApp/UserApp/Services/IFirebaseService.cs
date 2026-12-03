using UserApp.Models;

namespace UserApp.Services;

/// <summary>
/// Represents the outcome of a Firebase REST API operation, including offline and error metadata.
/// </summary>
/// <typeparam name="T">The payload type returned on success.</typeparam>
public sealed class FirebaseResult<T>
{
    /// <summary>Gets whether the operation completed successfully.</summary>
    public bool IsSuccess { get; init; }

    /// <summary>Gets whether the failure was caused by missing internet connectivity.</summary>
    public bool IsOffline { get; init; }

    /// <summary>Gets a user-friendly error message when <see cref="IsSuccess"/> is <c>false</c>.</summary>
    public string ErrorMessage { get; init; } = string.Empty;

    /// <summary>Gets the deserialized payload when <see cref="IsSuccess"/> is <c>true</c>.</summary>
    public T? Data { get; init; }

    public static FirebaseResult<T> Success(T data) => new()
    {
        IsSuccess = true,
        Data = data
    };

    public static FirebaseResult<T> Offline(string message = "No internet connection detected. Please check your network and try again.") => new()
    {
        IsSuccess = false,
        IsOffline = true,
        ErrorMessage = message
    };

    public static FirebaseResult<T> Failure(string message) => new()
    {
        IsSuccess = false,
        ErrorMessage = message
    };
}

/// <summary>
/// Defines operations for communicating with the shared Firebase Realtime Database via REST API.
/// </summary>
public interface IFirebaseService
{
    /// <summary>
    /// Fetches all events and their nested sessions from <c>/events.json</c>.
    /// </summary>
    Task<FirebaseResult<List<Event>>> GetEventsAsync(CancellationToken cancellationToken = default);

    /// <summary>
    /// Submits a new attendee registration to <c>/registrations.json</c>.
    /// </summary>
    Task<FirebaseResult<string>> SubmitRegistrationAsync(EventRegistration registration, CancellationToken cancellationToken = default);
}
