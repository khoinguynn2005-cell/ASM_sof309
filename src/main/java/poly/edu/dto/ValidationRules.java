package poly.edu.dto;

/**
 * Biểu thức chính quy dùng chung cho các form (phải là hằng số để đặt được trong annotation).
 */
public final class ValidationRules {

    /**
     * Email phải có tên miền dạng x.y (vd: a@gmail.com).
     * @Email của Jakarta chấp nhận cả "a@b" (không có dấu chấm) -> phát hiện khi kiểm thử (BUG-03),
     * nên dùng regex chặt hơn. "^$|": ô trống để @NotBlank báo lỗi, tránh báo 2 lỗi cùng lúc.
     */
    public static final String EMAIL = "^$|^[A-Za-z0-9._%+-]+@[A-Za-z0-9-]+(\\.[A-Za-z0-9-]+)*\\.[A-Za-z]{2,}$";

    /** Tên đăng nhập: 4-50 ký tự, chỉ chữ không dấu, số, dấu gạch dưới. */
    public static final String USERNAME = "^$|^[A-Za-z0-9_]{4,50}$";

    /** Số điện thoại: 10-11 chữ số. */
    public static final String PHONE = "^$|^\\d{10,11}$";

    private ValidationRules() {
    }
}
