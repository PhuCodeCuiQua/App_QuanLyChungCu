package com.example.quanlychungcu.feature.ticket.ui;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.quanlychungcu.R;
import com.example.quanlychungcu.core.model.Ticket;
import com.example.quanlychungcu.core.model.TicketCategory;
import com.example.quanlychungcu.core.model.TicketStatus;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class TicketAdminAdapter
        extends RecyclerView.Adapter<TicketAdminAdapter.TicketAdminViewHolder> {
    private final List<Ticket> tickets = new ArrayList<>();
    private final OnTicketClickListener clickListener;

    public TicketAdminAdapter(OnTicketClickListener clickListener) {
        this.clickListener = clickListener;
    }

    @NonNull
    @Override
    public TicketAdminViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View itemView = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_ticket_admin, parent, false);
        return new TicketAdminViewHolder(itemView);
    }

    @Override
    public void onBindViewHolder(@NonNull TicketAdminViewHolder holder, int position) {
        Ticket ticket = tickets.get(position);
        Context context = holder.itemView.getContext();
        holder.title.setText(valueOrUnavailable(context, ticket.getTitle()));
        holder.apartment.setText(valueOrUnavailable(context, ticket.getApartmentId()));
        holder.category.setText(categoryLabel(context, ticket.getCategory()));
        holder.status.setText(statusLabel(context, ticket.getStatus()));
        holder.status.setTextColor(ContextCompat.getColor(context, statusColor(ticket.getStatus())));
        holder.createdAt.setText(ticket.getCreatedAt() == null
                ? context.getString(R.string.ticket_value_unavailable)
                : new SimpleDateFormat("dd/MM/yyyy HH:mm", new Locale("vi", "VN"))
                        .format(ticket.getCreatedAt()));
        holder.itemView.setOnClickListener(view -> clickListener.onTicketClick(ticket));
    }

    @Override
    public int getItemCount() {
        return tickets.size();
    }

    public void submitTickets(List<Ticket> newTickets) {
        tickets.clear();
        if (newTickets != null) {
            tickets.addAll(newTickets);
        }
        notifyDataSetChanged();
    }

    private String categoryLabel(Context context, String category) {
        if (TicketCategory.ELECTRIC.equals(category)) {
            return context.getString(R.string.ticket_category_electric);
        }
        if (TicketCategory.WATER.equals(category)) {
            return context.getString(R.string.ticket_category_water);
        }
        if (TicketCategory.ELEVATOR.equals(category)) {
            return context.getString(R.string.ticket_category_elevator);
        }
        if (TicketCategory.SECURITY.equals(category)) {
            return context.getString(R.string.ticket_category_security);
        }
        if (TicketCategory.CLEANING.equals(category)) {
            return context.getString(R.string.ticket_category_cleaning);
        }
        if (TicketCategory.OTHER.equals(category)) {
            return context.getString(R.string.ticket_category_other);
        }
        return valueOrUnavailable(context, category);
    }

    private String statusLabel(Context context, String status) {
        if (TicketStatus.OPEN.equals(status)) {
            return context.getString(R.string.ticket_status_open);
        }
        if (TicketStatus.IN_PROGRESS.equals(status)) {
            return context.getString(R.string.ticket_status_in_progress);
        }
        if (TicketStatus.RESOLVED.equals(status)) {
            return context.getString(R.string.ticket_status_resolved);
        }
        return valueOrUnavailable(context, status);
    }

    private int statusColor(String status) {
        if (TicketStatus.OPEN.equals(status)) {
            return R.color.status_open;
        }
        if (TicketStatus.IN_PROGRESS.equals(status)) {
            return R.color.status_in_progress;
        }
        if (TicketStatus.RESOLVED.equals(status)) {
            return R.color.status_resolved;
        }
        return R.color.on_surface;
    }

    private String valueOrUnavailable(Context context, String value) {
        return value == null || value.isEmpty()
                ? context.getString(R.string.ticket_value_unavailable)
                : value;
    }

    public interface OnTicketClickListener {
        void onTicketClick(Ticket ticket);
    }

    static final class TicketAdminViewHolder extends RecyclerView.ViewHolder {
        private final TextView title;
        private final TextView apartment;
        private final TextView category;
        private final TextView status;
        private final TextView createdAt;

        TicketAdminViewHolder(@NonNull View itemView) {
            super(itemView);
            title = itemView.findViewById(R.id.tvTicketAdminTitle);
            apartment = itemView.findViewById(R.id.tvTicketAdminApartment);
            category = itemView.findViewById(R.id.tvTicketAdminCategory);
            status = itemView.findViewById(R.id.tvTicketAdminStatus);
            createdAt = itemView.findViewById(R.id.tvTicketAdminCreatedAt);
        }
    }
}
