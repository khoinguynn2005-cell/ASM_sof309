package poly.edu.dto;

import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;

/**
 * Object nhận dữ liệu form đặt lịch (MVC-05, MVC-06).
 *
 * Vì sao không bind thẳng vào Entity Booking: form có field không nằm trong bảng
 * (file upload, id gói/chuyên viên dạng số), và tách DTO giúp người dùng không thể
 * gửi thêm field lạ (vd: status=DONE) để sửa dữ liệu ngoài ý muốn.
 *
 * message = "{key}": Spring tra key trong messages_vi/en.properties theo ngôn ngữ hiện tại.
 */
@Data               // getter/setter: th:field đọc qua getter, Spring ghi dữ liệu form qua setter
@NoArgsConstructor  // Spring dùng constructor rỗng để tạo object khi gặp @ModelAttribute
public class BookingForm {

    @NotBlank(message = "{booking.fullName.NotBlank}")
    @Size(max = 100, message = "{booking.fullName.Size}")
    private String fullName;

    // GĐ2: dùng regex thay @Email vì @Email chấp nhận "a@b" (không có tên miền .com...) - BUG-03
    @NotBlank(message = "{booking.email.NotBlank}")
    @Pattern(regexp = ValidationRules.EMAIL, message = "{booking.email.Email}")
    @Size(max = 100, message = "{booking.email.Size}")
    private String email;

    // Chỉ gồm chữ số, dài 10 hoặc 11 ký tự
    @NotBlank(message = "{booking.phone.NotBlank}")
    @Pattern(regexp = ValidationRules.PHONE, message = "{booking.phone.Pattern}")
    private String phone;

    // Integer (không phải int) để nhận được null khi người dùng chưa chọn -> @NotNull bắt lỗi
    @NotNull(message = "{booking.package.NotNull}")
    private Integer consultationPackageId;

    @NotNull(message = "{booking.consultant.NotNull}")
    private Integer consultantId;

    // ISO DATE: chuyển chuỗi "2026-11-25" từ <input type="date"> <-> LocalDate
    @NotNull(message = "{booking.preferredDate.NotNull}")
    @FutureOrPresent(message = "{booking.preferredDate.FutureOrPresent}")   // không chọn ngày quá khứ
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate preferredDate;

    @NotBlank(message = "{booking.preferredTime.NotBlank}")
    private String preferredTime;

    @Size(max = 255, message = "{booking.note.Size}")
    private String note;

    // File minh chứng (không bắt buộc). Kiểm tra đuôi/dung lượng ở BookingController.
    private MultipartFile attachment;
}
