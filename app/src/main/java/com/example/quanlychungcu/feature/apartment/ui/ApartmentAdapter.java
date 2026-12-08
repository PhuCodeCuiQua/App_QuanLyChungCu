package com.example.quanlychungcu.feature.apartment.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.example.quanlychungcu.R;
import com.example.quanlychungcu.core.model.Apartment;

import java.util.Objects;

class ApartmentAdapter extends ListAdapter<Apartment, ApartmentAdapter.Holder> {
    interface OnApartmentClick {
        void onClick(Apartment apartment);
    }

    private static final DiffUtil.ItemCallback<Apartment> DIFF =
            new DiffUtil.ItemCallback<Apartment>() {
                @Override
                public boolean areItemsTheSame(@NonNull Apartment oldItem, @NonNull Apartment newItem) {
                    return Objects.equals(oldItem.getId(), newItem.getId());
                }

                @Override
                public boolean areContentsTheSame(@NonNull Apartment oldItem, @NonNull Apartment newItem) {
                    return Objects.equals(oldItem.getCode(), newItem.getCode())
                            && oldItem.getFloor() == newItem.getFloor()
                            && oldItem.isActive() == newItem.isActive();
                }
            };

    private final OnApartmentClick onApartmentClick;

    ApartmentAdapter(OnApartmentClick onApartmentClick) {
        super(DIFF);
        this.onApartmentClick = onApartmentClick;
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_apartment, parent, false);
        return new Holder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        Apartment apartment = getItem(position);
        holder.code.setText(apartment.getCode());
        String status = holder.itemView.getContext().getString(apartment.isActive()
                ? R.string.apartment_active : R.string.apartment_inactive);
        holder.summary.setText(holder.itemView.getContext().getString(
                R.string.apartment_row_summary, apartment.getFloor(), status));
        holder.itemView.setOnClickListener(view -> onApartmentClick.onClick(apartment));
    }

    static class Holder extends RecyclerView.ViewHolder {
        final TextView code;
        final TextView summary;

        Holder(View itemView) {
            super(itemView);
            code = itemView.findViewById(R.id.tvApartmentCode);
            summary = itemView.findViewById(R.id.tvApartmentSummary);
        }
    }
}
