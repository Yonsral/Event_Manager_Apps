package com.example.adminapp.activities;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.adminapp.R;
import com.example.adminapp.database.DatabaseHelper;
import com.example.adminapp.models.Event;
import com.example.adminapp.utils.Constants;
import com.example.adminapp.utils.ValidationUtils;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.Calendar;
import java.util.Locale;

/**
 * Activity for creating a new Event or editing an existing Event.
 * Performs strict field-level validation and duplicate (name + date) checking before
 * launching EventConfirmationActivity for user review.
 */
public class AddEditEventActivity extends AppCompatActivity {

    private DatabaseHelper dbHelper;
    private View rootView;

    private TextInputLayout tilEventName;
    private TextInputLayout tilEventDate;
    private TextInputLayout tilEventLocation;
    private TextInputLayout tilEventOrganiser;
    private TextInputLayout tilEventType;
    private TextInputLayout tilEventStatus;
    private TextInputLayout tilContactEmail;
    private TextInputLayout tilContactPhone;

    private TextInputEditText etEventName;
    private TextInputEditText etEventDate;
    private TextInputEditText etEventLocation;
    private TextInputEditText etEventOrganiser;
    private AutoCompleteTextView actvEventType;
    private AutoCompleteTextView actvEventStatus;
    private TextInputEditText etContactEmail;
    private TextInputEditText etContactPhone;
    private TextInputEditText etEventDescription;

    private boolean isEditMode = false;
    private long editingEventId = -1L;

