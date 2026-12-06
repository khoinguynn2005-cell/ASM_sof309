package poly.edu.tc;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import poly.edu.controller.SystemController;
import poly.edu.service.BookingService;
import poly.edu.service.ConsultantService;
import poly.edu.service.ConsultationService;

import javax.sql.DataSource;
import java.sql.SQLException;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * TC-SYS-02: không thể tắt SQL Server thật khi đang chạy cả bộ test, nên dùng Mockito
 * giả một DataSource luôn lỗi kết nối và dựng SystemController độc lập (standalone MockMvc, không cần Spring context).
 */
@DisplayName("GĐ1 – /system/status khi mất kết nối DB")
class SystemStatusDownTcTest {

    @Test
    @DisplayName("TC-SYS-02: DB mất kết nối -> HTTP 503, status DOWN, không có data")
    void sys02() throws Exception {
        DataSource broken = mock(DataSource.class);
        when(broken.getConnection()).thenThrow(new SQLException("Connection refused (giả lập)"));
        ConsultationService packages = mock(ConsultationService.class);
        ConsultantService consultants = mock(ConsultantService.class);
        BookingService bookings = mock(BookingService.class);

        MockMvc mvc = MockMvcBuilders.standaloneSetup(new SystemController(broken, packages, consultants, bookings)).build();

        mvc.perform(get("/system/status"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.status").value("DOWN"))
                .andExpect(jsonPath("$.database").value("DOWN"))
                .andExpect(jsonPath("$.data").doesNotExist());
        verifyNoInteractions(packages, consultants, bookings);   // không truy vấn số liệu khi DB chết
    }
}
