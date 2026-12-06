package poly.edu.repository;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import poly.edu.entity.BookingDetail;

import java.time.LocalDate;
import java.util.List;

/**
 * Truy vấn theo QUAN HỆ entity (QUERY-01): booking detail theo Booking, Consultant, Package,
 * trạng thái thanh toán, ngày tư vấn. Dấu "_" trong tên method = đi vào thuộc tính của quan hệ.
 */
public interface BookingDetailRepository extends JpaRepository<BookingDetail, Long> {

    /** Theo Booking: các buổi của một lịch đặt. */
    List<BookingDetail> findByBooking_IdOrderByPreferredDateAsc(Long bookingId);

    /** Theo Package: gói đã có người đặt chưa (chặn xóa gói). */
    boolean existsByConsultationPackage_Id(Integer packageId);

    /** Theo Consultant: chuyên viên đã có lịch chưa (chặn xóa chuyên viên). */
    boolean existsByConsultant_Id(Integer consultantId);

    /** Theo Paid status: các buổi chưa / đã thanh toán. */
    List<BookingDetail> findByPaidOrderByPreferredDateAsc(Boolean paid);

    /** Theo PreferredDate: các buổi tư vấn trong một ngày. */
    @EntityGraph(attributePaths = {"booking", "consultationPackage", "consultant"})
    List<BookingDetail> findByPreferredDateOrderByPreferredTimeAsc(LocalDate date);

    /**
     * Chống đặt trùng: chuyên viên đã có buổi (chưa hủy) đúng ngày + khung giờ này chưa?
     * Đi qua 2 quan hệ: consultant.id và booking.status.
     */
    boolean existsByConsultant_IdAndPreferredDateAndPreferredTimeAndBooking_StatusNot(
            Integer consultantId, LocalDate date, String time, String status);

    /** Lịch tư vấn của chuyên viên gắn với tài khoản đăng nhập (Consultant xem lịch của mình). */
    @EntityGraph(attributePaths = {"booking", "consultationPackage", "consultant"})
    List<BookingDetail> findByConsultant_Account_UsernameOrderByPreferredDateAscPreferredTimeAsc(String username);

    /** Admin xem lịch tư vấn của một chuyên viên bất kỳ. */
    @EntityGraph(attributePaths = {"booking", "consultationPackage", "consultant"})
    List<BookingDetail> findByConsultant_IdOrderByPreferredDateAscPreferredTimeAsc(Integer consultantId);

    /** Admin xem lịch tư vấn của tất cả chuyên viên. */
    @EntityGraph(attributePaths = {"booking", "consultationPackage", "consultant"})
    List<BookingDetail> findAllByOrderByPreferredDateAscPreferredTimeAsc();

    /** Projection: một dòng của trang "Gói đã từng đặt". Tên getter = alias trong câu JPQL. */
    interface MyPackageView {
        Integer getPackageId();

        String getPackageName();

        Long getTimes();

        LocalDate getLastDate();
    }

    /** Gói mà sinh viên đã từng đặt (không tính lịch đã hủy), gom nhóm theo gói. */
    @Query("""
            select p.id as packageId, p.name as packageName,
                   count(d) as times, max(d.preferredDate) as lastDate
            from BookingDetail d join d.consultationPackage p
            where d.booking.account.username = :username and d.booking.status <> 'CANCELLED'
            group by p.id, p.name
            order by max(d.preferredDate) desc
            """)
    List<MyPackageView> findPackagesBookedBy(@Param("username") String username);
}
