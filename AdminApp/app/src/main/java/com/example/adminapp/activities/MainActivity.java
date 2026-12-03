package com.example.adminapp.activities;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.adminapp.R;
import com.example.adminapp.adapters.EventAdapter;
import com.example.adminapp.database.DatabaseHelper;
import com.example.adminapp.models.Event;
import com.example.adminapp.network.FirebaseSyncManager;
import com.example.adminapp.utils.Constants;
import com.example.adminapp.utils.ValidationUtils;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Main screen displaying all local SQLite Events with session counts, real-time basic search,
 * advanced search (date & organiser), and one-click Firebase Realtime Database synchronization.
 */
public class MainActivity extends AppCompatActivity implements EventAdapter.OnEventActionListener {

    private DatabaseHelper dbHelper;
    private FirebaseSyncManager syncManager;
    private EventAdapter eventAdapter;

    private MaterialToolbar toolbar;
    private LinearProgressIndicator progressSync;
    private TextInputEditText etSearchEvents;
    private MaterialCardView cardActiveFilter;
    private TextView tvActiveFilter;
    private TextView tvSyncStatus;
    private MaterialButton btnSyncNow;
    private RecyclerView rvEvents;
    private LinearLayout layoutEmptyEvents;
    private TextView tvEmptyTitle;
    private TextView tvEmptySubtitle;
    private View rootView;

    private String activeBasicQuery = "";
    private String activeDateFilter = "";
    private String activeOrganiserFilter = "";
    private boolean isSyncing = false;

