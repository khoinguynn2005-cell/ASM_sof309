package poly.edu.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import poly.edu.entity.Account;

import java.util.List;

public interface AccountRepository extends JpaRepository<Account, String> {

    // ===== Derived Query: dùng khi đăng ký / sửa hồ sơ (email không được trùng) =====
    boolean existsByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCaseAndUsernameNot(String email, String username);

    // Tài khoản CONSULTANT để admin gắn vào hồ sơ chuyên viên
    List<Account> findByRoleOrderByUsernameAsc(String role);

    // ===== @Query JPQL: admin tìm tài khoản theo username/email chứa từ khóa và theo role =====
    // Tham số null = bỏ qua điều kiện đó; keyword là mẫu "%từ khóa%" chữ thường dựng sẵn ở Service
    @Query("""
            select a from Account a
            where (:keyword is null
                   or lower(a.username) like :keyword escape '!'
                   or lower(a.email) like :keyword escape '!')
              and (:role is null or a.role = :role)
            """)
    Page<Account> search(@Param("keyword") String keyword, @Param("role") String role, Pageable pageable);
}
