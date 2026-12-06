package poly.edu.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import poly.edu.entity.Booking;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    // @EntityGraph: lấy luôn details + gói + chuyên viên trong CÙNG một câu SQL (JOIN),
    // tránh lỗi N+1 (mỗi lịch lại bắn thêm câu SELECT lấy chi tiết).

    /** Admin: tất cả lịch, mới nhất trước. */
    @EntityGraph(attributePaths = {"details", "details.consultationPackage", "details.consultant"})
    List<Booking> findAllByOrderByBookingDateDescIdDesc();

    /** Derived Query: tìm booking theo username người đặt (QUERY-01) -> Student xem lịch của mình. */
    @EntityGraph(attributePaths = {"details", "details.consultationPackage", "details.consultant"})
    List<Booking> findByAccount_UsernameOrderByBookingDateDescIdDesc(String username);

    /** Consultant: các lịch có ít nhất 1 buổi được phân công cho chuyên viên gắn với tài khoản này. */
    @EntityGraph(attributePaths = {"details", "details.consultationPackage", "details.consultant"})
    @Query("""
            select distinct b from Booking b join b.details d
            where d.consultant.account.username = :username
            order by b.bookingDate desc, b.id desc
            """)
    List<Booking> findByConsultantUsername(@Param("username") String username);

    @EntityGraph(attributePaths = {"details", "details.consultationPackage", "details.consultant", "account"})
    Optional<Booking> findWithDetailsById(Long id);

    /**
     * Admin lọc lịch đặt (DATA-04): theo trạng thái, khoảng ngày đặt, chuyên viên; có phân trang.
     * Tham số null = bỏ qua điều kiện. countQuery viết riêng vì có "distinct" + join.
     */
    @Query(value = """
            select distinct b from Booking b left join b.details d
            where (:status is null or b.status = :status)
              and (:fromDate is null or b.bookingDate >= :fromDate)
              and (:toDate is null or b.bookingDate <= :toDate)
              and (:consultantId is null or d.consultant.id = :consultantId)
            """,
            countQuery = """
            select count(distinct b) from Booking b left join b.details d
            where (:status is null or b.status = :status)
              and (:fromDate is null or b.bookingDate >= :fromDate)
              and (:toDate is null or b.bookingDate <= :toDate)
              and (:consultantId is null or d.consultant.id = :consultantId)
            """)
    Page<Booking> searchForAdmin(@Param("status") String status,
                                 @Param("fromDate") LocalDate fromDate,
                                 @Param("toDate") LocalDate toDate,
                                 @Param("consultantId") Integer consultantId,
                                 Pageable pageable);

    boolean existsByAccount_Username(String username);
}
