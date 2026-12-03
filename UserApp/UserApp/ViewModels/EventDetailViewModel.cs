using System.Collections.ObjectModel;
using System.Text.RegularExpressions;
using CommunityToolkit.Mvvm.ComponentModel;
using CommunityToolkit.Mvvm.Input;
using CommunityToolkit.Mvvm.Messaging;
using UserApp.Models;
using UserApp.Services;

namespace UserApp.ViewModels;

/// <summary>
/// Represents a selectable session-type filter chip on <see cref="Views.EventDetailPage"/>.
/// Provides direct bindable colors and command to avoid visual-tree RelativeSource/DataTrigger issues inside BindableLayout.
/// </summary>
public partial class SessionFilterChip : ObservableObject
{
    private readonly Action<SessionFilterChip> _onSelected;

    public SessionFilterChip(string name, Action<SessionFilterChip> onSelected, bool isSelected = false)
    {
        Name = name;
        _onSelected = onSelected;
        IsSelected = isSelected;
        SelectCommand = new RelayCommand(() => _onSelected(this));
    }

    /// <summary>Gets the session type label (e.g., "All", "Keynote", "Workshop").</summary>
    public string Name { get; }

    /// <summary>Command invoked when the user taps this session filter chip.</summary>
    public IRelayCommand SelectCommand { get; }

    /// <summary>Gets or sets whether this chip is the active session filter.</summary>
    [ObservableProperty]
    [NotifyPropertyChangedFor(nameof(ChipBackgroundColor), nameof(ChipTextColor), nameof(ChipBorderColor))]
    public partial bool IsSelected { get; set; }

    /// <summary>Gets the chip background color based on selection state and current theme.</summary>
    public Color ChipBackgroundColor
    {
        get
        {
            if (IsSelected)
                return Color.FromArgb("#4F46E5");

            return Application.Current?.RequestedTheme == AppTheme.Dark
                ? Color.FromArgb("#1E293B")
                : Color.FromArgb("#FFFFFF");
        }
    }

    /// <summary>Gets the chip text color based on selection state and current theme.</summary>
    public Color ChipTextColor
    {
        get
        {
            if (IsSelected)
                return Colors.White;

            return Application.Current?.RequestedTheme == AppTheme.Dark
                ? Color.FromArgb("#E2E8F0")
                : Color.FromArgb("#1E293B");
        }
    }

    /// <summary>Gets the chip border color based on selection state and current theme.</summary>
    public Color ChipBorderColor
    {
        get
        {
            if (IsSelected)
                return Color.FromArgb("#4F46E5");

            return Application.Current?.RequestedTheme == AppTheme.Dark
                ? Color.FromArgb("#334155")
                : Color.FromArgb("#E2E8F0");
        }
    }
}

/// <summary>
/// ViewModel for <see cref="Views.EventDetailPage"/>.
/// Handles full event metadata display, session list filtering by type,
/// favourite toggling, and cloud-backed event registration.
/// </summary>
public partial class EventDetailViewModel : BaseViewModel, IQueryAttributable
{
    private static readonly Regex EmailPattern = new(
        @"^[^@\s]+@[^@\s]+\.[^@\s]+$",
        RegexOptions.Compiled | RegexOptions.CultureInvariant);

    private readonly IEventRepository _eventRepository;
    private readonly ILocalStorageService _localStorageService;

    /// <summary>Filtered sessions displayed on the detail page.</summary>
    public ObservableCollection<Session> FilteredSessions { get; } = [];

    /// <summary>Available session type filter chips (populated when an event is loaded).</summary>
    public ObservableCollection<SessionFilterChip> SessionTypes { get; } = [];

    [ObservableProperty]
    public partial Event? SelectedEvent { get; set; }

    [ObservableProperty]
    public partial string SelectedSessionType { get; set; } = "All";

    [ObservableProperty]
    public partial bool HasSessions { get; set; }

    [ObservableProperty]
    public partial bool HasFilteredSessions { get; set; }

    [ObservableProperty]
    public partial string SessionsSectionTitle { get; set; } = "Sessions (0)";

    [ObservableProperty]
    public partial bool IsRegistrationModalOpen { get; set; }

    [ObservableProperty]
    public partial string AttendeeName { get; set; } = string.Empty;

    [ObservableProperty]
    public partial string AttendeeEmail { get; set; } = string.Empty;

    [ObservableProperty]
    public partial string RegistrationValidationError { get; set; } = string.Empty;

    [ObservableProperty]
    public partial bool HasRegistrationValidationError { get; set; }

    [ObservableProperty]
    public partial bool IsSubmittingRegistration { get; set; }

