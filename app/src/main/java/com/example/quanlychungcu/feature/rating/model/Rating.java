package com.example.quanlychungcu.feature.rating.model;

import com.google.firebase.firestore.ServerTimestamp;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.Date;

public class Rating {
    public static final ZoneId VN = ZoneId.of("Asia/Ho_Chi_Minh");
    public static final String[] SERVICES = {"CLEANING", "SECURITY", "TECHNICAL", "MANAGEMENT", "AMENITIES", "TICKET"};
    public String uid, category, ticketId, comment;
    public int stars;
    @ServerTimestamp public Date createdAt;

    public static Date start(YearMonth period) {
        return Date.from(period.atDay(1).atStartOfDay(VN).toInstant());
    }

    public static String key(String uid, String category, String ticketId, YearMonth period) {
        if (!ticketId.isEmpty()) return "ticket_" + ticketId;
        return "service_" + uid + "_" + period.getYear() + "_" + period.getMonthValue() + "_" + category;
    }

    public static final class Stats {
        public final int[] stars = new int[6];
        public int count;
        private int sum;

        public void add(int value) {
            stars[value]++;
            count++;
            sum += value;
        }

        public double average() { return count == 0 ? 0 : (double) sum / count; }
    }
}
