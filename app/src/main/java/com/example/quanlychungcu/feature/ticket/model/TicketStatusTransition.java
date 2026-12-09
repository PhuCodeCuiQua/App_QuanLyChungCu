package com.example.quanlychungcu.feature.ticket.model;

import com.example.quanlychungcu.core.model.TicketStatus;

public final class TicketStatusTransition {
    private TicketStatusTransition() {
    }

    // Chỉ cho phép chuyển sang bước kế tiếp trong quy trình phản ánh.
    public static boolean canTransition(String from, String to) {
        return (TicketStatus.OPEN.equals(from) && TicketStatus.IN_PROGRESS.equals(to))
                || (TicketStatus.IN_PROGRESS.equals(from) && TicketStatus.RESOLVED.equals(to));
    }

    // Trả về trạng thái kế tiếp, hoặc null nếu không còn bước hợp lệ.
    public static String nextStatus(String current) {
        if (TicketStatus.OPEN.equals(current)) {
            return TicketStatus.IN_PROGRESS;
        }
        if (TicketStatus.IN_PROGRESS.equals(current)) {
            return TicketStatus.RESOLVED;
        }
        return null;
    }

    // Chỉ trạng thái RESOLVED yêu cầu kết quả xử lý.
    public static boolean isResolutionRequired(String to) {
        return TicketStatus.RESOLVED.equals(to);
    }

    // Kết quả xử lý phải có nội dung sau khi trim khi hoàn tất.
    public static boolean isResolutionValid(String to, String resolution) {
        return !isResolutionRequired(to)
                || (resolution != null && !resolution.trim().isEmpty());
    }

    // Bản cập nhật phải đúng bước và đáp ứng yêu cầu kết quả xử lý.
    public static boolean isValidUpdate(String from, String to, String resolution) {
        return canTransition(from, to) && isResolutionValid(to, resolution);
    }
}