    [ObservableProperty]
    public partial string RegistrationBannerText { get; set; } = string.Empty;

    public EventDetailViewModel(IEventRepository eventRepository, ILocalStorageService localStorageService)
    {
        _eventRepository = eventRepository;
        _localStorageService = localStorageService;
        Title = "Event Details";

        WeakReferenceMessenger.Default.Register<FavoriteChangedMessage>(this, (_, msg) =>
        {
            if (SelectedEvent is not null && string.Equals(SelectedEvent.Id, msg.Value.EventId, StringComparison.Ordinal))
            {
                MainThread.BeginInvokeOnMainThread(() => SelectedEvent.IsFavourite = msg.Value.IsFavourite);
            }
        });

        WeakReferenceMessenger.Default.Register<RegistrationChangedMessage>(this, (_, msg) =>
        {
            if (SelectedEvent is not null && string.Equals(SelectedEvent.Id, msg.Value, StringComparison.Ordinal))
            {
                MainThread.BeginInvokeOnMainThread(RefreshRegistrationStatusText);
            }
        });
    }

    /// <summary>Gets the register button label reflecting local registration status.</summary>
    public string RegisterButtonText => SelectedEvent?.IsRegistered == true
        ? "Registered"
        : "Register for Event";

    /// <summary>Gets whether the user can open the registration form for this event.</summary>
    public bool CanRegister => SelectedEvent is not null && !SelectedEvent.IsRegistered;

    /// <inheritdoc />
    public void ApplyQueryAttributes(IDictionary<string, object> query)
    {
        if (query.TryGetValue("Event", out var rawEvent) && rawEvent is Event evt)
        {
            SelectedEvent = evt;
        }
    }

    partial void OnSelectedEventChanged(Event? value)
    {
        if (value is null)
            return;

        Title = string.IsNullOrWhiteSpace(value.Name) ? "Event Details" : value.Name;
        value.IsFavourite = _localStorageService.IsFavourite(value.Id);
        value.IsRegistered = _localStorageService.IsRegistered(value.Id);

        BuildSessionTypes(value);
        SelectedSessionType = "All";
        ApplySessionFilter();
        RefreshRegistrationStatusText();
    }

    partial void OnSelectedSessionTypeChanged(string value)
    {
        ApplySessionFilter();
    }

    /// <summary>
    /// Toggles the favourite status of the current event and updates local persistence.
    /// </summary>
    [RelayCommand]
    private void ToggleFavourite()
    {
        if (SelectedEvent is null)
            return;

        _eventRepository.ToggleFavourite(SelectedEvent);
    }

    /// <summary>
    /// Filters the event's sessions list by the tapped session type chip.
    /// </summary>
    [RelayCommand]
    private void SelectSessionType(SessionFilterChip? chip)
    {
        if (chip is null)
            return;

        SelectedSessionType = chip.Name;
        foreach (var item in SessionTypes)
        {
            item.IsSelected = string.Equals(item.Name, chip.Name, StringComparison.OrdinalIgnoreCase);
        }
    }

    /// <summary>
    /// Opens the registration modal overlay if the user has not yet registered for this event.
    /// </summary>
    [RelayCommand]
    private void OpenRegistrationForm()
    {
        if (SelectedEvent is null || SelectedEvent.IsRegistered)
            return;

        RegistrationValidationError = string.Empty;
        HasRegistrationValidationError = false;
        IsRegistrationModalOpen = true;
    }

    /// <summary>
    /// Closes the registration modal overlay without submitting.
    /// </summary>
    [RelayCommand]
    private void CloseRegistrationForm()
    {
        if (IsSubmittingRegistration)
            return;

        IsRegistrationModalOpen = false;
        RegistrationValidationError = string.Empty;
        HasRegistrationValidationError = false;
    }

    /// <summary>
    /// Validates attendee name &amp; email, submits the registration to Firebase
    /// (<c>POST /registrations.json</c>), and saves the registered flag locally.
    /// </summary>
    [RelayCommand]
    private async Task SubmitRegistrationAsync()
    {
        if (SelectedEvent is null || IsSubmittingRegistration)
            return;

        var trimmedName = AttendeeName?.Trim() ?? string.Empty;
        var trimmedEmail = AttendeeEmail?.Trim() ?? string.Empty;

        if (trimmedName.Length < 2)
        {
            SetValidationError("Please enter your full name (at least 2 characters).");
            return;
        }

        if (string.IsNullOrWhiteSpace(trimmedEmail) || !EmailPattern.IsMatch(trimmedEmail))
        {
            SetValidationError("Please enter a valid email address (e.g., alex@example.com).");
            return;
        }

        RegistrationValidationError = string.Empty;
        HasRegistrationValidationError = false;
        IsSubmittingRegistration = true;

        try
        {
            var result = await _eventRepository.RegisterForEventAsync(SelectedEvent, trimmedName, trimmedEmail);

            if (!result.IsSuccess)
            {
                SetValidationError(result.ErrorMessage);
                return;
            }

            IsRegistrationModalOpen = false;
            AttendeeName = string.Empty;
            AttendeeEmail = string.Empty;
            RefreshRegistrationStatusText();

            if (Shell.Current is not null)
            {
                await Shell.Current.DisplayAlertAsync(
                    "Registration Confirmed",
                    $"You are now registered for {SelectedEvent.Name}!",
                    "OK");
            }
        }
        finally
        {
            IsSubmittingRegistration = false;
        }
    }

