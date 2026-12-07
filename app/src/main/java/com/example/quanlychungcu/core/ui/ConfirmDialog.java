package com.example.quanlychungcu.core.ui;

import android.content.Context;

import com.example.quanlychungcu.R;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

public final class ConfirmDialog {
    private ConfirmDialog() {
    }

    public static void show(Context context, String title, String message, Runnable onConfirm) {
        new MaterialAlertDialogBuilder(context)
                .setTitle(title)
                .setMessage(message)
                .setPositiveButton(R.string.common_confirm, (dialog, which) -> {
                    if (onConfirm != null) {
                        onConfirm.run();
                    }
                })
                .setNegativeButton(R.string.common_cancel, null)
                .show();
    }
}
