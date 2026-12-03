package com.example.adminapp.activities;

import android.app.TimePickerDialog;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.adminapp.R;
import com.example.adminapp.database.DatabaseHelper;
import com.example.adminapp.models.Session;
import com.example.adminapp.utils.Constants;
import com.example.adminapp.utils.ValidationUtils;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.Locale;

/**
 * Activity for adding or editing a Session belonging to an Event.
 * Auto-generates unique Session IDs (SES-xxxx) and provides TimePicker dialogs
 * to compose "HH:mm - HH:mm" time slots.
 */
public class AddEditSessionActivity extends AppCompatActivity {

    private DatabaseHelper dbHelper;
    private View rootView;

    private TextInputLayout tilSessionId;
    private TextInputLayout tilSessionName;
    private TextInputLayout tilSessionTime;
    private TextInputLayout tilSessionType;

    private TextInputEditText etSessionId;
    private TextInputEditText etSessionName;
    private TextInputEditText etSessionTime;
    private AutoCompleteTextView actvSessionType;
    private TextInputEditText etSessionSpeaker;
    private TextInputEditText etSessionRoom;
    private TextInputEditText etSessionDescription;

    private long eventId = -1L;
    private boolean isEditMode = false;
    private String originalSessionId = "";

    private int startHour = 9;
    private int startMinute = 0;
    private int endHour = 10;
    private int endMinute = 30;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_add_edit_session);

        rootView = findViewById(R.id.main);
        ViewCompat.setOnApplyWindowInsetsListener(rootView, (v, insets) -> {
            Insets bars = insets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.ime());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        eventId = getIntent().getLongExtra(Constants.EXTRA_EVENT_ID, -1L);
        if (eventId <= 0) {
            finish();
            return;
        }

        dbHelper = DatabaseHelper.getInstance(this);
        initViews();
        setupDropdown();
        loadInitialData();
        setupListeners();
    }

    private void initViews() {
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationIcon(R.drawable.ic_arrow_back);
        toolbar.setNavigationOnClickListener(v -> finish());

        String eventName = getIntent().getStringExtra(Constants.EXTRA_EVENT_NAME);
        if (ValidationUtils.isNotBlank(eventName)) {
            toolbar.setSubtitle(eventName);
        }

        tilSessionId = findViewById(R.id.tilSessionId);
        tilSessionName = findViewById(R.id.tilSessionName);
        tilSessionTime = findViewById(R.id.tilSessionTime);
        tilSessionType = findViewById(R.id.tilSessionType);

        etSessionId = findViewById(R.id.etSessionId);
        etSessionName = findViewById(R.id.etSessionName);
        etSessionTime = findViewById(R.id.etSessionTime);
        actvSessionType = findViewById(R.id.actvSessionType);
        etSessionSpeaker = findViewById(R.id.etSessionSpeaker);
        etSessionRoom = findViewById(R.id.etSessionRoom);
        etSessionDescription = findViewById(R.id.etSessionDescription);
    }

    private void setupDropdown() {
        ArrayAdapter<String> typeAdapter = new ArrayAdapter<>(
                this, android.R.layout.simple_dropdown_item_1line, Constants.SESSION_TYPES);
        actvSessionType.setAdapter(typeAdapter);
    }

    private void loadInitialData() {
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        isEditMode = getIntent().getBooleanExtra(Constants.EXTRA_IS_EDIT_MODE, false);
        Session existing = (Session) getIntent().getSerializableExtra(Constants.EXTRA_SESSION);

        if (isEditMode && existing != null) {
            toolbar.setTitle("Edit Session");
            originalSessionId = existing.getSessionId();
            etSessionId.setText(existing.getSessionId());
            etSessionName.setText(existing.getName());
            etSessionTime.setText(existing.getTime());
            parseExistingTimes(existing.getTime());
            actvSessionType.setText(existing.getType(), false);
            etSessionSpeaker.setText(existing.getSpeaker());
            etSessionRoom.setText(existing.getRoom());
            etSessionDescription.setText(existing.getDescription());
        } else {
            toolbar.setTitle("Add Session");
            etSessionId.setText(dbHelper.generateNextSessionId());
            actvSessionType.setText(Constants.SESSION_TYPES[0], false);
        }
    }

    private void parseExistingTimes(String timeStr) {
        if (!ValidationUtils.isNotBlank(timeStr) || !timeStr.contains("-")) {
            return;
        }
        try {
            String[] parts = timeStr.split("-");
            String[] startParts = parts[0].trim().split(":");
            String[] endParts = parts[1].trim().split(":");
            startHour = Integer.parseInt(startParts[0]);
            startMinute = Integer.parseInt(startParts[1]);
            endHour = Integer.parseInt(endParts[0]);
            endMinute = Integer.parseInt(endParts[1]);
        } catch (Exception ignored) {
            // Keep defaults if custom format
        }
    }

    private void setupListeners() {
        MaterialButton btnPickStart = findViewById(R.id.btnPickStartTime);
        MaterialButton btnPickEnd = findViewById(R.id.btnPickEndTime);
        MaterialButton btnSaveSession = findViewById(R.id.btnSaveSession);

        btnPickStart.setOnClickListener(v -> showStartTimePicker(false));
        btnPickEnd.setOnClickListener(v -> showEndTimePicker());
        tilSessionTime.setEndIconOnClickListener(v -> showStartTimePicker(true));
        btnSaveSession.setOnClickListener(v -> validateAndSave());
    }

    private void showStartTimePicker(boolean chainEndPicker) {
        TimePickerDialog startPicker = new TimePickerDialog(
                this,
                (view, hourOfDay, minute) -> {
                    startHour = hourOfDay;
                    startMinute = minute;
                    if (endHour < startHour || (endHour == startHour && endMinute <= startMinute)) {
                        endHour = Math.min(23, startHour + 1);
                        endMinute = startMinute;
                    }
                    updateTimeField();
                    if (chainEndPicker) {
                        showEndTimePicker();
                    }
                },
                startHour,
                startMinute,
                true
        );
        startPicker.setTitle("Select Start Time");
        startPicker.show();
    }

    private void showEndTimePicker() {
        TimePickerDialog endPicker = new TimePickerDialog(
                this,
                (view, hourOfDay, minute) -> {
                    endHour = hourOfDay;
                    endMinute = minute;
                    updateTimeField();
                },
                endHour,
                endMinute,
                true
        );
        endPicker.setTitle("Select End Time");
        endPicker.show();
    }

    private void updateTimeField() {
        String formatted = String.format(
                Locale.UK,
                "%02d:%02d - %02d:%02d",
                startHour, startMinute, endHour, endMinute
        );
        etSessionTime.setText(formatted);
        tilSessionTime.setError(null);
    }

    private void validateAndSave() {
        tilSessionId.setError(null);
        tilSessionName.setError(null);
        tilSessionTime.setError(null);
        tilSessionType.setError(null);

        String sessionId = getTextValue(etSessionId);
        String name = getTextValue(etSessionName);
        String time = getTextValue(etSessionTime);
        String type = ValidationUtils.safeTrim(actvSessionType.getText().toString());
        String speaker = getTextValue(etSessionSpeaker);
        String room = getTextValue(etSessionRoom);
        String description = getTextValue(etSessionDescription);

        boolean valid = true;

        if (!ValidationUtils.isNotBlank(sessionId)) {
            tilSessionId.setError("Session ID is required.");
            valid = false;
        } else if (dbHelper.isSessionIdExists(sessionId, isEditMode ? originalSessionId : null)) {
            tilSessionId.setError("Session ID \"" + sessionId + "\" is already in use.");
            valid = false;
        }

        if (!ValidationUtils.isNotBlank(name)) {
            tilSessionName.setError("Session Name is required.");
            valid = false;
        }

        if (!ValidationUtils.isNotBlank(time)) {
            tilSessionTime.setError("Session Time is required.");
            valid = false;
        } else if (!ValidationUtils.isValidSessionTime(time)) {
            tilSessionTime.setError(
                    "Use HH:mm - HH:mm (e.g., 09:00 - 10:30) with End Time after Start Time.");
            valid = false;
        }

        if (!ValidationUtils.isNotBlank(type)) {
            tilSessionType.setError("Please select a Session Type.");
            valid = false;
        }

        if (!valid) {
            return;
        }

        Session session = new Session(
                sessionId,
                eventId,
                name,
                time,
                speaker,
                room,
                type,
                description
        );

        if (isEditMode) {
            int updated = dbHelper.updateSession(originalSessionId, session);
            if (updated > 0) {
                setResult(RESULT_OK);
                finish();
            } else {
                Snackbar.make(rootView, "Failed to update session.", Snackbar.LENGTH_LONG).show();
            }
        } else {
            boolean inserted = dbHelper.insertSession(session);
            if (inserted) {
                setResult(RESULT_OK);
                finish();
            } else {
                Snackbar.make(rootView, "Failed to save session.", Snackbar.LENGTH_LONG).show();
            }
        }
    }

    private static String getTextValue(TextInputEditText editText) {
        return editText.getText() == null ? "" : editText.getText().toString().trim();
    }
}
