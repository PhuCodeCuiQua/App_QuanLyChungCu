package com.example.quanlychungcu.feature.announcement.ui;

import android.app.Activity;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;

import com.example.quanlychungcu.R;
import com.example.quanlychungcu.core.model.Announcement;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

public final class NewsSearch {
    private List<Announcement> items = new ArrayList<>();
    private final Activity screen;
    private final Consumer<List<Announcement>> display;

    public NewsSearch(Activity screen, Consumer<List<Announcement>> display) {
        this.screen = screen;
        this.display = display;
        watch(screen, () -> submit(items));
    }

    public static String heading(Announcement item) {
        return (item.pinned ? "Đã ghim · " : "") + (item.hasPdf ? "PDF · " : "") + item.getTitle();
    }

    public static void watch(Activity screen, Runnable update) {
        EditText input = screen.findViewById(R.id.newsSearch);
        input.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            public void onTextChanged(CharSequence s, int start, int before, int count) {}
            public void afterTextChanged(Editable s) { update.run(); }
        });
    }

    public static String normalize(String text) {
        return Normalizer.normalize(text.toLowerCase(Locale.ROOT), Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "").replace('đ', 'd').trim();
    }

    public static String query(Activity screen) {
        EditText input = screen.findViewById(R.id.newsSearch);
        return normalize(input.getText().toString());
    }

    void submit(List<Announcement> data) {
        items = data;
        String term = query(screen);
        List<Announcement> result = new ArrayList<>();
        for (Announcement item : items) {
            if (term.isEmpty() || normalize(heading(item) + " " + item.getBody()).contains(term)) result.add(item);
        }
        display.accept(result);
        screen.findViewById(R.id.newsNoResults).setVisibility(
                !items.isEmpty() && result.isEmpty() ? View.VISIBLE : View.GONE);
    }
}
