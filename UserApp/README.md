# Event Manager — User App (.NET MAUI)

Cross-platform companion **User Application** for the **Event Manager Apps** system (COMP1786 Mobile Application Design and Development), built with **.NET 10 MAUI**, **C#**, **XAML**, and **MVVM** (`CommunityToolkit.Mvvm`).

It connects via REST API to the same **Firebase Realtime Database** used by the native Android Admin Application, enabling attendees to discover events, bookmark favourites locally, inspect session schedules, view live countdowns, and submit cloud-backed event registrations across **Android**, **Windows**, **iOS**, and **macOS Catalyst**.

---

## Features

- **Browse & Cloud Sync (Explore Tab)**
  - Fetches events (`GET /events.json`) including nested `sessions` from Firebase Realtime Database via `HttpClient`.
  - Handles both dictionary-keyed maps and array-indexed JSON payloads cleanly.
  - Supports pull-to-refresh (`RefreshView` + `CollectionView`), offline detection (`Connectivity.Current.NetworkAccess`), and friendly empty/error states.
  - Displays event cards with Event Name, Date (`DD/MM/YYYY`), Location, Type badge, Session count, and color-coded Status badges (**Upcoming** = Green, **Completed** = Gray, **Cancelled** = Red).
- **Real-Time Search & Date Filtering**
  - Instant search by event name (`Entry` binding) combined with an optional `DD/MM/YYYY` `DatePicker` filter and a one-tap **Clear Filter** button.
- **Persistent Favourite Events (Favourites Tab)**
  - Toggle favourites on any event card or detail screen via heart icons.
  - Persists favourite event IDs locally in `Preferences.Default` (`favourite_event_ids`) as JSON so bookmarks survive app restarts.
  - Real-time state synchronization across `ExplorePage`, `FavouritesPage`, and `EventDetailPage` using `EventRepository` and `WeakReferenceMessenger`.
- **Event Details & Sessions Viewer**
  - Displays full event metadata (organiser, description, tappable contact email and phone) and all linked sessions (name, time, room, speaker, type badge, description) with dynamic filtering by **Session Type**.
- **Cloud-Backed Event Registration**
  - Inline registration form with attendee Name and Email validation.
  - Submits registrations to Firebase Realtime Database (`POST /registrations.json`) and persists `"Registered"` status locally in `Preferences.Default`.
- **Live Event Countdown**
  - Parses event date strings (`DD/MM/YYYY`) to show dynamic countdown pills on upcoming events (e.g., `"In X days"`, `"Tomorrow"`, `"Today!"`, or `"Passed"`).

---

## Architecture & Project Structure

The solution follows a clean **MVVM + Repository** architecture with constructor dependency injection configured in `MauiProgram.cs` and `Shell` TabBar navigation in `AppShell.xaml`:

```text
UserApp.slnx
└── UserApp/
    ├── Models/
    │   ├── Event.cs                     # Observable event model & countdown helpers
    │   ├── Session.cs                   # Nested session model
    │   ├── EventRegistration.cs         # Registration payload model
    │   └── FlexibleStringConverter.cs   # JSON converter for numeric/string IDs
    ├── Services/
    │   ├── IFirebaseService.cs / FirebaseService.cs         # Firebase RTDB REST client
    │   ├── ILocalStorageService.cs / LocalStorageService.cs # Preferences JSON persistence
    │   ├── IEventRepository.cs / EventRepository.cs         # Cached event state & sync
    │   └── Messages.cs                                      # WeakReferenceMessenger events
    ├── ViewModels/
    │   ├── BaseViewModel.cs
    │   ├── EventsViewModel.cs
    │   ├── FavouritesViewModel.cs
    │   └── EventDetailViewModel.cs
    ├── Views/
    │   ├── ExplorePage.xaml(.cs)
    │   ├── FavouritesPage.xaml(.cs)
    │   └── EventDetailPage.xaml(.cs)
    ├── Converters/
    │   ├── StatusBadgeConverters.cs
    │   ├── CountdownConverters.cs
    │   └── UiStateConverters.cs
    ├── Resources/                       # App icon, splash screen, fonts, colors, styles
    ├── Platforms/                       # Android, Windows, iOS, MacCatalyst entry points
    ├── App.xaml(.cs)
    ├── AppShell.xaml(.cs)
    ├── MauiProgram.cs
    └── UserApp.csproj
```

---

## Tech Stack & Packages

- **Framework:** .NET 10 (`net10.0-android`, `net10.0-windows10.0.19041.0`, `net10.0-ios`, `net10.0-maccatalyst`)
- **UI:** .NET MAUI XAML (`Microsoft.Maui.Controls`)
- **MVVM Toolkit:** `CommunityToolkit.Mvvm` (`8.4.2`)
- **Backend:** Firebase Realtime Database REST API (`System.Net.Http.HttpClient` + `System.Text.Json`)
- **Local Persistence:** MAUI Essentials `Preferences.Default`

---

## Configuration

To point the application to your own Firebase Realtime Database instance, update the single constant in `UserApp/Services/FirebaseService.cs`:

```csharp
public const string FirebaseBaseUrl = "https://eventdata-b0169-default-rtdb.firebaseio.com/";
```

Endpoints used:
- **Read Events:** `GET {FirebaseBaseUrl}/events.json`
- **Submit Registration:** `POST {FirebaseBaseUrl}/registrations.json`

---

## Prerequisites & Running the App

### Prerequisites
- [.NET 10 SDK](https://dotnet.microsoft.com/download) with the **.NET Multi-platform App UI (MAUI)** workload installed:
  ```bash
  dotnet workload install maui
  ```
- Visual Studio 2022/2026 (with **.NET Multi-platform App UI development** workload) or VS Code / JetBrains Rider.
- For Android builds: Android SDK (API 21+ minimum, target API 35+) and an Android Emulator or physical device.

### Build & Run via CLI

Restore dependencies:
```bash
dotnet restore UserApp/UserApp.csproj
```

Build and run on **Windows**:
```bash
dotnet build UserApp/UserApp.csproj -f net10.0-windows10.0.19041.0
dotnet run --project UserApp/UserApp.csproj -f net10.0-windows10.0.19041.0
```

Build and deploy to **Android** (with an emulator running or USB-debugging device connected):
```bash
dotnet build UserApp/UserApp.csproj -t:Run -f net10.0-android
```
