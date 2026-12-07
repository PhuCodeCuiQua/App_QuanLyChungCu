package com.example.quanlychungcu.core.image;

public final class AppConfig {

    public static final String CLOUD_NAME = "xblusugd";
    public static final String UPLOAD_PRESET = "chungcu_unsigned";

    public static final String UPLOAD_URL =
            "https://api.cloudinary.com/v1_1/" + CLOUD_NAME + "/image/upload";

    public static final String FOLDER_AVATARS = "chungcu/avatars";
    public static final String FOLDER_ANNOUNCEMENTS = "chungcu/announcements";
    public static final String FOLDER_TICKETS = "chungcu/tickets";
    public static final String FOLDER_BUILDING = "chungcu/building";

    private AppConfig() {
    }
}