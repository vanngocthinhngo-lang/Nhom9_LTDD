package com.nhom9.medminder.data.sample;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Dữ liệu giả của đúng hai tài khoản, dùng cho giao diện demo, không phải đơn thuốc. */
public final class AccountSampleData {
    public static final String[] EMAILS = {"thang1@gmail.com", "thang@gmail.com"};
    private static final String[][] NAMES = {
        {"Paracetamol", "Vitamin C", "Vitamin D3", "Vitamin B1", "Vitamin B6",
         "Vitamin B12", "Calci", "Kẽm", "Magnesi", "Oresol"},
        {"Paracetamol", "Vitamin C", "Vitamin D3", "Vitamin B complex", "Calci",
         "Kẽm", "Magnesi", "Loratadin", "Cetirizin", "Simethicon"}
    };
    private static final String[] HOURS = {"07:00", "07:30", "08:00", "08:30", "09:00",
        "12:00", "13:00", "17:30", "18:30", "20:00"};
    // Chỉ dùng để nhận diện ghi chú do phiên bản cũ tạo khi cập nhật dữ liệu.
    public static final String LEGACY_NOTE = "Dữ liệu mẫu minh họa cho ứng dụng; không phải đơn thuốc hoặc hướng dẫn điều trị.";

    public static String legacyNoteV3(String name) {
        if (name.equals("Oresol")) return "Ghi lại thể tích nước pha được in trên gói đang sử dụng.";
        if (name.equals("Calci")) return "Ghi lại hàm lượng calci trên nhãn sản phẩm.";
        if (name.equals("Kẽm")) return "Ghi lại hàm lượng kẽm trên nhãn sản phẩm.";
        if (name.equals("Magnesi")) return "Ghi lại hàm lượng magnesi trên nhãn sản phẩm.";
        return "Đối chiếu tên và hàm lượng " + name + " với nhãn thuốc hoặc đơn đã được cấp.";
    }

    /** Cách dùng tham khảo; nguồn đối chiếu nằm trong NGUON_GHI_CHU_THUOC.md. */
    private static String noteFor(String name) {
        if (name.equals("Paracetamol")) return "Viên uống: uống với nước, có thể dùng cùng hoặc không cùng thức ăn. Không dùng đồng thời thuốc khác chứa paracetamol.";
        if (name.equals("Vitamin C")) return "Dùng đường uống theo dạng ghi trên nhãn. Viên nhai cần nhai trước khi nuốt; không uống gấp đôi để bù liều quên.";
        if (name.equals("Vitamin D3")) return "Viên uống hoặc viên nang: nuốt với nước, dùng cùng bữa ăn chính. Nếu là viên nhai, nhai trước khi nuốt.";
        if (name.equals("Vitamin B1")) return "Viên uống: nuốt với nước, có thể dùng cùng hoặc không cùng thức ăn. Không uống gấp đôi để bù liều quên.";
        if (name.equals("Vitamin B6")) return "Viên uống: dùng với một cốc nước theo hướng dẫn trên nhãn hoặc đơn. Dạng giải phóng kéo dài: không nhai hoặc nghiền.";
        if (name.equals("Vitamin B12")) return "Nếu là viên cyanocobalamin dạng nuốt: nuốt nguyên viên với nước, dùng giữa các bữa ăn. Dạng ngậm hoặc nhai dùng theo nhãn.";
        if (name.equals("Vitamin B complex")) return "Dạng viên uống: nuốt với nước. Dùng đúng hướng dẫn của chế phẩm; không tự tăng liều khi dùng thêm vitamin nhóm B khác.";
        if (name.equals("Calci")) return "Nếu là calci carbonat: dùng cùng bữa ăn. Calci citrat có thể dùng cùng hoặc không cùng thức ăn; viên nhai dùng theo nhãn.";
        if (name.equals("Kẽm")) return "Dùng đường uống theo nhãn của chế phẩm. Với kẽm sulfat, nếu gây khó chịu dạ dày có thể dùng cùng thức ăn.";
        if (name.equals("Magnesi")) return "Chế phẩm bổ sung magnesi đường uống: dùng cùng bữa ăn. Viên giải phóng kéo dài không nhai hoặc nghiền.";
        if (name.equals("Oresol")) return "Pha toàn bộ gói với đúng lượng nước sạch ghi trên bao bì, rồi uống từng ngụm nhỏ. Không chia gói, không thêm đường hoặc pha với sữa.";
        if (name.equals("Loratadin")) return "Viên uống thông thường: nuốt với nước, không nhai; có thể dùng cùng hoặc không cùng thức ăn. Dạng tan trong miệng dùng theo nhãn.";
        if (name.equals("Cetirizin")) return "Viên uống: nuốt nguyên viên với nước, không nhai; có thể dùng cùng hoặc không cùng thức ăn. Không uống gấp đôi để bù liều quên.";
        if (name.equals("Simethicon")) return "Thường dùng sau bữa ăn và trước khi ngủ theo nhãn hoặc đơn. Viên nhai phải nhai kỹ; viên uống hoặc viên nang nuốt nguyên.";
        throw new IllegalArgumentException("Chưa có cách dùng cho thuốc: " + name);
    }

