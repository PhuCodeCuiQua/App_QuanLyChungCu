package com.example.quanlychungcu.feature.announcement.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.example.quanlychungcu.R;
import com.example.quanlychungcu.core.image.ImageLoader;
import com.example.quanlychungcu.core.model.Announcement;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

public final class AnnouncementAdminAdapter
        extends ListAdapter<Announcement, AnnouncementAdminAdapter.Holder> {
    private static final DiffUtil.ItemCallback<Announcement> DIFF =
            new DiffUtil.ItemCallback<Announcement>() {
                @Override
                public boolean areItemsTheSame(@NonNull Announcement previous,
                                               @NonNull Announcement current) {
                    return Objects.equals(previous.getId(), current.getId());
                }

                @Override
                public boolean areContentsTheSame(@NonNull Announcement previous,
                                                  @NonNull Announcement current) {
                    return Objects.equals(NewsSearch.heading(previous), NewsSearch.heading(current))
                            && Objects.equals(previous.getBody(), current.getBody())
                            && Objects.equals(previous.getImageUrls(), current.getImageUrls())
                            && Objects.equals(previous.getCreatedAt(), current.getCreatedAt());
                }
            };

    private final ImageLoader imageLoader = new ImageLoader();
    private final OnAnnouncementActionListener listener;

    public AnnouncementAdminAdapter(OnAnnouncementActionListener listener) {
        super(DIFF);
        this.listener = listener;
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_announcement_admin, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        Announcement announcement = getItem(position);
        holder.title.setText(NewsSearch.heading(announcement));
        showDate(holder.date, announcement.getCreatedAt());

        List<String> imageUrls = announcement.getImageUrls();
        if (imageUrls != null && !imageUrls.isEmpty()) {
            holder.image.setVisibility(View.VISIBLE);
            imageLoader.load(holder.image, imageUrls.get(0));
        } else {
            holder.image.setImageDrawable(null);
            holder.image.setVisibility(View.GONE);
        }

        holder.edit.setOnClickListener(view -> listener.onEdit(announcement));
        holder.delete.setOnClickListener(view -> listener.onDelete(announcement));
    }

    private void showDate(TextView view, Date date) {
        if (date == null) {
            view.setText(R.string.announcement_date_unavailable);
            return;
        }
        view.setText(new SimpleDateFormat("dd/MM/yyyy HH:mm", new Locale("vi", "VN"))
                .format(date));
    }

    public interface OnAnnouncementActionListener {
        void onEdit(Announcement announcement);

        void onDelete(Announcement announcement);
    }

    static final class Holder extends RecyclerView.ViewHolder {
        final ImageView image;
        final TextView title;
        final TextView date;
        final View edit;
        final View delete;

        Holder(View view) {
            super(view);
            image = view.findViewById(R.id.ivAnnouncementAdminImage);
            title = view.findViewById(R.id.tvAnnouncementAdminTitle);
            date = view.findViewById(R.id.tvAnnouncementAdminDate);
            edit = view.findViewById(R.id.btnAnnouncementAdminEdit);
            delete = view.findViewById(R.id.btnAnnouncementAdminDelete);
        }
    }
}
