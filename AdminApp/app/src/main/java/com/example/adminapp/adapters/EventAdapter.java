package com.example.adminapp.adapters;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.adminapp.R;
import com.example.adminapp.models.Event;
import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.List;

/**
 * RecyclerView Adapter for displaying Event cards on the main screen,
 * including status badges and linked session counts.
 */
public class EventAdapter extends RecyclerView.Adapter<EventAdapter.EventViewHolder> {

    public interface OnEventActionListener {
        void onEventClick(Event event);

        void onEventEditClick(Event event);

        void onEventDeleteClick(Event event);
    }

    private final List<Event> events = new ArrayList<>();
    private final OnEventActionListener listener;

    public EventAdapter(OnEventActionListener listener) {
        this.listener = listener;
    }

    public void setEvents(List<Event> newEvents) {
        events.clear();
        if (newEvents != null) {
            events.addAll(newEvents);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public EventViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_event, parent, false);
        return new EventViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull EventViewHolder holder, int position) {
        Event event = events.get(position);
        Context context = holder.itemView.getContext();

        holder.tvEventName.setText(event.getName());
        holder.tvEventType.setText(event.getType());
        holder.tvEventDate.setText(event.getDate());
        holder.tvEventLocation.setText(event.getLocation());
        holder.tvEventOrganiser.setText(event.getOrganiser());

        int count = event.getSessionCount();
        String countText = count == 1 ? "1 Session" : count + " Sessions";
        holder.tvSessionCount.setText(countText);
        holder.tvSessionCount.setBackgroundTintList(ColorStateList.valueOf(
                ContextCompat.getColor(context, R.color.chip_session_count_bg)));

        applyStatusStyle(context, holder.tvEventStatus, event.getStatus());

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onEventClick(event);
            }
        });
        holder.btnEditEvent.setOnClickListener(v -> {
            if (listener != null) {
                listener.onEventEditClick(event);
            }
        });
        holder.btnDeleteEvent.setOnClickListener(v -> {
            if (listener != null) {
                listener.onEventDeleteClick(event);
            }
        });
    }

    @Override
    public int getItemCount() {
        return events.size();
    }

    public static void applyStatusStyle(Context context, TextView badge, String status) {
        badge.setText(status);
        int bgColorRes;
        int textColorRes;
        if ("Completed".equalsIgnoreCase(status)) {
            bgColorRes = R.color.status_completed_bg;
            textColorRes = R.color.status_completed_text;
        } else if ("Cancelled".equalsIgnoreCase(status)) {
            bgColorRes = R.color.status_cancelled_bg;
            textColorRes = R.color.status_cancelled_text;
        } else {
            bgColorRes = R.color.status_upcoming_bg;
            textColorRes = R.color.status_upcoming_text;
        }
        badge.setBackgroundTintList(ColorStateList.valueOf(
                ContextCompat.getColor(context, bgColorRes)));
        badge.setTextColor(ContextCompat.getColor(context, textColorRes));
    }

    static class EventViewHolder extends RecyclerView.ViewHolder {
        final TextView tvEventName;
        final TextView tvEventStatus;
        final TextView tvEventType;
        final TextView tvSessionCount;
        final TextView tvEventDate;
        final TextView tvEventLocation;
        final TextView tvEventOrganiser;
        final MaterialButton btnEditEvent;
        final MaterialButton btnDeleteEvent;

        EventViewHolder(@NonNull View itemView) {
            super(itemView);
            tvEventName = itemView.findViewById(R.id.tvEventName);
            tvEventStatus = itemView.findViewById(R.id.tvEventStatus);
            tvEventType = itemView.findViewById(R.id.tvEventType);
            tvSessionCount = itemView.findViewById(R.id.tvSessionCount);
            tvEventDate = itemView.findViewById(R.id.tvEventDate);
            tvEventLocation = itemView.findViewById(R.id.tvEventLocation);
            tvEventOrganiser = itemView.findViewById(R.id.tvEventOrganiser);
            btnEditEvent = itemView.findViewById(R.id.btnEditEvent);
            btnDeleteEvent = itemView.findViewById(R.id.btnDeleteEvent);
        }
    }
}
