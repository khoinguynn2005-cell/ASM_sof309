package poly.edu.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.util.List;

/**
 * Kiểm tra kết nối database mỗi lần ứng dụng khởi động.
 *
 * CommandLineRunner: Spring tự gọi run() sau khi khởi động xong
 * (đã đọc application.properties và tạo DataSource).
 *
 * Kết quả in ra console:
 *   - Thông tin kết nối: phiên bản SQL Server, tên database, tài khoản
 *   - Số dòng của từng bảng, để chắc chắn đã chạy database/database.sql
 *
 * Lưu ý: nếu sai mật khẩu hoặc chưa có database thì app thường dừng NGAY lúc
 * khởi động (Hibernate cần kết nối để kiểm tra bảng) nên class này không kịp chạy.
 * Khi đó chạy test DatabaseConnectionTest để xem lỗi rõ ràng.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DatabaseConnectionChecker implements CommandLineRunner {

    // Danh sách cố định trong code, KHÔNG lấy từ người dùng nhập
    // -> nối chuỗi vào câu SQL bên dưới không bị SQL Injection
    public static final List<String> TABLES = List.of(
            "ConsultationCategories", "Accounts", "Consultants",
            "ConsultationPackages", "Bookings", "BookingDetails");

    // Spring tự tiêm 2 bean này (có sẵn nhờ spring-boot-starter-data-jpa)
    private final DataSource dataSource;     // bể kết nối HikariCP
    private final JdbcTemplate jdbcTemplate; // công cụ chạy câu SQL thuần

    @Override
    public void run(String... args) {
        log.info("========== KIEM TRA KET NOI DATABASE ==========");

        // 1. Mượn một kết nối từ bể; try-with-resources tự trả kết nối lại khi xong
        try (Connection conn = dataSource.getConnection()) {
            DatabaseMetaData meta = conn.getMetaData();
            log.info("Ket noi thanh cong!");
            log.info("  Server   : {} {}", meta.getDatabaseProductName(), meta.getDatabaseProductVersion());
            log.info("  Database : {}", conn.getCatalog());
            log.info("  Tai khoan: {}", meta.getUserName());
        } catch (Exception e) {
            log.error("KHONG ket noi duoc database: {}", e.getMessage());
            log.error("=> Xem lai DB_URL / DB_USERNAME / DB_PASSWORD");
            return;
        }

        // 2. Đếm số dòng từng bảng
        for (String table : TABLES) {
            try {
                Integer count = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM " + table, Integer.class);
                log.info("  Bang {} : {} dong", String.format("%-22s", table), count);
            } catch (Exception e) {
                log.error("  Bang {} : LOI - {}", table, e.getMessage());
                log.error("  => Chay lai file database/database.sql");
            }
        }

        log.info("===============================================");
    }
}
