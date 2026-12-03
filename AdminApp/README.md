# Event Manager Admin App (Android Native – Java)

A native Android Admin application built in **Java** using **Empty Views Activity**, **XML layouts**, and **Material Design 3** for the **COMP1786 – Mobile Application Design and Development** coursework (Features **a** to **f**).

---

## Features Implemented

### Feature A – Event Management, Validation & Material Design 3 UI
- Create, edit, and delete Events with required fields (`Name`, `Date` in `DD/MM/YYYY` via `DatePickerDialog`, `Location`, `Organiser`, `Type`, `Status`) and optional fields (`Description`, `Contact Email`, `Contact Phone`).
- Field-level validation via `TextInputLayout` (`ValidationUtils`) checking blank required fields, strict calendar date validity (`DD/MM/YYYY`), optional email format, and optional phone length/format (7–15 digits).
- Duplicate prevention rejecting events that share the same `name` (case-insensitive) and `date`.
- Dedicated confirmation screen (`EventConfirmationActivity`) with **Confirm & Save** and **Back to Edit** actions.

### Feature B – Session Management (SQLite)
- Full Add / Edit / Delete for multiple Sessions linked to each Event.
- Auto-generated unique `Session ID` (`SES-xxxx`), required `Session Name`, `Time` via Start/End `TimePickerDialog`s (`HH:mm - HH:mm`), `Type` dropdown (`Workshop`, `Presentation`, `Panel Discussion`, `Networking`, `Keynote`, `Others`), and optional `Speaker`, `Room`, and `Description`.

### Feature C – Event & Session Linking with Cascade Delete
- `MainActivity` lists all local Events alongside their total session count (`"X Sessions"`) queried via SQLite `LEFT JOIN`.
- Clicking an Event opens `EventDetailsActivity` showing full event metadata and all linked Sessions.
- `DatabaseHelper` enforces `PRAGMA foreign_keys=ON` and `setForeignKeyConstraintsEnabled(true)` with `ON DELETE CASCADE`, automatically deleting all linked sessions when an Event is deleted.

### Feature D – Search & Advanced Search
- **Basic Event Search:** Real-time filtering by event `name` or `description`.
- **Session Search:** Real-time filtering inside an Event's session list by session `name` or `description`.
- **Advanced Event Search:** Filter dialog in `MainActivity` supporting search by `date` (with `DatePickerDialog`) and/or `organiser`, with an active filter banner and one-tap clear.

### Feature E – Cloud Synchronization (Firebase Realtime Database)
- One-click **Sync to Cloud** button in the toolbar and sync bar (`FirebaseSyncManager`).
- Checks active connectivity using `ConnectivityManager` (`NetworkCapabilities`) before syncing and shows a clear offline message if disconnected.
- Performs an HTTP `PUT` request via `HttpURLConnection` on a background `ExecutorService` thread to `<FIREBASE_BASE_URL>events.json`, overwriting the `/events` node so local additions, edits, and deletions stay synchronized.

### Feature F – Additional Creative Features
1. **Session QR Code Generator (`QrCodeUtils`):** Generates a scannable ZXing QR Code pass per session encoding Event Name, Session ID, Session Name, Time, Type, Room, and Speaker.
2. **Export Session Schedule (`ScheduleExportUtils`):** Formats an Event and its Sessions into either a clean plain-text schedule (`Intent.ACTION_SEND`) or an RFC-4180 CSV file (shareable via `FileProvider` or saved directly to `Downloads`).

---

## Project Structure

```text
app/src/main/java/com/example/adminapp/
├── activities/
│   ├── MainActivity.java
│   ├── AddEditEventActivity.java
│   ├── EventConfirmationActivity.java
│   ├── EventDetailsActivity.java
│   └── AddEditSessionActivity.java
├── adapters/
│   ├── EventAdapter.java
│   └── SessionAdapter.java
├── database/
│   └── DatabaseHelper.java
├── models/
│   ├── Event.java
│   └── Session.java
├── network/
│   └── FirebaseSyncManager.java
└── utils/
    ├── Constants.java
    ├── QrCodeUtils.java
    ├── ScheduleExportUtils.java
    └── ValidationUtils.java
```

---

## Shared Firebase JSON Schema

The Admin App uploads the `/events.json` node as a JSON map keyed by `event_<id>` to match the `.NET MAUI` User App:

```json
{
  "event_1": {
    "id": 1,
    "name": "Tech Summit 2026",
    "date": "25/12/2026",
    "location": "Hall A",
    "organiser": "Greenwich CS",
    "type": "Conference",
    "status": "Upcoming",
    "description": "Annual tech event",
    "contactEmail": "admin@gre.ac.uk",
    "contactPhone": "0123456789",
    "sessions": [
      {
        "sessionId": "SES-1001",
        "eventId": 1,
        "name": "AI Keynote",
        "time": "09:00 - 10:30",
        "speaker": "Dr. Tuan",
        "room": "Room 101",
        "type": "Keynote",
        "description": "Opening talk"
      }
    ]
  }
}
```

---

## Configuration & Setup

- **Firebase Endpoint:** Update the single constant `FIREBASE_BASE_URL` in `app/src/main/java/com/example/adminapp/utils/Constants.java` to point to your Firebase Realtime Database instance.
- **Tech Stack:** Java 11, Min SDK 27 (Android 8.1), Target/Compile SDK 36, Material Components (`1.14.0`), ZXing Core (`3.5.3`), SQLite.

### Build & Run in Android Studio
1. Open the project root folder in **Android Studio**.
2. Wait for **Gradle Sync** to finish (ensure Gradle JDK is set to **JDK 21**).
3. Select an Android Emulator (API 27+) or physical device and click **Run (`▶`)**.

### Build & Test via CLI
```powershell
# Run JVM unit tests and build Debug APK
.\gradlew.bat testDebugUnitTest assembleDebug

# Run instrumented SQLite & Firebase payload tests on a connected emulator/device
.\gradlew.bat connectedDebugAndroidTest
```
