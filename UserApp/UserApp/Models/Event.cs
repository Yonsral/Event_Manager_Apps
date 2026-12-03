using System.Globalization;
using System.Text.Json.Serialization;
using CommunityToolkit.Mvvm.ComponentModel;

namespace UserApp.Models;

/// <summary>
/// Represents an event fetched from Firebase Realtime Database (<c>/events.json</c>).
/// Inherits from <see cref="ObservableObject"/> so UI-bound properties such as
/// <see cref="IsFavourite"/> and <see cref="IsRegistered"/> update immediately across all views.
/// </summary>
public partial class Event : ObservableObject
{
    private static readonly string[] SupportedDateFormats =
    [
        "dd/MM/yyyy",
        "d/M/yyyy",
        "dd-MM-yyyy",
        "d-M-yyyy",
        "yyyy-MM-dd"
    ];

    /// <summary>Gets or sets the event identifier (also populated from the Firebase key if omitted).</summary>
    [JsonPropertyName("id")]
    [JsonConverter(typeof(FlexibleStringConverter))]
    public string Id { get; set; } = string.Empty;

    /// <summary>Gets or sets the event name.</summary>
    [JsonPropertyName("name")]
    public string Name { get; set; } = string.Empty;

    /// <summary>Gets or sets the event date string (typically formatted as <c>DD/MM/YYYY</c>).</summary>
    [JsonPropertyName("date")]
    public string Date { get; set; } = string.Empty;

    /// <summary>Gets or sets the physical or virtual event location.</summary>
    [JsonPropertyName("location")]
    public string Location { get; set; } = string.Empty;

    /// <summary>Gets or sets the event organiser name.</summary>
    [JsonPropertyName("organiser")]
    public string Organiser { get; set; } = string.Empty;

    /// <summary>Gets or sets the event category/type (e.g., Conference, Workshop, Seminar).</summary>
    [JsonPropertyName("type")]
    public string Type { get; set; } = string.Empty;

    /// <summary>Gets or sets the event status (e.g., Upcoming, Completed, Cancelled).</summary>
    [JsonPropertyName("status")]
    public string Status { get; set; } = string.Empty;

    /// <summary>Gets or sets the full event description.</summary>
    [JsonPropertyName("description")]
    public string Description { get; set; } = string.Empty;

    /// <summary>Gets or sets the organiser contact email address.</summary>
    [JsonPropertyName("contactEmail")]
    public string ContactEmail { get; set; } = string.Empty;

    /// <summary>Gets or sets the organiser contact phone number.</summary>
    [JsonPropertyName("contactPhone")]
    public string ContactPhone { get; set; } = string.Empty;

    /// <summary>Gets or sets the list of sessions scheduled under this event.</summary>
    [JsonIgnore]
    public List<Session> Sessions { get; set; } = [];

    /// <summary>
    /// Tracks whether the user has bookmarked this event as a favourite.
    /// Automatically notifies dependent UI bindings when toggled.
    /// </summary>
    [ObservableProperty]
    [JsonIgnore]
    public partial bool IsFavourite { get; set; }

    /// <summary>
    /// Tracks whether the user has registered for this event locally after cloud submission.
    /// </summary>
    [ObservableProperty]
    [JsonIgnore]
    public partial bool IsRegistered { get; set; }

    /// <summary>Gets the number of sessions in this event.</summary>
    [JsonIgnore]
    public int SessionCount => Sessions?.Count ?? 0;

    /// <summary>Gets a human-readable session count badge text.</summary>
    [JsonIgnore]
    public string SessionCountDisplay => SessionCount == 1 ? "1 Session" : $"{SessionCount} Sessions";

    /// <summary>Gets a normalized display value for the event type badge.</summary>
    [JsonIgnore]
    public string DisplayType => string.IsNullOrWhiteSpace(Type) ? "Event" : Type.Trim();

    /// <summary>Gets a normalized display value for the event status badge.</summary>
    [JsonIgnore]
    public string DisplayStatus => string.IsNullOrWhiteSpace(Status) ? "Upcoming" : Status.Trim();

    /// <summary>Gets whether the event status is Upcoming (case-insensitive).</summary>
    [JsonIgnore]
    public bool IsUpcoming => string.Equals(DisplayStatus, "Upcoming", StringComparison.OrdinalIgnoreCase);

    /// <summary>Gets whether contact email is present.</summary>
    [JsonIgnore]
    public bool HasContactEmail => !string.IsNullOrWhiteSpace(ContactEmail);

    /// <summary>Gets whether contact phone is present.</summary>
    [JsonIgnore]
    public bool HasContactPhone => !string.IsNullOrWhiteSpace(ContactPhone);

    /// <summary>Gets whether organiser is present.</summary>
    [JsonIgnore]
    public bool HasOrganiser => !string.IsNullOrWhiteSpace(Organiser);

    /// <summary>Gets whether description is present.</summary>
    [JsonIgnore]
    public bool HasDescription => !string.IsNullOrWhiteSpace(Description);

    /// <summary>
    /// Attempts to parse <see cref="Date"/> using <c>DD/MM/YYYY</c> and compatible formats.
    /// </summary>
    [JsonIgnore]
    public DateTime? ParsedDate
    {
        get
        {
            if (string.IsNullOrWhiteSpace(Date))
                return null;

            if (DateTime.TryParseExact(
                    Date.Trim(),
                    SupportedDateFormats,
                    CultureInfo.InvariantCulture,
                    DateTimeStyles.None,
                    out var exactDate))
            {
                return exactDate.Date;
            }

            if (DateTime.TryParse(
                    Date.Trim(),
                    CultureInfo.GetCultureInfo("en-GB"),
                    DateTimeStyles.None,
                    out var fallbackDate))
            {
                return fallbackDate.Date;
            }

            return null;
        }
    }

    /// <summary>
    /// Computes the live countdown text for Upcoming events (e.g., <c>"In 12 days"</c>,
    /// <c>"Tomorrow"</c>, <c>"Today!"</c>, or <c>"Passed"</c>).
    /// </summary>
    [JsonIgnore]
    public string CountdownText
    {
        get
        {
            if (!IsUpcoming || !ParsedDate.HasValue)
                return string.Empty;

            var daysRemaining = (ParsedDate.Value.Date - DateTime.Today).Days;
            return daysRemaining switch
            {
                > 1 => $"In {daysRemaining} days",
                1 => "Tomorrow",
                0 => "Today!",
                _ => "Passed"
            };
        }
    }

    /// <summary>
    /// Gets whether the live countdown badge should be shown on UI cards and detail pages.
    /// </summary>
    [JsonIgnore]
    public bool ShowCountdown => IsUpcoming && !string.IsNullOrEmpty(CountdownText);
}
