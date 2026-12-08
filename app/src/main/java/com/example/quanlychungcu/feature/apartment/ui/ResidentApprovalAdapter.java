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
import com.example.quanlychungcu.core.model.User;
import com.example.quanlychungcu.core.model.UserStatus;

import java.util.Objects;
import java.util.function.Consumer;

class ResidentApprovalAdapter extends ListAdapter<User, ResidentApprovalAdapter.Holder> {
    private static final DiffUtil.ItemCallback<User> DIFF = new DiffUtil.ItemCallback<User>() {
        @Override
        public boolean areItemsTheSame(@NonNull User oldItem, @NonNull User newItem) {
            return Objects.equals(oldItem.getId(), newItem.getId());
        }

        @Override
        public boolean areContentsTheSame(@NonNull User oldItem, @NonNull User newItem) {
            return Objects.equals(oldItem.getDisplayName(), newItem.getDisplayName())
                    && Objects.equals(oldItem.getEmail(), newItem.getEmail())
                    && Objects.equals(oldItem.getStatus(), newItem.getStatus())
                    && Objects.equals(oldItem.getApartmentId(), newItem.getApartmentId());
        }
    };

    private final Consumer<User> onClick;

    ResidentApprovalAdapter(Consumer<User> onClick) {
        super(DIFF);
        this.onClick = onClick;
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_resident_approval, parent, false);
        return new Holder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        User user = getItem(position);
        holder.name.setText(user.getDisplayName());
        holder.email.setText(user.getEmail());
        holder.apartment.setText(user.getApartmentId() == null
                ? holder.itemView.getContext().getString(R.string.resident_approval_no_apartment)
                : holder.itemView.getContext().getString(R.string.resident_approval_apartment, user.getApartmentId()));
        boolean canManage = !UserStatus.LOCKED.equals(user.getStatus());
        holder.itemView.setOnClickListener(canManage ? view -> onClick.accept(user) : null);
        holder.itemView.setClickable(canManage);
        holder.itemView.setFocusable(canManage);
    }

    static final class Holder extends RecyclerView.ViewHolder {
        final TextView name;
        final TextView email;
        final TextView apartment;

        Holder(View itemView) {
            super(itemView);
            name = itemView.findViewById(R.id.tvResidentApprovalName);
            email = itemView.findViewById(R.id.tvResidentApprovalEmail);
            apartment = itemView.findViewById(R.id.tvResidentApprovalApartment);
        }
    }
}
