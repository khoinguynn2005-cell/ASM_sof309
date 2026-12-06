package poly.edu.dto;

import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;

import java.io.Serializable;
import java.time.LocalDate;

/**
 * Một gói tư vấn trong giỏ đặt lịch (CART-01). Lưu trong session nên phải Serializable.
 * Chỉ giữ thông tin cần hiển thị + lựa chọn của người dùng; khi checkout sẽ đọc lại giá
 * và trạng thái mới nhất của gói từ database (giá trong giỏ có thể đã cũ).
 */
@Data
@NoArgsConstructor
public class CartItem implements Serializable {

    private Integer packageId;
    private String packageName;
    private String imageUrl;
    private Double price;
    private Integer duration;

    // Người dùng chọn / sửa được trước khi checkout
    private Integer consultantId;
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)   // <input type="date"> gửi "2026-12-05"
    private LocalDate preferredDate;
    private String preferredTime;
}
