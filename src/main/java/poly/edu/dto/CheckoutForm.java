package poly.edu.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * Form xác nhận đặt lịch từ giỏ (/booking/checkout): thông tin liên hệ của người đặt.
 * Các buổi tư vấn lấy từ giỏ (CartService), không nằm trong form này.
 * Dùng chung key thông báo lỗi với BookingForm.
 */
@Data
public class CheckoutForm {

    @NotBlank(message = "{booking.fullName.NotBlank}")
    @Size(max = 100, message = "{booking.fullName.Size}")
    private String fullName;

    @NotBlank(message = "{booking.email.NotBlank}")
    @Pattern(regexp = ValidationRules.EMAIL, message = "{booking.email.Email}")
    @Size(max = 100, message = "{booking.email.Size}")
    private String email;

    @NotBlank(message = "{booking.phone.NotBlank}")
    @Pattern(regexp = ValidationRules.PHONE, message = "{booking.phone.Pattern}")
    private String phone;

    @Size(max = 255, message = "{booking.note.Size}")
    private String note;

    /**
     * Dùng cho /cart/update: danh sách gói trong giỏ với lựa chọn mới của người dùng.
     * View gửi items[0].consultantId, items[0].preferredDate... (bind theo chỉ số).
     */
    @Data
    public static class CartUpdateForm {
        private List<CartItem> items = new ArrayList<>();
    }
}
