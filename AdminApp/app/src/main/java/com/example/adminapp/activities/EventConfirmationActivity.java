package com.example.adminapp.activities;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.adminapp.R;
import com.example.adminapp.models.Event;
import com.example.adminapp.utils.Constants;
import com.example.adminapp.utils.ValidationUtils;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;

/**
 * Confirmation screen displaying all validated Event details before saving.
 * Allows the user to either "Confirm & Save" or go "Back to Edit".
 */
public class EventConfirmationActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_event_confirmation);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationIcon(R.drawable.ic_arrow_back);
        toolbar.setNavigationOnClickListener(v -> {
            setResult(RESULT_CANCELED);
            finish();
        });

        Event event = (Event) getIntent().getSerializableExtra(Constants.EXTRA_EVENT);
        boolean isEditMode = getIntent().getBooleanExtra(Constants.EXTRA_IS_EDIT_MODE, false);
        if (event == null) {
            setResult(RESULT_CANCELED);
            finish();
            return;
        }

        toolbar.setTitle(isEditMode ? "Confirm Event Changes" : "Confirm New Event");
        bindEventPreview(event);

        MaterialButton btnBackToEdit = findViewById(R.id.btnBackToEdit);
        MaterialButton btnConfirmSave = findViewById(R.id.btnConfirmSave);

        btnBackToEdit.setOnClickListener(v -> {
            setResult(RESULT_CANCELED);
            finish();
        });

        btnConfirmSave.setOnClickListener(v -> {
            Intent resultIntent = new Intent();
            resultIntent.putExtra(Constants.EXTRA_EVENT, event);
            setResult(RESULT_OK, resultIntent);
            finish();
        });
    }

    private void bindEventPreview(Event event) {
        ((TextView) findViewById(R.id.tvConfirmName)).setText(event.getName());
        ((TextView) findViewById(R.id.tvConfirmDate)).setText(event.getDate());
        ((TextView) findViewById(R.id.tvConfirmLocation)).setText(event.getLocation());
        ((TextView) findViewById(R.id.tvConfirmOrganiser)).setText(event.getOrganiser());
        ((TextView) findViewById(R.id.tvConfirmTypeStatus))
                .setText(event.getType() + " • " + event.getStatus());

        ((TextView) findViewById(R.id.tvConfirmEmail)).setText(
                orPlaceholder(event.getContactEmail()));
        ((TextView) findViewById(R.id.tvConfirmPhone)).setText(
                orPlaceholder(event.getContactPhone()));
        ((TextView) findViewById(R.id.tvConfirmDescription)).setText(
                orPlaceholder(event.getDescription()));
    }

    private static String orPlaceholder(String value) {
        return ValidationUtils.isNotBlank(value) ? value : "Not provided";
    }
}
