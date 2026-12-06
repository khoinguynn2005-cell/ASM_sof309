package poly.edu;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.FieldSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import poly.edu.config.DatabaseConnectionChecker;

import javax.sql.DataSource;
import java.sql.Connection;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Kiểm tra kết nối tới database CareerPathBooking.
 *
 * Chạy: bấm nút ▶ cạnh tên class trong IntelliJ (cần đặt biến môi trường DB_PASSWORD),
 * hoặc: mvnw test -Dtest=DatabaseConnectionTest
 *
 * Nếu test lỗi ngay khi khởi động:
 *   - "Login failed for user 'sa'"         -> sai/chưa đặt DB_PASSWORD
 *   - "Cannot open database CareerPath..." -> chưa chạy database/database.sql
 *   - "connect timed out" / port 1433      -> SQL Server chưa bật TCP/IP
 */
@SpringBootTest
class DatabaseConnectionTest {

    // Dùng lại danh sách 6 bảng của DatabaseConnectionChecker cho @FieldSource bên dưới
    static final List<String> TABLES = DatabaseConnectionChecker.TABLES;

    @Autowired
    DataSource dataSource;

    @Autowired
    JdbcTemplate jdbcTemplate;

    @Test
    void ketNoiDungDatabaseCareerPathBooking() throws Exception {
        try (Connection conn = dataSource.getConnection()) {
            assertTrue(conn.isValid(2), "Kết nối không hợp lệ");
            assertEquals("CareerPathBooking", conn.getCatalog(), "Đang kết nối nhầm database");
        }
    }

    @ParameterizedTest(name = "Bảng {0} có dữ liệu mẫu")
    @FieldSource("TABLES")
    void bangCoDuLieuMau(String table) {
        Integer count = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM " + table, Integer.class);
        assertTrue(count != null && count > 0, "Bảng " + table + " chưa có dữ liệu, chạy lại database.sql");
    }

    @Test
    void coDuKhoaNgoai() {
        // 7 khóa ngoại được tạo trong database.sql
        Integer fk = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM sys.foreign_keys", Integer.class);
        assertEquals(7, fk, "Số khóa ngoại không đúng, chạy lại database.sql");
    }
}