    public static final class Medicine {
        public final String name, dose, hour, note;
        Medicine(String name, String dose, String hour) {
            this.name = name; this.dose = dose; this.hour = hour; this.note = noteFor(name);
        }
    }
    public static final class History {
        public final int medicineIndex;
        public final long scheduled;
        public final Long confirmed;
        public final String status;
        History(int medicineIndex, long scheduled, Long confirmed, String status) {
            this.medicineIndex = medicineIndex; this.scheduled = scheduled;
            this.confirmed = confirmed; this.status = status;
        }
    }
    public static final class Metric {
        public final String type;
        public final double value;
        public final Double value2;
        public final long measured;
        Metric(String type, double value, Double value2, long measured) {
            this.type = type; this.value = value; this.value2 = value2; this.measured = measured;
        }
    }
    public static final class Dataset {
        public final List<Medicine> medicines = new ArrayList<>();
        public final List<History> history = new ArrayList<>();
        public final List<Metric> metrics = new ArrayList<>();
        public final long start;
        Dataset(long start) { this.start = start; }
    }

    public static Dataset create(String email, LocalDate today, ZoneId zone) {
        String normalized = email.trim().toLowerCase(Locale.ROOT);
        int account = normalized.equals(EMAILS[0]) ? 0 : normalized.equals(EMAILS[1]) ? 1 : -1;
        if (account < 0) return null;
        Dataset data = new Dataset(today.minusDays(7).atStartOfDay(zone).toInstant().toEpochMilli());
        for (int i = 0; i < 10; i++) {
            String form = account == 0 && i == 9 ? "1 gói" : "1 viên";
            data.medicines.add(new Medicine(NAMES[account][i], form, HOURS[i]));
        }
        for (int day = 0; day < 7; day++) {
            LocalDate date = today.minusDays(7 - day);
            for (int i = 0; i < 10; i++) {
                long scheduled = date.atTime(LocalTime.parse(HOURS[i])).atZone(zone).toInstant().toEpochMilli();
                int mode = (day * 10 + i + account * 3) % 12;
                String status = mode == 0 ? "bo_lo" : mode == 1 ? "bo_qua" : "da_uong";
                Long confirmed = mode == 0 ? null : Long.valueOf(scheduled + (5 + i) * 60_000L);
                data.history.add(new History(i, scheduled, confirmed, status));
            }
        }
        int[] bp = {0, 3, -2, 5, 1, -1, 4, 2, -3, 0};
        int[] pulse = {0, 3, 1, -2, 5, 2, -1, 4, 1, 0};
        for (int day = 0; day < 10; day++) {
            long measured = today.minusDays(10 - day).atTime(6, 30).atZone(zone).toInstant().toEpochMilli();
            data.metrics.add(new Metric("huyet_ap", 116 + account * 5 + bp[day],
                    Double.valueOf(76 + account * 2 + day % 4), measured));
            data.metrics.add(new Metric("duong_huyet", Math.round((5.0 + account * 0.2 + day % 5 * 0.1) * 10) / 10.0, null, measured));
            data.metrics.add(new Metric("can_nang", Math.round((64.0 + account * 7 - day * 0.1) * 10) / 10.0, null, measured));
            data.metrics.add(new Metric("nhip_tim", 70 + account * 4 + pulse[day], null, measured));
        }
        return data;
    }
    private AccountSampleData() { }
}
