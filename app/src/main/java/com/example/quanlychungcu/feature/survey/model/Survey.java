package com.example.quanlychungcu.feature.survey.model;

import com.google.firebase.firestore.DocumentId;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;

public class Survey {
    @DocumentId public String id;
    public String question;
    public List<String> options;
    public Date deadline;

    public static List<String> options(String input) {
        List<String> values = new ArrayList<>();
        for (String line : input.split("\n")) {
            String text = line.trim();
            if (text.isEmpty()) continue;
            if (text.length() > 100 || values.size() == 5) return Collections.emptyList();
            for (String other : values) if (other.equalsIgnoreCase(text)) return Collections.emptyList();
            values.add(text);
        }
        return values.size() < 2 ? Collections.emptyList() : values;
    }

    public static int percent(int count, int total) {
        return total == 0 ? 0 : Math.round(100f * count / total);
    }
}
