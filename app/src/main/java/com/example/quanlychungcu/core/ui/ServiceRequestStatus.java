package com.example.quanlychungcu.core.ui;

import android.content.res.ColorStateList;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.example.quanlychungcu.R;
import com.google.android.material.color.MaterialColors;

public final class ServiceRequestStatus {
    private ServiceRequestStatus() {}

    public static void bind(TextView view, int label, String status) {
        bind(view, view.getContext().getText(label), status);
    }

    public static void bind(TextView view, CharSequence label, String status) {
        int background;
        int foreground;
        switch (status == null ? "" : status) {
            case "APPROVED":
            case "PAID":
            case "RESOLVED":
                background = ContextCompat.getColor(view.getContext(), R.color.amenity_gym_surface);
                foreground = ContextCompat.getColor(view.getContext(), R.color.amenity_gym_ink);
                break;
            case "REJECTED":
            case "OVERDUE":
                background = MaterialColors.getColor(view, com.google.android.material.R.attr.colorErrorContainer);
                foreground = MaterialColors.getColor(view, com.google.android.material.R.attr.colorOnErrorContainer);
                break;
            case "IN_PROGRESS":
                background = ContextCompat.getColor(view.getContext(), R.color.amenity_pool_surface);
                foreground = ContextCompat.getColor(view.getContext(), R.color.amenity_pool_ink);
                break;
            case "ENDED":
                background = MaterialColors.getColor(view, com.google.android.material.R.attr.colorSurfaceContainerHigh);
                foreground = MaterialColors.getColor(view, com.google.android.material.R.attr.colorOnSurfaceVariant);
                break;
            default:
                background = ContextCompat.getColor(view.getContext(), R.color.amenity_pending_surface);
                foreground = ContextCompat.getColor(view.getContext(), R.color.amenity_pending_ink);
                break;
        }
        view.setText(label);
        view.setBackgroundTintList(ColorStateList.valueOf(background));
        view.setTextColor(foreground);
    }
}
