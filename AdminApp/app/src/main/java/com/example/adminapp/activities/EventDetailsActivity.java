package com.example.adminapp.activities;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.os.Build;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.adminapp.R;
import com.example.adminapp.adapters.EventAdapter;
import com.example.adminapp.adapters.SessionAdapter;
import com.example.adminapp.database.DatabaseHelper;
import com.example.adminapp.models.Event;
import com.example.adminapp.models.Session;
import com.example.adminapp.utils.Constants;
import com.example.adminapp.utils.QrCodeUtils;
import com.example.adminapp.utils.ScheduleExportUtils;
import com.example.adminapp.utils.ValidationUtils;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputEditText;

import java.io.IOException;
import java.util.List;
import java.util.Locale;

/**
 * Displays complete Event details, Export Schedule controls, real-time Session search,
 * and full Add/Edit/Delete + QR Code generation for all Sessions linked to this Event.
 */
public class EventDetailsActivity extends AppCompatActivity
        implements SessionAdapter.OnSessionActionListener {

    private DatabaseHelper dbHelper;
    private SessionAdapter sessionAdapter;
    private long eventId = -1L;
    private Event currentEvent;
    private String sessionSearchQuery = "";

    private View rootView;
    private MaterialToolbar toolbar;
    private TextView tvDetailEventName;
    private TextView tvDetailStatus;
    private TextView tvDetailType;
    private TextView tvDetailDate;
    private TextView tvDetailLocation;
    private TextView tvDetailOrganiser;
    private TextView tvDetailContact;
    private TextView tvDetailDescription;
    private TextView tvSessionsHeader;
    private RecyclerView rvSessions;
    private LinearLayout layoutEmptySessions;
    private TextView tvEmptySessionsTitle;
    private TextView tvEmptySessionsSubtitle;

    private final ActivityResultLauncher<Intent> refreshLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK) {
                    loadEventAndSessions();
                }
            });

    private final ActivityResultLauncher<String> storagePermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) {
                    performSaveCsvToDownloads();
                } else {
                    Snackbar.make(rootView,
                            "Storage permission is required on Android 9 and below to save to Downloads.",
                            Snackbar.LENGTH_LONG).show();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_event_details);

        rootView = findViewById(R.id.main);
        ViewCompat.setOnApplyWindowInsetsListener(rootView, (v, insets) -> {
            Insets bars = insets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.ime());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        eventId = getIntent().getLongExtra(Constants.EXTRA_EVENT_ID, -1L);
        if (eventId <= 0) {
            Toast.makeText(this, "Invalid event selected.", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        dbHelper = DatabaseHelper.getInstance(this);
        initViews();
        setupListeners();
        loadEventAndSessions();
    }

    private void initViews() {
        toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationIcon(R.drawable.ic_arrow_back);
        toolbar.setNavigationOnClickListener(v -> finish());

        tvDetailEventName = findViewById(R.id.tvDetailEventName);
        tvDetailStatus = findViewById(R.id.tvDetailStatus);
        tvDetailType = findViewById(R.id.tvDetailType);
        tvDetailDate = findViewById(R.id.tvDetailDate);
        tvDetailLocation = findViewById(R.id.tvDetailLocation);
        tvDetailOrganiser = findViewById(R.id.tvDetailOrganiser);
        tvDetailContact = findViewById(R.id.tvDetailContact);
        tvDetailDescription = findViewById(R.id.tvDetailDescription);
        tvSessionsHeader = findViewById(R.id.tvSessionsHeader);
        rvSessions = findViewById(R.id.rvSessions);
        layoutEmptySessions = findViewById(R.id.layoutEmptySessions);
        tvEmptySessionsTitle = findViewById(R.id.tvEmptySessionsTitle);
        tvEmptySessionsSubtitle = findViewById(R.id.tvEmptySessionsSubtitle);

        sessionAdapter = new SessionAdapter(this);
        rvSessions.setLayoutManager(new LinearLayoutManager(this));
        rvSessions.setAdapter(sessionAdapter);
    }

    private void setupListeners() {
        toolbar.setOnMenuItemClickListener(item -> {
            int id = item.getItemId();
            if (id == R.id.action_export_schedule) {
                showExportOptionsDialog();
                return true;
            } else if (id == R.id.action_edit_event) {
                openEditEvent();
                return true;
            } else if (id == R.id.action_delete_event) {
                confirmDeleteEvent();
                return true;
            }
            return false;
        });

        MaterialButton btnExport = findViewById(R.id.btnExportSchedule);
        MaterialButton btnEdit = findViewById(R.id.btnDetailEditEvent);
        MaterialButton btnDelete = findViewById(R.id.btnDetailDeleteEvent);
        ExtendedFloatingActionButton fabAddSession = findViewById(R.id.fabAddSession);
        TextInputEditText etSearchSessions = findViewById(R.id.etSearchSessions);

        btnExport.setOnClickListener(v -> showExportOptionsDialog());
        btnEdit.setOnClickListener(v -> openEditEvent());
        btnDelete.setOnClickListener(v -> confirmDeleteEvent());

        fabAddSession.setOnClickListener(v -> {
            if (currentEvent == null) {
                return;
            }
            Intent intent = new Intent(this, AddEditSessionActivity.class);
            intent.putExtra(Constants.EXTRA_EVENT_ID, currentEvent.getId());
            intent.putExtra(Constants.EXTRA_EVENT_NAME, currentEvent.getName());
            refreshLauncher.launch(intent);
        });

        etSearchSessions.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
                // Not used
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                sessionSearchQuery = s == null ? "" : s.toString();
                loadSessionsOnly();
            }

            @Override
            public void afterTextChanged(Editable s) {
                // Not used
            }
        });
    }

    private void loadEventAndSessions() {
        currentEvent = dbHelper.getEventById(eventId);
        if (currentEvent == null) {
            Toast.makeText(this, "Event no longer exists.", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        toolbar.setTitle(currentEvent.getName());
        tvDetailEventName.setText(currentEvent.getName());
        EventAdapter.applyStatusStyle(this, tvDetailStatus, currentEvent.getStatus());
        tvDetailType.setText(currentEvent.getType());
        tvDetailDate.setText(currentEvent.getDate());
        tvDetailLocation.setText(currentEvent.getLocation());
        tvDetailOrganiser.setText("Organiser: " + currentEvent.getOrganiser());

        StringBuilder contact = new StringBuilder();
        if (ValidationUtils.isNotBlank(currentEvent.getContactEmail())) {
            contact.append("Email: ").append(currentEvent.getContactEmail());
        }
        if (ValidationUtils.isNotBlank(currentEvent.getContactPhone())) {
            if (contact.length() > 0) {
                contact.append("  •  ");
            }
            contact.append("Phone: ").append(currentEvent.getContactPhone());
        }
        if (contact.length() > 0) {
            tvDetailContact.setVisibility(View.VISIBLE);
            tvDetailContact.setText(contact.toString());
        } else {
            tvDetailContact.setVisibility(View.GONE);
        }

        if (ValidationUtils.isNotBlank(currentEvent.getDescription())) {
            tvDetailDescription.setVisibility(View.VISIBLE);
            tvDetailDescription.setText(currentEvent.getDescription());
        } else {
            tvDetailDescription.setVisibility(View.GONE);
        }

        loadSessionsOnly();
    }

    private void loadSessionsOnly() {
        int totalCount = dbHelper.getSessionCountForEvent(eventId);
        tvSessionsHeader.setText(String.format(Locale.UK, "Sessions (%d)", totalCount));

        List<Session> filteredSessions =
                dbHelper.searchSessionsForEvent(eventId, sessionSearchQuery);
        sessionAdapter.setSessions(filteredSessions);

        if (filteredSessions.isEmpty()) {
            rvSessions.setVisibility(View.GONE);
            layoutEmptySessions.setVisibility(View.VISIBLE);
            if (ValidationUtils.isNotBlank(sessionSearchQuery)) {
                tvEmptySessionsTitle.setText("No Matching Sessions");
                tvEmptySessionsSubtitle.setText(R.string.no_matching_sessions);
            } else {
                tvEmptySessionsTitle.setText(R.string.no_sessions_title);
                tvEmptySessionsSubtitle.setText(R.string.no_sessions_subtitle);
            }
        } else {
            rvSessions.setVisibility(View.VISIBLE);
            layoutEmptySessions.setVisibility(View.GONE);
        }
    }

    private void openEditEvent() {
        if (currentEvent == null) {
            return;
        }
        Intent intent = new Intent(this, AddEditEventActivity.class);
        intent.putExtra(Constants.EXTRA_EVENT, currentEvent);
        intent.putExtra(Constants.EXTRA_IS_EDIT_MODE, true);
        refreshLauncher.launch(intent);
    }

    private void confirmDeleteEvent() {
        if (currentEvent == null) {
            return;
        }
        int sessionCount = dbHelper.getSessionCountForEvent(currentEvent.getId());
        String msg = sessionCount > 0
                ? String.format(Locale.UK,
                "Delete \"%s\"? All %d linked session(s) will also be cascade-deleted.",
                currentEvent.getName(), sessionCount)
                : String.format(Locale.UK, "Delete \"%s\"?", currentEvent.getName());

        new MaterialAlertDialogBuilder(this)
                .setTitle("Delete Event")
                .setMessage(msg)
                .setPositiveButton("Delete", (dialog, which) -> {
                    dbHelper.deleteEvent(currentEvent.getId());
                    Toast.makeText(this, "Event deleted.", Toast.LENGTH_SHORT).show();
                    finish();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showExportOptionsDialog() {
        if (currentEvent == null) {
            return;
        }
        String[] options = {
                "Share Schedule (Text)",
                "Share Schedule (CSV)",
                "Save CSV to Downloads"
        };
        new MaterialAlertDialogBuilder(this)
                .setTitle("Export Event Schedule")
                .setItems(options, (dialog, which) -> {
                    List<Session> allSessions = dbHelper.getSessionsForEvent(currentEvent.getId());
                    if (which == 0) {
                        ScheduleExportUtils.shareTextSchedule(this, currentEvent, allSessions);
                    } else if (which == 1) {
                        try {
                            ScheduleExportUtils.shareCsvSchedule(this, currentEvent, allSessions);
                        } catch (IOException e) {
                            Snackbar.make(rootView, "CSV export failed: " + e.getMessage(),
                                    Snackbar.LENGTH_LONG).show();
                        }
                    } else {
                        saveCsvWithPermissionCheck();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void saveCsvWithPermissionCheck() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q &&
                ContextCompat.checkSelfPermission(this, Manifest.permission.WRITE_EXTERNAL_STORAGE)
                        != PackageManager.PERMISSION_GRANTED) {
            storagePermissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE);
            return;
        }
        performSaveCsvToDownloads();
    }

    private void performSaveCsvToDownloads() {
        if (currentEvent == null) {
            return;
        }
        try {
            List<Session> allSessions = dbHelper.getSessionsForEvent(currentEvent.getId());
            String savedName = ScheduleExportUtils.saveCsvToDownloads(
                    this, currentEvent, allSessions);
            Snackbar.make(rootView,
                    "Saved to Downloads: " + savedName,
                    Snackbar.LENGTH_LONG).show();
        } catch (IOException e) {
            Snackbar.make(rootView,
                    "Failed to save CSV: " + e.getMessage(),
                    Snackbar.LENGTH_LONG).show();
        }
    }

    @Override
    public void onShowQrClick(Session session) {
        String eventName = currentEvent != null ? currentEvent.getName() : "";
        String payload = QrCodeUtils.buildSessionQrPayload(session, eventName);
        Bitmap qrBitmap = QrCodeUtils.generateQrBitmap(payload, 640);

        if (qrBitmap == null) {
            Snackbar.make(rootView, "Unable to generate QR code for this session.",
                    Snackbar.LENGTH_LONG).show();
            return;
        }

        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_session_qr, null);
        TextView tvTitle = dialogView.findViewById(R.id.tvQrSessionTitle);
        TextView tvId = dialogView.findViewById(R.id.tvQrSessionId);
        ImageView ivQr = dialogView.findViewById(R.id.ivQrCode);
        TextView tvDetails = dialogView.findViewById(R.id.tvQrDetails);

        tvTitle.setText(session.getName());
        tvId.setText(session.getSessionId());
        ivQr.setImageBitmap(qrBitmap);

        String speaker = ValidationUtils.isNotBlank(session.getSpeaker())
                ? session.getSpeaker() : "TBA";
        String room = ValidationUtils.isNotBlank(session.getRoom())
                ? session.getRoom() : "TBA";
        tvDetails.setText(String.format(
                Locale.UK, "%s • Room: %s • Speaker: %s",
                session.getTime(), room, speaker));

        new MaterialAlertDialogBuilder(this)
                .setTitle("Session QR Pass")
                .setView(dialogView)
                .setPositiveButton("Close", null)
                .setNeutralButton("Share Details", (dialog, which) -> {
                    Intent share = new Intent(Intent.ACTION_SEND);
                    share.setType("text/plain");
                    share.putExtra(Intent.EXTRA_SUBJECT, session.getName() + " (" + session.getSessionId() + ")");
                    share.putExtra(Intent.EXTRA_TEXT, payload);
                    startActivity(Intent.createChooser(share, "Share Session Details"));
                })
                .show();
    }

    @Override
    public void onEditSessionClick(Session session) {
        Intent intent = new Intent(this, AddEditSessionActivity.class);
        intent.putExtra(Constants.EXTRA_EVENT_ID, eventId);
        intent.putExtra(Constants.EXTRA_EVENT_NAME,
                currentEvent != null ? currentEvent.getName() : "");
        intent.putExtra(Constants.EXTRA_SESSION, session);
        intent.putExtra(Constants.EXTRA_IS_EDIT_MODE, true);
        refreshLauncher.launch(intent);
    }

    @Override
    public void onDeleteSessionClick(Session session) {
        new MaterialAlertDialogBuilder(this)
                .setTitle("Delete Session")
                .setMessage("Delete session \"" + session.getName()
                        + "\" (" + session.getSessionId() + ")?")
                .setPositiveButton("Delete", (dialog, which) -> {
                    int deleted = dbHelper.deleteSession(session.getSessionId());
                    if (deleted > 0) {
                        loadSessionsOnly();
                        Snackbar.make(rootView, "Session deleted.", Snackbar.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }
}
