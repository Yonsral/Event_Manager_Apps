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
import com.example.adminapp.models.Session;
import com.example.adminapp.utils.ValidationUtils;
import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.List;

/**
 * RecyclerView Adapter for displaying Session cards inside EventDetailsActivity,
 * including Show QR, Edit, and Delete actions.
 */
public class SessionAdapter extends RecyclerView.Adapter<SessionAdapter.SessionViewHolder> {

    public interface OnSessionActionListener {
        void onShowQrClick(Session session);

        void onEditSessionClick(Session session);

        void onDeleteSessionClick(Session session);
    }

    private final List<Session> sessions = new ArrayList<>();
    private final OnSessionActionListener listener;

    public SessionAdapter(OnSessionActionListener listener) {
        this.listener = listener;
    }

    public void setSessions(List<Session> newSessions) {
        sessions.clear();
        if (newSessions != null) {
            sessions.addAll(newSessions);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public SessionViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_session, parent, false);
        return new SessionViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull SessionViewHolder holder, int position) {
        Session session = sessions.get(position);
        Context context = holder.itemView.getContext();

        holder.tvSessionName.setText(session.getName());
        holder.tvSessionId.setText(session.getSessionId());
        holder.tvSessionId.setBackgroundTintList(ColorStateList.valueOf(
                ContextCompat.getColor(context, R.color.chip_session_count_bg)));

        holder.tvSessionTime.setText(session.getTime());
        holder.tvSessionType.setText(session.getType());

        holder.tvSessionSpeaker.setText(ValidationUtils.isNotBlank(session.getSpeaker())
                ? session.getSpeaker()
                : "Speaker: TBA");
        holder.tvSessionRoom.setText(ValidationUtils.isNotBlank(session.getRoom())
                ? session.getRoom()
                : "Room: TBA");

        if (ValidationUtils.isNotBlank(session.getDescription())) {
            holder.tvSessionDescription.setVisibility(View.VISIBLE);
            holder.tvSessionDescription.setText(session.getDescription());
        } else {
            holder.tvSessionDescription.setVisibility(View.GONE);
        }

        holder.btnShowQr.setOnClickListener(v -> {
            if (listener != null) {
                listener.onShowQrClick(session);
            }
        });
        holder.btnEditSession.setOnClickListener(v -> {
            if (listener != null) {
                listener.onEditSessionClick(session);
            }
        });
        holder.btnDeleteSession.setOnClickListener(v -> {
            if (listener != null) {
                listener.onDeleteSessionClick(session);
            }
        });
    }

    @Override
    public int getItemCount() {
        return sessions.size();
    }

    static class SessionViewHolder extends RecyclerView.ViewHolder {
        final TextView tvSessionName;
        final TextView tvSessionId;
        final TextView tvSessionTime;
        final TextView tvSessionType;
        final TextView tvSessionSpeaker;
        final TextView tvSessionRoom;
        final TextView tvSessionDescription;
        final MaterialButton btnShowQr;
        final MaterialButton btnEditSession;
        final MaterialButton btnDeleteSession;

        SessionViewHolder(@NonNull View itemView) {
            super(itemView);
            tvSessionName = itemView.findViewById(R.id.tvSessionName);
            tvSessionId = itemView.findViewById(R.id.tvSessionId);
            tvSessionTime = itemView.findViewById(R.id.tvSessionTime);
            tvSessionType = itemView.findViewById(R.id.tvSessionType);
            tvSessionSpeaker = itemView.findViewById(R.id.tvSessionSpeaker);
            tvSessionRoom = itemView.findViewById(R.id.tvSessionRoom);
            tvSessionDescription = itemView.findViewById(R.id.tvSessionDescription);
            btnShowQr = itemView.findViewById(R.id.btnShowQr);
            btnEditSession = itemView.findViewById(R.id.btnEditSession);
            btnDeleteSession = itemView.findViewById(R.id.btnDeleteSession);
        }
    }
}
