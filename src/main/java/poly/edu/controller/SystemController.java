package poly.edu.controller;

import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ResponseBody;
import poly.edu.service.BookingService;
import poly.edu.service.ConsultantService;
import poly.edu.service.ConsultationService;

import javax.sql.DataSource;
import java.sql.Connection;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Kiểm tra trạng thái hệ thống (MVC-03): /system/status
 *
 * @ResponseBody: giá trị return KHÔNG phải tên View mà được ghi thẳng vào response.
 * Trả về Map -> Spring dùng Jackson đổi thành JSON, ví dụ:
 *   {"application":"CareerPathBooking","status":"UP","database":"UP",...}
 * Dùng cho người quản trị / công cụ giám sát, không cần giao diện HTML.
 */
@Controller
@RequiredArgsConstructor
public class SystemController {

    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");

    private final DataSource dataSource;
    private final ConsultationService consultationService;
    private final ConsultantService consultantService;
    private final BookingService bookingService;

    @GetMapping("/system/status")
    @ResponseBody
    public Map<String, Object> status(HttpServletResponse response) {
        // LinkedHashMap: giữ đúng thứ tự các trường khi in ra JSON
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("application", "CareerPathBooking");
        result.put("serverTime", LocalDateTime.now().format(TIME_FORMAT));

        boolean databaseUp = isDatabaseUp();
        result.put("status", databaseUp ? "UP" : "DOWN");
        result.put("database", databaseUp ? "UP" : "DOWN");

        if (databaseUp) {
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("activePackages", consultationService.countActive());
            data.put("activeConsultants", consultantService.countActive());
            data.put("bookings", bookingService.count());
            result.put("data", data);
        } else {
            // 503 Service Unavailable: công cụ giám sát biết ngay hệ thống đang lỗi
            response.setStatus(HttpServletResponse.SC_SERVICE_UNAVAILABLE);
        }
        return result;
    }

    /** Mượn 1 kết nối và hỏi driver kết nối còn dùng được không (chờ tối đa 2 giây). */
    private boolean isDatabaseUp() {
        try (Connection connection = dataSource.getConnection()) {
            return connection.isValid(2);
        } catch (Exception e) {
            return false;
        }
    }
}
