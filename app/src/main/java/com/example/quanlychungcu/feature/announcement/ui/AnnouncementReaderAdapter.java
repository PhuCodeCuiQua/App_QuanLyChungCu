package com.example.quanlychungcu.feature.announcement.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.example.quanlychungcu.R;
import com.example.quanlychungcu.core.model.Announcement;

import java.text.DateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.Objects;
import java.util.function.Consumer;

class AnnouncementReaderAdapter extends ListAdapter<Announcement, AnnouncementReaderAdapter.Holder> {
    private static final DiffUtil.ItemCallback<Announcement> DIFF = new DiffUtil.ItemCallback<Announcement>() {
        @Override
        public boolean areItemsTheSame(@NonNull Announcement previous, @NonNull Announcement current) {
            return Objects.equals(previous.getId(), current.getId());
        }

        @Override
        public boolean areContentsTheSame(@NonNull Announcement previous, @NonNull Announcement current) {
            return Objects.equals(NewsSearch.heading(previous), NewsSearch.heading(current))
                    && Objects.equals(previous.getBody(), current.getBody())
                    && Objects.equals(previous.getCreatedAt(), current.getCreatedAt());
        }
    };

    private final Consumer<Announcement> onClick;

    AnnouncementReaderAdapter(Consumer<Announcement> onClick) {
        super(DIFF);
        this.onClick = onClick;
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_announcement_reader, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        Announcement announcement = getItem(position);
        holder.title.setText(NewsSearch.heading(announcement));
        holder.body.setText(announcement.getBody());
        showDate(holder.date, announcement.getCreatedAt());
        holder.itemView.setOnClickListener(view -> {
            int currentPosition = holder.getBindingAdapterPosition();
            if (currentPosition != RecyclerView.NO_POSITION) {
                onClick.accept(getItem(currentPosition));
            }
        });
    }

    static void showDate(TextView view, Date date) {
        view.setVisibility(date == null ? View.GONE : View.VISIBLE);
        if (date != null) {
            view.setText(DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT,
                    Locale.forLanguageTag("vi-VN")).format(date));
        }
    }

    static class Holder extends RecyclerView.ViewHolder {
        final TextView title;
        final TextView date;
        final TextView body;

        Holder(View view) {
            super(view);
            title = view.findViewById(R.id.tvAnnouncementReaderTitle);
            date = view.findViewById(R.id.tvAnnouncementReaderDate);
            body = view.findViewById(R.id.tvAnnouncementReaderBody);
        }
    }
}
