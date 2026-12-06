package poly.edu.repository;

import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import poly.edu.entity.Consultant;

import java.util.List;
import java.util.Optional;

public interface ConsultantRepository extends JpaRepository<Consultant, Integer> {

    // Danh sách chuyên viên đang hoạt động cho ô chọn trên form đặt lịch
    List<Consultant> findByActiveTrueOrderByFullNameAsc();

    long countByActiveTrue();

    List<Consultant> findAllByOrderByFullNameAsc();

    // Admin lọc theo chuyên môn (chứa từ khóa, không phân biệt hoa thường)
    List<Consultant> findBySpecialtyContainingIgnoreCaseOrderByFullNameAsc(String specialty);

    // Chuyên viên gắn với tài khoản đăng nhập (Consultant xem lịch của mình)
    Optional<Consultant> findByAccount_Username(String username);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCaseAndIdNot(String email, Integer id);

    boolean existsByAccount_UsernameAndIdNot(String username, Integer id);

    boolean existsByAccount_Username(String username);

    // Danh sách chuyên môn (không trùng) cho ô lọc của admin
    @Query("select distinct c.specialty from Consultant c where c.specialty is not null order by c.specialty")
    List<String> findDistinctSpecialties();

    // Chuyên viên tiêu biểu = đang hoạt động và có nhiều lượt tư vấn nhất
    @Query("""
            select c from Consultant c
            where c.active = true
            order by (select count(d) from BookingDetail d where d.consultant = c) desc,
                     c.fullName asc
            """)
    List<Consultant> findMostBooked(Limit limit);
}
