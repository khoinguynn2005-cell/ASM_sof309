package poly.edu.repository;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import poly.edu.entity.BookingDetail;

import java.time.LocalDate;
import java.util.List;

/**
 * Báo cáo thống kê (REPORT-01): GROUP BY + COUNT / SUM / AVG / MAX / MIN, kết quả trả về dạng
 * PROJECTION INTERFACE (mỗi getter ứng với một alias "as ..." trong câu truy vấn).
 *
 * Quy ước: KHÔNG tính các lịch đã hủy (Status = CANCELLED) vào doanh thu và số lượt.
 *
 * extends Repository (không phải JpaRepository): interface chỉ để đọc báo cáo, không cần save/delete.
 */
public interface ReportRepository extends Repository<BookingDetail, Long> {

    // ===== 1. Doanh thu theo loại tư vấn (JPQL) =====
    interface CategoryRevenue {
        String getCategoryId();

        String getCategoryName();

        Double getRevenue();       // tổng doanh thu

        Long getSessions();        // tổng số lượt đặt (số buổi)

        Double getMaxPrice();      // giá cao nhất

        Double getMinPrice();      // giá thấp nhất

        Double getAvgPrice();      // giá trung bình
    }

    @Query("""
            select c.id as categoryId, c.name as categoryName,
                   sum(d.price) as revenue, count(d) as sessions,
                   max(d.price) as maxPrice, min(d.price) as minPrice, avg(d.price) as avgPrice
            from BookingDetail d join d.consultationPackage p join p.category c
            where d.booking.status <> 'CANCELLED'
            group by c.id, c.name
            order by sum(d.price) desc
            """)
    List<CategoryRevenue> revenueByCategory();

    // ===== 2. Top 10 khách hàng đặt lịch nhiều nhất (NATIVE SQL - QUERY-04) =====
    interface TopCustomer {
        String getUsername();

        String getFullname();

        Long getBookingCount();    // tổng số lịch đã đặt

        Double getTotalSpent();    // tổng tiền đã chi

        LocalDate getFirstBooking();

        LocalDate getLastBooking();
    }

    /**
     * nativeQuery = true: viết đúng cú pháp SQL Server (TOP 10, tên bảng/cột thật) thay vì JPQL.
     * COUNT(DISTINCT b.Id): một lịch có nhiều buổi vẫn chỉ đếm 1 lịch; SUM(d.Price): cộng tiền mọi buổi.
     */
    @Query(nativeQuery = true, value = """
            SELECT TOP 10 a.Username AS username, a.Fullname AS fullname,
                   COUNT(DISTINCT b.Id) AS bookingCount, SUM(d.Price) AS totalSpent,
                   MIN(b.BookingDate) AS firstBooking, MAX(b.BookingDate) AS lastBooking
            FROM Accounts a
                 JOIN Bookings b ON b.Username = a.Username
                 JOIN BookingDetails d ON d.BookingId = b.Id
            WHERE b.Status <> 'CANCELLED'
            GROUP BY a.Username, a.Fullname
            ORDER BY bookingCount DESC, totalSpent DESC, a.Username
            """)
    List<TopCustomer> topCustomers();

    // ===== 3. Chuyên viên được đặt nhiều nhất (JPQL) =====
    interface ConsultantStat {
        Integer getConsultantId();

        String getFullName();

        String getSpecialty();

        Long getSessions();        // tổng số lượt tư vấn

        Double getRevenue();       // tổng doanh thu liên quan
    }

    @Query("""
            select c.id as consultantId, c.fullName as fullName, c.specialty as specialty,
                   count(d) as sessions, sum(d.price) as revenue
            from BookingDetail d join d.consultant c
            where d.booking.status <> 'CANCELLED'
            group by c.id, c.fullName, c.specialty
            order by count(d) desc, sum(d.price) desc
            """)
    List<ConsultantStat> topConsultants();
}
