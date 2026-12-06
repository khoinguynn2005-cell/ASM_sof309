package poly.edu.testlog;

/**
 * Kết quả chẩn đoán một test lỗi: nhóm lỗi, nguyên nhân và gợi ý sửa.
 * Giá trị null được chuẩn hóa: category thành UNKNOWN, cause/hint thành chuỗi rỗng.
 */
public record Diagnosis(FailureCategory category, String cause, String hint) {

    public Diagnosis {
        category = category == null ? FailureCategory.UNKNOWN : category;
        cause = cause == null ? "" : cause;
        hint = hint == null ? "" : hint;
    }

    /** True khi cùng nhóm lỗi và cùng nguyên nhân (dùng để gộp log lỗi lặp). */
    public boolean sameCauseAs(Diagnosis other) {
        return other != null
                && category == other.category
                && cause.equals(other.cause);
    }
}
