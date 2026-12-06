package poly.edu.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

/**
 * Bảng ConsultationPackages: gói tư vấn.
 * Nhiều gói thuộc một loại (n - 1), nhiều gói do một chuyên viên phụ trách (n - 1).
 */
@Entity
@Table(name = "ConsultationPackages")
@Getter
@Setter
@NoArgsConstructor
public class ConsultationPackage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "Id")
    private Integer id;

    @Column(name = "Name", nullable = false, length = 150)
    private String name;

    // Link ảnh (http...) hoặc tên file trong /images
    @Column(name = "Image", length = 255)
    private String image;

    @Column(name = "Price", nullable = false)
    private Double price;

    // Thời lượng (phút)
    @Column(name = "Duration", nullable = false)
    private Integer duration;

    @Column(name = "Description", length = 500)
    private String description;

    @Column(name = "Active", nullable = false)
    private Boolean active = true;

    // LocalDate (java.time) -> không cần @Temporal như java.util.Date
    @Column(name = "CreatedDate", nullable = false)
    private LocalDate createdDate = LocalDate.now();

    // LAZY: chỉ truy vấn bảng loại khi thật sự gọi getCategory()
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "CategoryId", nullable = false)
    private ConsultationCategory category;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ConsultantId")
    private Consultant consultant;

    /** Số ngày tính là "gói mới" (hiện nhãn MỚI). */
    public static final int NEW_DAYS = 7;

    /** Ảnh là link ngoài (http...) hay file trong /images (giống Lab3). */
    public boolean isExternalImage() {
        return image != null && image.startsWith("http");
    }

    /**
     * Đường dẫn ảnh để View dùng thẳng trong th:src="@{${pkg.imageUrl}}":
     *   - chưa có ảnh                   -> ảnh mặc định
     *   - link ngoài "http..."          -> giữ nguyên
     *   - "/uploads/packages/..."       -> ảnh admin upload (GĐ2), giữ nguyên
     *   - tên file "abc.png"            -> /images/abc.png
     */
    public String getImageUrl() {
        if (image == null || image.isBlank()) {
            return "/images/package-default.svg";
        }
        return image.startsWith("http") || image.startsWith("/") ? image : "/images/" + image;
    }

    /** Gói mới: tạo trong vòng NEW_DAYS ngày gần đây. View đọc bằng ${pkg.recentlyAdded}. */
    public boolean isRecentlyAdded() {
        return createdDate != null && !createdDate.isBefore(LocalDate.now().minusDays(NEW_DAYS));
    }
}