    /// <summary>
    /// Launches the device email client pre-addressed to the event organiser.
    /// </summary>
    [RelayCommand]
    private async Task ContactEmailAsync()
    {
        if (SelectedEvent is null || string.IsNullOrWhiteSpace(SelectedEvent.ContactEmail))
            return;

        try
        {
            var subject = Uri.EscapeDataString($"Enquiry: {SelectedEvent.Name}");
            var uri = new Uri($"mailto:{SelectedEvent.ContactEmail.Trim()}?subject={subject}");
            await Launcher.Default.OpenAsync(uri);
        }
        catch
        {
            if (Shell.Current is not null)
            {
                await Shell.Current.DisplayAlertAsync("Email", $"Organiser email: {SelectedEvent.ContactEmail}", "OK");
            }
        }
    }

    /// <summary>
    /// Launches the device phone dialer for the event organiser's phone number.
    /// </summary>
    [RelayCommand]
    private async Task ContactPhoneAsync()
    {
        if (SelectedEvent is null || string.IsNullOrWhiteSpace(SelectedEvent.ContactPhone))
            return;

        try
        {
            var cleanPhone = new string(SelectedEvent.ContactPhone.Where(c => char.IsDigit(c) || c == '+').ToArray());
            var uri = new Uri($"tel:{cleanPhone}");
            await Launcher.Default.OpenAsync(uri);
        }
        catch
        {
            if (Shell.Current is not null)
            {
                await Shell.Current.DisplayAlertAsync("Phone", $"Organiser phone: {SelectedEvent.ContactPhone}", "OK");
            }
        }
    }

    private void BuildSessionTypes(Event evt)
    {
        SessionTypes.Clear();
        SessionTypes.Add(new SessionFilterChip("All", SelectSessionType, true));

        var sessions = (evt.Sessions ?? []).Where(s => s is not null);
        var distinctTypes = sessions
            .Select(s => s.DisplayType)
            .Where(t => !string.IsNullOrWhiteSpace(t))
            .Distinct(StringComparer.OrdinalIgnoreCase)
            .OrderBy(t => t, StringComparer.OrdinalIgnoreCase);

        foreach (var type in distinctTypes)
        {
            SessionTypes.Add(new SessionFilterChip(type, SelectSessionType, false));
        }
    }

    private void ApplySessionFilter()
    {
        FilteredSessions.Clear();

        var sessions = SelectedEvent?.Sessions?.Where(s => s is not null).ToList();
        if (sessions is null || sessions.Count == 0)
        {
            HasSessions = false;
            HasFilteredSessions = false;
            SessionsSectionTitle = "Sessions (0)";
            return;
        }

        HasSessions = true;
        SessionsSectionTitle = $"Sessions ({sessions.Count})";

        var items = string.Equals(SelectedSessionType, "All", StringComparison.OrdinalIgnoreCase)
            ? sessions
            : sessions.Where(s =>
                string.Equals(s.DisplayType, SelectedSessionType, StringComparison.OrdinalIgnoreCase));

        foreach (var session in items)
        {
            FilteredSessions.Add(session);
        }

        HasFilteredSessions = FilteredSessions.Count > 0;
    }

    private void RefreshRegistrationStatusText()
    {
        OnPropertyChanged(nameof(RegisterButtonText));
        OnPropertyChanged(nameof(CanRegister));

        if (SelectedEvent is null || !SelectedEvent.IsRegistered)
        {
            RegistrationBannerText = string.Empty;
            return;
        }

        var localRecord = _localStorageService.GetRegistration(SelectedEvent.Id);
        RegistrationBannerText = localRecord is not null
            ? $"Registered as {localRecord.AttendeeName} ({localRecord.AttendeeEmail})"
            : "You are registered for this event.";
    }

    private void SetValidationError(string message)
    {
        RegistrationValidationError = message;
        HasRegistrationValidationError = true;
    }
}
