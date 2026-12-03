using System.Text.Json.Serialization;

namespace UserApp.Models;

/// <summary>
/// Represents an individual session or talk belonging to an <see cref="Event"/>.
/// Deserialized from the nested <c>sessions</c> node in Firebase Realtime Database.
/// </summary>
public sealed class Session
{
    /// <summary>Gets or sets the unique session identifier.</summary>
    [JsonPropertyName("id")]
    [JsonConverter(typeof(FlexibleStringConverter))]
    public string Id { get; set; } = string.Empty;

    /// <summary>Gets or sets the session title/name.</summary>
    [JsonPropertyName("name")]
    public string Name { get; set; } = string.Empty;

    /// <summary>Gets or sets the scheduled time slot (e.g., "09:00 - 10:30").</summary>
    [JsonPropertyName("time")]
    public string Time { get; set; } = string.Empty;

    /// <summary>Gets or sets the venue room or hall name.</summary>
    [JsonPropertyName("room")]
    public string Room { get; set; } = string.Empty;

    /// <summary>Gets or sets the presenter or speaker name.</summary>
    [JsonPropertyName("speaker")]
    public string Speaker { get; set; } = string.Empty;

    /// <summary>Gets or sets the session category/type (e.g., Keynote, Workshop, Talk).</summary>
    [JsonPropertyName("type")]
    public string Type { get; set; } = string.Empty;

    /// <summary>Gets or sets the detailed session description.</summary>
    [JsonPropertyName("description")]
    public string Description { get; set; } = string.Empty;

    /// <summary>Gets a normalized display label for the session type badge.</summary>
    [JsonIgnore]
    public string DisplayType => string.IsNullOrWhiteSpace(Type) ? "General" : Type.Trim();

    /// <summary>Gets whether speaker information is available.</summary>
    [JsonIgnore]
    public bool HasSpeaker => !string.IsNullOrWhiteSpace(Speaker);

    /// <summary>Gets whether room information is available.</summary>
    [JsonIgnore]
    public bool HasRoom => !string.IsNullOrWhiteSpace(Room);

    /// <summary>Gets whether time information is available.</summary>
    [JsonIgnore]
    public bool HasTime => !string.IsNullOrWhiteSpace(Time);

    /// <summary>Gets whether a session description is available.</summary>
    [JsonIgnore]
    public bool HasDescription => !string.IsNullOrWhiteSpace(Description);
}
