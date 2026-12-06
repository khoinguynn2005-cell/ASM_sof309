package poly.edu.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;
import org.springframework.format.annotation.NumberFormat;
import org.springframework.web.multipart.MultipartFile;

/**
 * Các form của khu quản trị (DATA-04). Mỗi class lồng là một DTO riêng cho @Valid @ModelAttribute.
 * Dùng DTO thay vì bind thẳng Entity: admin chỉ sửa được đúng các ô có trên form.
 */
public final class AdminForms {

    private AdminForms() {
    }

    /** Ảnh: link http(s), đường dẫn ảnh đã upload (/uploads/...) hoặc tên file trong /images. */
    public static final String IMAGE_REF = "^$|^(https?://\\S+|/uploads/\\S+|[A-Za-z0-9._-]+)$";

    /** Loại tư vấn: mã do admin tự đặt (CAREER, STUDY...) nên có kiểm tra định dạng. */
    @Data
    public static class CategoryForm {
        @NotBlank(message = "{admin.category.id.NotBlank}")
        @Pattern(regexp = "^$|^[A-Za-z0-9_]{2,20}$", message = "{admin.category.id.Pattern}")
        private String id;

        @NotBlank(message = "{admin.category.name.NotBlank}")
        @Size(max = 100, message = "{admin.category.name.Size}")
        private String name;
    }

    /** Gói tư vấn. id null = thêm mới. */
    @Data
    public static class PackageForm {
        private Integer id;

        @NotBlank(message = "{admin.package.name.NotBlank}")
        @Size(max = 150, message = "{admin.package.name.Size}")
        private String name;

        @NotBlank(message = "{admin.package.category.NotBlank}")
        private String categoryId;

        private Integer consultantId;   // không bắt buộc

        @NotNull(message = "{admin.package.price.NotNull}")
        @DecimalMin(value = "0", message = "{admin.package.price.Min}")
        @DecimalMax(value = "100000000", message = "{admin.package.price.Max}")
        @NumberFormat(pattern = "#.##")   // hiện 350000 thay vì 350000.0 trong ô nhập (cách của Lab4)
        private Double price;

        @NotNull(message = "{admin.package.duration.NotNull}")
        @Min(value = 15, message = "{admin.package.duration.Range}")
        @Max(value = 480, message = "{admin.package.duration.Range}")
        private Integer duration;

        @Size(max = 500, message = "{admin.package.description.Size}")
        private String description;

        private Boolean active = true;

        @Size(max = 255, message = "{admin.image.Size}")
        @Pattern(regexp = IMAGE_REF, message = "{admin.image.Pattern}")
        private String image;

        private MultipartFile imageFile;   // upload ảnh mới (không bắt buộc), thay cho ô image
    }

    /** Chuyên viên. id null = thêm mới. */
    @Data
    public static class ConsultantForm {
        private Integer id;

        @NotBlank(message = "{account.fullname.NotBlank}")
        @Size(max = 100, message = "{account.fullname.Size}")
        private String fullName;

        @NotBlank(message = "{account.email.NotBlank}")
        @Pattern(regexp = ValidationRules.EMAIL, message = "{account.email.Pattern}")
        @Size(max = 100, message = "{account.email.Size}")
        private String email;

        @Size(max = 100, message = "{admin.consultant.specialty.Size}")
        private String specialty;

        private Boolean active = true;

        /** Tài khoản CONSULTANT gắn với chuyên viên (không bắt buộc). */
        private String username;

        @Size(max = 255, message = "{admin.image.Size}")
        @Pattern(regexp = IMAGE_REF, message = "{admin.image.Pattern}")
        private String avatar;

        private MultipartFile avatarFile;
    }

    /** Tài khoản do admin tạo / sửa. Khi sửa, password để trống = giữ mật khẩu cũ. */
    @Data
    public static class AccountAdminForm {
        private boolean editing;

        @NotBlank(message = "{account.username.NotBlank}")
        @Pattern(regexp = ValidationRules.USERNAME, message = "{account.username.Pattern}")
        private String username;

        @Size(max = 50, message = "{account.password.Size}")
        private String password;

        @NotBlank(message = "{account.fullname.NotBlank}")
        @Size(max = 100, message = "{account.fullname.Size}")
        private String fullname;

        @NotBlank(message = "{account.email.NotBlank}")
        @Pattern(regexp = ValidationRules.EMAIL, message = "{account.email.Pattern}")
        @Size(max = 100, message = "{account.email.Size}")
        private String email;

        @NotBlank(message = "{admin.account.role.NotBlank}")
        private String role = "STUDENT";

        private Boolean active = true;
    }
}
