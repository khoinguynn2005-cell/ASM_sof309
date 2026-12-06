package poly.edu.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Bảng Consultants: chuyên viên tư vấn.
 */
@Entity
@Table(name = "Consultants")
@Getter
@Setter
@NoArgsConstructor
public class Consultant {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY) // cột INT IDENTITY: SQL Server tự tăng
    @Column(name = "Id")
    private Integer id;

    @Column(name = "FullName", nullable = false, length = 100)
    private String fullName;

    @Column(name = "Email", nullable = false, length = 100)
    private String email;

    @Column(name = "Specialty", length = 100)
    private String specialty;

    // Link ảnh (http...) hoặc tên file; NULL thì giao diện hiện chữ viết tắt (getInitials)
    @Column(name = "Avatar", length = 255)
    private String avatar;

    @Column(name = "Active", nullable = false)
    private Boolean active = true;

    // Tài khoản đăng nhập của chuyên viên (cột thêm, dùng ở GĐ2 để xem lịch của mình)
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "Username")
    private Account account;

    /** Ảnh là link ngoài (http...) hay file trong /images (giống Lab3). */
    public boolean isExternalAvatar() {
        return avatar != null && avatar.startsWith("http");
    }

    /** Đường dẫn ảnh: link ngoài / "/uploads/..." giữ nguyên, tên file -> /images/...; null nếu chưa có ảnh. */
    public String getAvatarUrl() {
        if (avatar == null || avatar.isBlank()) {
            return null;
        }
        return avatar.startsWith("http") || avatar.startsWith("/") ? avatar : "/images/" + avatar;
    }

    /** Chữ viết tắt từ họ tên: "Nguyễn Anh Tuấn" -> "AT" (hiện khi không có ảnh). */
    public String getInitials() {
        if (fullName == null || fullName.isBlank()) {
            return "?";
        }
        String[] parts = fullName.trim().split("\\s+");
        String last = parts[parts.length - 1];
        String beforeLast = parts.length > 1 ? parts[parts.length - 2] : "";
        return (beforeLast.isEmpty() ? "" : beforeLast.substring(0, 1)) + last.substring(0, 1);
    }
}
