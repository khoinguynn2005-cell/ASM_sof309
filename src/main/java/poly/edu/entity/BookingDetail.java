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
 * Bảng BookingDetails: mỗi dòng là một gói tư vấn trong một lịch đặt.
 * Thuộc một Booking, một ConsultationPackage, một Consultant (đều là n - 1).
 */
@Entity
@Table(name = "BookingDetails")
@Getter
@Setter
@NoArgsConstructor
public class BookingDetail {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "Id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "BookingId", nullable = false)
    private Booking booking;

    // Tên field không thể là "package" vì đó là từ khóa Java
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "PackageId", nullable = false)
    private ConsultationPackage consultationPackage;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ConsultantId", nullable = false)
    private Consultant consultant;

    // Giá tại thời điểm đặt: gói đổi giá sau này không làm sai lịch sử
    @Column(name = "Price", nullable = false)
    private Double price;

    @Column(name = "PreferredDate", nullable = false)
    private LocalDate preferredDate;

    @Column(name = "PreferredTime", nullable = false, length = 20)
    private String preferredTime;

    @Column(name = "Paid", nullable = false)
    private Boolean paid = false;
}