    private final ActivityResultLauncher<Intent> confirmationLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    Event confirmedEvent = (Event) result.getData()
                            .getSerializableExtra(Constants.EXTRA_EVENT);
                    if (confirmedEvent != null) {
                        persistEvent(confirmedEvent);
                    }
                }
                // If RESULT_CANCELED ("Back to Edit"), keep form inputs intact so user can edit.
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_add_edit_event);

        rootView = findViewById(R.id.main);
        ViewCompat.setOnApplyWindowInsetsListener(rootView, (v, insets) -> {
            Insets bars = insets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.ime());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        dbHelper = DatabaseHelper.getInstance(this);
        initViews();
        setupDropdowns();
        loadEditDataIfPresent();
        setupListeners();
    }

    private void initViews() {
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationIcon(R.drawable.ic_arrow_back);
        toolbar.setNavigationOnClickListener(v -> finish());

        tilEventName = findViewById(R.id.tilEventName);
        tilEventDate = findViewById(R.id.tilEventDate);
        tilEventLocation = findViewById(R.id.tilEventLocation);
        tilEventOrganiser = findViewById(R.id.tilEventOrganiser);
        tilEventType = findViewById(R.id.tilEventType);
        tilEventStatus = findViewById(R.id.tilEventStatus);
        tilContactEmail = findViewById(R.id.tilContactEmail);
        tilContactPhone = findViewById(R.id.tilContactPhone);

        etEventName = findViewById(R.id.etEventName);
        etEventDate = findViewById(R.id.etEventDate);
        etEventLocation = findViewById(R.id.etEventLocation);
        etEventOrganiser = findViewById(R.id.etEventOrganiser);
        actvEventType = findViewById(R.id.actvEventType);
        actvEventStatus = findViewById(R.id.actvEventStatus);
        etContactEmail = findViewById(R.id.etContactEmail);
        etContactPhone = findViewById(R.id.etContactPhone);
        etEventDescription = findViewById(R.id.etEventDescription);
    }

    private void setupDropdowns() {
        ArrayAdapter<String> typeAdapter = new ArrayAdapter<>(
                this, android.R.layout.simple_dropdown_item_1line, Constants.EVENT_TYPES);
        actvEventType.setAdapter(typeAdapter);

        ArrayAdapter<String> statusAdapter = new ArrayAdapter<>(
                this, android.R.layout.simple_dropdown_item_1line, Constants.EVENT_STATUSES);
        actvEventStatus.setAdapter(statusAdapter);
    }

    private void loadEditDataIfPresent() {
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        isEditMode = getIntent().getBooleanExtra(Constants.EXTRA_IS_EDIT_MODE, false);
        Event existing = (Event) getIntent().getSerializableExtra(Constants.EXTRA_EVENT);

        if (isEditMode && existing != null) {
            editingEventId = existing.getId();
            toolbar.setTitle("Edit Event");
            etEventName.setText(existing.getName());
            etEventDate.setText(existing.getDate());
            etEventLocation.setText(existing.getLocation());
            etEventOrganiser.setText(existing.getOrganiser());
            actvEventType.setText(existing.getType(), false);
            actvEventStatus.setText(existing.getStatus(), false);
            etContactEmail.setText(existing.getContactEmail());
            etContactPhone.setText(existing.getContactPhone());
            etEventDescription.setText(existing.getDescription());
        } else {
            toolbar.setTitle("Add New Event");
            actvEventType.setText(Constants.EVENT_TYPES[0], false);
            actvEventStatus.setText(Constants.EVENT_STATUSES[0], false);
        }
    }

    private void setupListeners() {
        tilEventDate.setEndIconOnClickListener(v -> showDatePicker());
        MaterialButton btnReviewEvent = findViewById(R.id.btnReviewEvent);
        btnReviewEvent.setOnClickListener(v -> validateAndProceed());
    }

    private void showDatePicker() {
        Calendar cal = Calendar.getInstance();
        String current = getTextValue(etEventDate);
        if (ValidationUtils.isValidDate(current)) {
            String[] parts = current.split("/");
            cal.set(
                    Integer.parseInt(parts[2]),
                    Integer.parseInt(parts[1]) - 1,
                    Integer.parseInt(parts[0])
            );
        }

        DatePickerDialog dialog = new DatePickerDialog(
                this,
                (view, year, month, dayOfMonth) -> {
                    String formatted = String.format(
                            Locale.UK, "%02d/%02d/%04d", dayOfMonth, month + 1, year);
                    etEventDate.setText(formatted);
                    tilEventDate.setError(null);
                },
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH),
                cal.get(Calendar.DAY_OF_MONTH)
        );
        dialog.show();
    }

    private void clearErrors() {
        tilEventName.setError(null);
        tilEventDate.setError(null);
        tilEventLocation.setError(null);
        tilEventOrganiser.setError(null);
        tilEventType.setError(null);
        tilEventStatus.setError(null);
        tilContactEmail.setError(null);
        tilContactPhone.setError(null);
    }

    private void validateAndProceed() {
        clearErrors();

        String name = getTextValue(etEventName);
        String date = getTextValue(etEventDate);
        String location = getTextValue(etEventLocation);
        String organiser = getTextValue(etEventOrganiser);
        String type = ValidationUtils.safeTrim(actvEventType.getText().toString());
        String status = ValidationUtils.safeTrim(actvEventStatus.getText().toString());
        String email = getTextValue(etContactEmail);
        String phone = getTextValue(etContactPhone);
        String description = getTextValue(etEventDescription);

        boolean valid = true;

        if (!ValidationUtils.isNotBlank(name)) {
            tilEventName.setError("Event Name is required.");
            valid = false;
        }
        if (!ValidationUtils.isNotBlank(date)) {
            tilEventDate.setError("Event Date is required (DD/MM/YYYY).");
            valid = false;
        } else if (!ValidationUtils.isValidDate(date)) {
            tilEventDate.setError("Invalid date. Use DD/MM/YYYY format (e.g., 25/12/2026).");
            valid = false;
        }
        if (!ValidationUtils.isNotBlank(location)) {
            tilEventLocation.setError("Event Location is required.");
            valid = false;
        }
        if (!ValidationUtils.isNotBlank(organiser)) {
            tilEventOrganiser.setError("Event Organiser is required.");
            valid = false;
        }
        if (!ValidationUtils.isNotBlank(type)) {
            tilEventType.setError("Please select an Event Type.");
            valid = false;
        }
        if (!ValidationUtils.isNotBlank(status)) {
            tilEventStatus.setError("Please select an Event Status.");
            valid = false;
        }
        if (!ValidationUtils.isValidOptionalEmail(email)) {
            tilContactEmail.setError("Enter a valid email address (e.g., admin@gre.ac.uk).");
            valid = false;
        }
        if (!ValidationUtils.isValidOptionalPhone(phone)) {
            tilContactPhone.setError("Enter a valid phone number (7–15 digits).");
            valid = false;
        }

        if (!valid) {
            return;
        }

        // Duplicate Event Prevention: reject events sharing both Name (case-insensitive) and Date.
        long excludeId = isEditMode ? editingEventId : -1L;
        if (dbHelper.isDuplicateEvent(name, date, excludeId)) {
            tilEventName.setError("An event with this name already exists on " + date + ".");
            tilEventDate.setError("Duplicate event on this date.");
            Snackbar.make(rootView,
                    "Duplicate event detected: \"" + name + "\" on " + date + " already exists.",
                    Snackbar.LENGTH_LONG).show();
            return;
        }

        Event candidate = new Event(
                isEditMode ? editingEventId : 0L,
                name,
                date,
                location,
                organiser,
                type,
                status,
                description,
                email,
                phone
        );

        Intent confirmIntent = new Intent(this, EventConfirmationActivity.class);
        confirmIntent.putExtra(Constants.EXTRA_EVENT, candidate);
        confirmIntent.putExtra(Constants.EXTRA_IS_EDIT_MODE, isEditMode);
        confirmationLauncher.launch(confirmIntent);
    }

    private void persistEvent(Event confirmedEvent) {
        if (isEditMode) {
            int updated = dbHelper.updateEvent(confirmedEvent);
            if (updated > 0) {
                setResult(RESULT_OK);
                finish();
            } else {
                Snackbar.make(rootView, "Failed to update event in database.",
                        Snackbar.LENGTH_LONG).show();
            }
        } else {
            long newId = dbHelper.insertEvent(confirmedEvent);
            if (newId != -1) {
                setResult(RESULT_OK);
                finish();
            } else {
                Snackbar.make(rootView, "Failed to save event in database.",
                        Snackbar.LENGTH_LONG).show();
            }
        }
    }

    private static String getTextValue(TextInputEditText editText) {
        return editText.getText() == null ? "" : editText.getText().toString().trim();
    }
}
