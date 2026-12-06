package poly.edu.testlog;

/**
 * Nhóm lỗi dùng để phân loại một test thất bại khi in log ra console.
 */
public enum FailureCategory {

    INFRASTRUCTURE("Hạ tầng (môi trường / kết nối)"),
    DATA("Dữ liệu"),
    BUSINESS("Nghiệp vụ (kết quả khác mong đợi)"),
    UI("Giao diện (Selenium)"),
    CODE("Lỗi code"),
    UNKNOWN("Chưa phân loại");

    private final String label;

    FailureCategory(String label) {
        this.label = label;
    }

    /** Nhãn tiếng Việt của nhóm lỗi. */
    public String getLabel() {
        return label;
    }
}
