using System.Text.Json.Serialization;

namespace UserApp.Models;

/// <summary>
/// Represents an attendee event registration submitted to Firebase Realtime Database (<c>/registrations.json</c>).
/// </summary>
public sealed class EventRegistration
{
    /// <summary>Gets or sets the target event ID.</summary>
    [JsonPropertyName("eventId")]
    public string EventId { get; set; } = string.Empty;

    /// <summary>Gets or sets the target event name.</summary>
    [JsonPropertyName("eventName")]
    public string EventName { get; set; } = string.Empty;

    /// <summary>Gets or sets the registered attendee's full name.</summary>
    [JsonPropertyName("attendeeName")]
    public string AttendeeName { get; set; } = string.Empty;

    /// <summary>Gets or sets the registered attendee's email address.</summary>
    [JsonPropertyName("attendeeEmail")]
    public string AttendeeEmail { get; set; } = string.Empty;

    /// <summary>Gets or sets the UTC ISO-8601 timestamp when the registration was submitted.</summary>
    [JsonPropertyName("registeredAt")]
    public string RegisteredAt { get; set; } = string.Empty;
}
