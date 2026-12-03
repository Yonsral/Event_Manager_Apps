using CommunityToolkit.Mvvm.Messaging.Messages;

namespace UserApp.Services;

/// <summary>
/// Broadcast when an event's favourite state changes so all active tabs and pages stay synchronized.
/// </summary>
public sealed class FavoriteChangedMessage : ValueChangedMessage<(string EventId, bool IsFavourite)>
{
    public FavoriteChangedMessage(string eventId, bool isFavourite)
        : base((eventId, isFavourite))
    {
    }
}

/// <summary>
/// Broadcast when an attendee registers for an event so event cards and detail views update immediately.
/// </summary>
public sealed class RegistrationChangedMessage : ValueChangedMessage<string>
{
    public RegistrationChangedMessage(string eventId)
        : base(eventId)
    {
    }
}

/// <summary>
/// Broadcast when the shared event cache finishes loading or refreshing from Firebase.
/// </summary>
public sealed class EventsRefreshedMessage : ValueChangedMessage<bool>
{
    public EventsRefreshedMessage(bool isSuccess)
        : base(isSuccess)
    {
    }
}
