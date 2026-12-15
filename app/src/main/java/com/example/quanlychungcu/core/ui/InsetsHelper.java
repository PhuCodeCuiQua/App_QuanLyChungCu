package com.example.quanlychungcu.core.ui;

import android.app.Activity;
import android.graphics.drawable.ColorDrawable;
import android.view.View;

import androidx.core.graphics.ColorUtils;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

public final class InsetsHelper {
    private InsetsHelper() {
    }

    public static void applySystemBarsPadding(Activity activity, View root) {
        WindowCompat.setDecorFitsSystemWindows(activity.getWindow(), false);
        if (root.getBackground() instanceof ColorDrawable) {
            ColorDrawable background = (ColorDrawable) root.getBackground();
            boolean lightBackground = ColorUtils.calculateLuminance(background.getColor()) > 0.5;
            WindowCompat.getInsetsController(activity.getWindow(), root)
                    .setAppearanceLightStatusBars(lightBackground);
        }

        int initialLeft = root.getPaddingLeft();
        int initialTop = root.getPaddingTop();
        int initialRight = root.getPaddingRight();
        int initialBottom = root.getPaddingBottom();

        ViewCompat.setOnApplyWindowInsetsListener(root, (view, windowInsets) -> {
            Insets insets = windowInsets.getInsets(
                    WindowInsetsCompat.Type.systemBars()
                            | WindowInsetsCompat.Type.displayCutout());
            view.setPadding(
                    initialLeft + insets.left,
                    initialTop + insets.top,
                    initialRight + insets.right,
                    initialBottom + insets.bottom);
            return windowInsets;
        });

        ViewCompat.requestApplyInsets(root);
    }
}
