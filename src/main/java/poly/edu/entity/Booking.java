package poly.edu.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Bảng Bookings: phần đầu của một lần đặt lịch.
 * Một lịch đặt có nhiều chi tiết (1 - n), thuộc một tài khoản (n - 1, có thể NULL ở GĐ1).
 */
@Entity
@Table(name = "Bookings")
@Getter
@Setter
@NoArgsConstructor
public class Booking {

    public static final String STATUS_NEW = "NEW";
    public static final String STATUS_CONFIRMED = "CONFIRMED";
    public static final String STATUS_DONE = "DONE";
    public static final String STATUS_CANCELLED = "CANCELLED";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "Id")
    private Long id;

    // NULL = đặt khi chưa đăng nhập (chỉ có ở GĐ1)
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "Username")
    private Account account;

    @Column(name = "FullName", nullable = false, length = 100)
    private String fullName;

    @Column(name = "Email", nullable = false, length = 100)
    private String email;

    @Column(name = "Phone", nullable = false, length = 15)
    private String phone;

    @Column(name = "BookingDate", nullable = false)
    private LocalDate bookingDate = LocalDate.now();

    @Column(name = "Status", nullable = false, length = 30)
    private String status = STATUS_NEW;

    @Column(name = "Note", length = 255)
    private String note;

    // Tên file minh chứng đã upload (nằm trong thư mục uploads/)
    @Column(name = "Attachment", length = 255)
    private String attachment;

    // cascade = ALL: save(booking) thì lưu luôn các detail trong danh sách
    // orphanRemoval: bỏ detail khỏi danh sách thì xóa luôn dòng đó trong DB
    @OneToMany(mappedBy = "booking", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<BookingDetail> details = new ArrayList<>();

    /** Gắn một chi tiết vào lịch đặt, giữ đồng bộ cả 2 chiều quan hệ. */
    public void addDetail(BookingDetail detail) {
        detail.setBooking(this);
        details.add(detail);
    }

    /** Tổng tiền = tổng giá các gói tại thời điểm đặt. */
    public double getTotal() {
        return details.stream().mapToDouble(BookingDetail::getPrice).sum();
    }

    /** Ngày của buổi tư vấn sớm nhất trong lịch đặt (null nếu chưa có buổi nào). */
    public LocalDate getFirstSessionDate() {
        return details.stream().map(BookingDetail::getPreferredDate).min(LocalDate::compareTo).orElse(null);
    }

    /**
     * Quy tắc hủy lịch (GĐ2): chỉ hủy khi lịch đang NEW hoặc CONFIRMED
     * và buổi tư vấn sớm nhất còn ở tương lai (sau hôm nay).
     */
    public boolean isCancellable() {
        LocalDate first = getFirstSessionDate();
        return (STATUS_NEW.equals(status) || STATUS_CONFIRMED.equals(status))
                && first != null && first.isAfter(LocalDate.now());
    }
}