    private final ActivityResultLauncher<Intent> eventFormLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK) {
                    markLocalChangesPending();
                    loadEvents();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        rootView = findViewById(R.id.main);
        ViewCompat.setOnApplyWindowInsetsListener(rootView, (v, insets) -> {
            Insets bars = insets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.ime());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        dbHelper = DatabaseHelper.getInstance(this);
        dbHelper.seedSampleDataIfNeeded(this);
        syncManager = new FirebaseSyncManager();

        initViews();
        setupListeners();
        loadEvents();
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Refresh session counts and event state when returning from EventDetailsActivity.
        loadEvents();
    }

    private void initViews() {
        toolbar = findViewById(R.id.toolbar);
        progressSync = findViewById(R.id.progressSync);
        etSearchEvents = findViewById(R.id.etSearchEvents);
        cardActiveFilter = findViewById(R.id.cardActiveFilter);
        tvActiveFilter = findViewById(R.id.tvActiveFilter);
        tvSyncStatus = findViewById(R.id.tvSyncStatus);
        btnSyncNow = findViewById(R.id.btnSyncNow);
        rvEvents = findViewById(R.id.rvEvents);
        layoutEmptyEvents = findViewById(R.id.layoutEmptyEvents);
        tvEmptyTitle = findViewById(R.id.tvEmptyTitle);
        tvEmptySubtitle = findViewById(R.id.tvEmptySubtitle);

        eventAdapter = new EventAdapter(this);
        rvEvents.setLayoutManager(new LinearLayoutManager(this));
        rvEvents.setAdapter(eventAdapter);
    }

    private void setupListeners() {
        toolbar.setOnMenuItemClickListener(item -> {
            int id = item.getItemId();
            if (id == R.id.action_sync_cloud) {
                triggerCloudSync();
                return true;
            } else if (id == R.id.action_advanced_search) {
                showAdvancedSearchDialog();
                return true;
            }
            return false;
        });

        btnSyncNow.setOnClickListener(v -> triggerCloudSync());

        MaterialButton btnClearFilter = findViewById(R.id.btnClearFilter);
        btnClearFilter.setOnClickListener(v -> {
            activeDateFilter = "";
            activeOrganiserFilter = "";
            updateFilterBanner();
            loadEvents();
        });

        ExtendedFloatingActionButton fabAddEvent = findViewById(R.id.fabAddEvent);
        fabAddEvent.setOnClickListener(v -> {
            Intent intent = new Intent(this, AddEditEventActivity.class);
            eventFormLauncher.launch(intent);
        });

        etSearchEvents.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
                // Not used
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                activeBasicQuery = s == null ? "" : s.toString();
                loadEvents();
            }

            @Override
            public void afterTextChanged(Editable s) {
                // Not used
            }
        });
    }

    private void loadEvents() {
        List<Event> events = dbHelper.queryEvents(
                activeBasicQuery, activeDateFilter, activeOrganiserFilter);
        eventAdapter.setEvents(events);

        int count = events.size();
        boolean hasFilter = ValidationUtils.isNotBlank(activeBasicQuery)
                || ValidationUtils.isNotBlank(activeDateFilter)
                || ValidationUtils.isNotBlank(activeOrganiserFilter);

        toolbar.setSubtitle(count == 1 ? "1 Event" : count + " Events");

        if (events.isEmpty()) {
            rvEvents.setVisibility(View.GONE);
            layoutEmptyEvents.setVisibility(View.VISIBLE);
            if (hasFilter) {
                tvEmptyTitle.setText("No Matching Events");
                tvEmptySubtitle.setText(R.string.no_matching_events);
            } else {
                tvEmptyTitle.setText(R.string.no_events_title);
                tvEmptySubtitle.setText(R.string.no_events_subtitle);
            }
        } else {
            rvEvents.setVisibility(View.VISIBLE);
            layoutEmptyEvents.setVisibility(View.GONE);
        }
    }

    private void updateFilterBanner() {
        boolean hasDate = ValidationUtils.isNotBlank(activeDateFilter);
        boolean hasOrganiser = ValidationUtils.isNotBlank(activeOrganiserFilter);

        if (!hasDate && !hasOrganiser) {
            cardActiveFilter.setVisibility(View.GONE);
            return;
        }

        StringBuilder summary = new StringBuilder("Filtered by: ");
        if (hasDate) {
            summary.append("Date=").append(activeDateFilter.trim());
        }
        if (hasOrganiser) {
            if (hasDate) {
                summary.append(" • ");
            }
            summary.append("Organiser=").append(activeOrganiserFilter.trim());
        }
        tvActiveFilter.setText(summary.toString());
        cardActiveFilter.setVisibility(View.VISIBLE);
    }

    private void showAdvancedSearchDialog() {
        View dialogView = LayoutInflater.from(this)
                .inflate(R.layout.dialog_advanced_search, null);

        TextInputLayout tilFilterDate = dialogView.findViewById(R.id.tilFilterDate);
        TextInputEditText etFilterDate = dialogView.findViewById(R.id.etFilterDate);
        TextInputEditText etFilterOrganiser = dialogView.findViewById(R.id.etFilterOrganiser);

        etFilterDate.setText(activeDateFilter);
        etFilterOrganiser.setText(activeOrganiserFilter);

        tilFilterDate.setEndIconOnClickListener(v -> showDatePickerInto(etFilterDate));

        new MaterialAlertDialogBuilder(this)
                .setTitle("Advanced Event Search")
                .setView(dialogView)
                .setPositiveButton("Apply Filter", (dialog, which) -> {
                    activeDateFilter = etFilterDate.getText() == null
                            ? "" : etFilterDate.getText().toString().trim();
                    activeOrganiserFilter = etFilterOrganiser.getText() == null
                            ? "" : etFilterOrganiser.getText().toString().trim();
                    updateFilterBanner();
                    loadEvents();
                })
                .setNeutralButton("Reset", (dialog, which) -> {
                    activeDateFilter = "";
                    activeOrganiserFilter = "";
                    updateFilterBanner();
                    loadEvents();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showDatePickerInto(TextInputEditText target) {
        Calendar cal = Calendar.getInstance();
        DatePickerDialog picker = new DatePickerDialog(
                this,
                (view, year, month, dayOfMonth) -> {
                    String formatted = String.format(
                            Locale.UK, "%02d/%02d/%04d", dayOfMonth, month + 1, year);
                    target.setText(formatted);
                },
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH),
                cal.get(Calendar.DAY_OF_MONTH)
        );
        picker.show();
    }

    private void triggerCloudSync() {
        if (isSyncing) {
            return;
        }
        if (!FirebaseSyncManager.isNetworkAvailable(this)) {
            Snackbar.make(rootView,
                    "Offline: Cannot sync to Firebase without an internet connection.",
                    Snackbar.LENGTH_LONG).show();
            return;
        }

        setSyncingUi(true);
        syncManager.syncAllEventsToCloud(this, new FirebaseSyncManager.SyncCallback() {
            @Override
            public void onSyncSuccess(int eventCount, int sessionCount) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                setSyncingUi(false);
                String timeNow = new SimpleDateFormat("HH:mm:ss", Locale.UK).format(new Date());
                tvSyncStatus.setText(String.format(
                        Locale.UK,
                        "Synced at %s (%d events, %d sessions)",
                        timeNow, eventCount, sessionCount));
                Snackbar.make(rootView,
                        "Cloud sync complete: " + eventCount + " event(s) uploaded to Firebase.",
                        Snackbar.LENGTH_LONG).show();
            }

            @Override
            public void onSyncError(String errorMessage) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                setSyncingUi(false);
                tvSyncStatus.setText("Last cloud sync failed • Local data safe");
                Snackbar.make(rootView, errorMessage, Snackbar.LENGTH_LONG).show();
            }
        });
    }

    private void setSyncingUi(boolean syncing) {
        isSyncing = syncing;
        progressSync.setVisibility(syncing ? View.VISIBLE : View.GONE);
        btnSyncNow.setEnabled(!syncing);
        if (syncing) {
            tvSyncStatus.setText("Syncing local database to Firebase…");
        }
    }

    private void markLocalChangesPending() {
        tvSyncStatus.setText("Local changes pending • Tap Sync to update Firebase");
    }

    @Override
    public void onEventClick(Event event) {
        Intent intent = new Intent(this, EventDetailsActivity.class);
        intent.putExtra(Constants.EXTRA_EVENT_ID, event.getId());
        startActivity(intent);
    }

    @Override
    public void onEventEditClick(Event event) {
        Event fullEvent = dbHelper.getEventById(event.getId());
        if (fullEvent == null) {
            return;
        }
        Intent intent = new Intent(this, AddEditEventActivity.class);
        intent.putExtra(Constants.EXTRA_EVENT, fullEvent);
        intent.putExtra(Constants.EXTRA_IS_EDIT_MODE, true);
        eventFormLauncher.launch(intent);
    }

    @Override
    public void onEventDeleteClick(Event event) {
        int sessionCount = dbHelper.getSessionCountForEvent(event.getId());
        String warning = sessionCount > 0
                ? String.format(Locale.UK,
                "Delete \"%s\"? This will also cascade-delete all %d linked session(s).",
                event.getName(), sessionCount)
                : String.format(Locale.UK, "Delete \"%s\"?", event.getName());

        new MaterialAlertDialogBuilder(this)
                .setTitle("Delete Event")
                .setMessage(warning)
                .setPositiveButton("Delete", (dialog, which) -> {
                    int deleted = dbHelper.deleteEvent(event.getId());
                    if (deleted > 0) {
                        markLocalChangesPending();
                        loadEvents();
                        Snackbar.make(rootView,
                                "Event deleted locally. Sync to update Firebase.",
                                Snackbar.LENGTH_LONG).show();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }
}
