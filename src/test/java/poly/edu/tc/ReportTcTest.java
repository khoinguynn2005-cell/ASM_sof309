package poly.edu.tc;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;
import poly.edu.TestSessions;
import poly.edu.repository.ReportRepository.CategoryRevenue;
import poly.edu.repository.ReportRepository.ConsultantStat;
import poly.edu.repository.ReportRepository.TopCustomer;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

/** Test case GĐ2: trang báo cáo /admin/report/index (số liệu tính từ database.sql, lịch đã hủy không tính). */
@DisplayName("GĐ2 – Báo cáo thống kê")
class ReportTcTest extends TcSupport {

    private MvcResult report() throws Exception {
        return mvc.perform(get("/admin/report/index").session(TestSessions.admin()))
                .andExpect(status().isOk()).andExpect(view().name("admin/report/index")).andReturn();
    }

    @Test
    @Tag("smoke")
    @DisplayName("TC-RPT-01: Doanh thu theo loại: STUDY đầu bảng 1.600.000, tổng 4.630.000")
    void rpt01() throws Exception {
        MvcResult r = report();
        List<CategoryRevenue> rows = modelOf(r, "revenue");
        assertEquals(4, rows.size());
        CategoryRevenue study = rows.get(0);
        assertEquals("STUDY", study.getCategoryId());
        assertEquals(1_600_000, study.getRevenue(), 0.01);
        assertEquals(3, study.getSessions());
        assertEquals(750_000, study.getMaxPrice(), 0.01);
        assertEquals(250_000, study.getMinPrice(), 0.01);
        assertEquals(533_333, study.getAvgPrice(), 1);
        assertEquals(4_630_000, ((Number) modelOf(r, "totalRevenue")).doubleValue(), 0.01);
    }

    @Test
    @DisplayName("TC-RPT-02: Top khách hàng: minhlinh 3 lịch 2.200.000; khoa 2 lịch 1.050.000; mai 1 lịch 1.030.000")
    void rpt02() throws Exception {
        List<TopCustomer> rows = modelOf(report(), "customers");
        assertEquals(List.of("minhlinh", "khoa", "mai"), rows.stream().map(TopCustomer::getUsername).toList());
        assertEquals(3, rows.get(0).getBookingCount());
        assertEquals(2_200_000, rows.get(0).getTotalSpent(), 0.01);
        assertEquals(2, rows.get(1).getBookingCount());
        assertEquals(1_050_000, rows.get(1).getTotalSpent(), 0.01);
        assertEquals(1, rows.get(2).getBookingCount());
        assertEquals(1_030_000, rows.get(2).getTotalSpent(), 0.01);
    }

    @Test
    @DisplayName("TC-RPT-03: Chuyên viên được đặt nhiều: CV1 đầu bảng, 3 lượt, 1.350.000")
    void rpt03() throws Exception {
        List<ConsultantStat> rows = modelOf(report(), "consultants");
        assertEquals(1, rows.get(0).getConsultantId());
        assertEquals(3, rows.get(0).getSessions());
        assertEquals(1_350_000, rows.get(0).getRevenue(), 0.01);
    }

    @Test
    @DisplayName("TC-RPT-04: Tổng lượt trên trang báo cáo = 11")
    void rpt04() throws Exception {
        assertEquals(11L, ((Number) modelOf(report(), "totalSessions")).longValue());
    }
}
