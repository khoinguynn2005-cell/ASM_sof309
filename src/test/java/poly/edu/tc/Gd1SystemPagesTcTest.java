package poly.edu.tc;

import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;
import poly.edu.TestSessions;

import java.util.List;
import java.util.Map;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.matchesPattern;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

/** Test case GĐ1: SystemController, các trang khung, GlobalModelAdvice + đa ngôn ngữ. TC-SYS-02 ở {@link SystemStatusDownTcTest}. */
@DisplayName("GĐ1 – Hệ thống, trang khung, đa ngôn ngữ")
class Gd1SystemPagesTcTest extends TcSupport {

    @Test
    @Tag("smoke")
    @DisplayName("TC-SYS-01: /system/status trả JSON, DB UP, số liệu đúng")
    void sys01() throws Exception {
        mvc.perform(get("/system/status"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.database").value("UP"))
                .andExpect(jsonPath("$.data.activePackages").value(11))
                .andExpect(jsonPath("$.data.activeConsultants").value(6))
                .andExpect(jsonPath("$.data.bookings").value(8));
    }

    @Test
    @DisplayName("TC-SYS-03: Tên ứng dụng và định dạng serverTime")
    void sys03() throws Exception {
        mvc.perform(get("/system/status"))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.application").value("CareerPathBooking"))
                .andExpect(jsonPath("$.serverTime", matchesPattern("\\d{2}/\\d{2}/\\d{4} \\d{2}:\\d{2}:\\d{2}")));
    }

    @Test
    @DisplayName("TC-PAGE-01: Trang đăng nhập có form username/password")
    void page01() throws Exception {
        mvc.perform(get("/auth/login"))
                .andExpect(status().isOk())
                .andExpect(view().name("auth/login"))
                .andExpect(content().string(containsString("name=\"username\"")))
                .andExpect(content().string(containsString("name=\"password\"")))
                .andExpect(content().string(containsString("class=\"site-header\"")));
    }

    @Test
    @DisplayName("TC-PAGE-02: Trang hồ sơ (đăng nhập minhlinh)")
    void page02() throws Exception {
        mvc.perform(get("/account/profile").session(TestSessions.student()))
                .andExpect(status().isOk()).andExpect(view().name("account/profile"));
    }

    @Test
    @DisplayName("TC-PAGE-03: Trang giỏ đặt lịch (khách)")
    void page03() throws Exception {
        mvc.perform(get("/cart/index")).andExpect(status().isOk()).andExpect(view().name("cart/index"));
    }

    @Test
    @DisplayName("TC-PAGE-04: Trang quản trị (admin) có số liệu từ DB")
    void page04() throws Exception {
        MvcResult r = mvc.perform(get("/admin/index").session(TestSessions.admin()))
                .andExpect(status().isOk()).andReturn();
        Map<String, Object> m = r.getModelAndView().getModel();
        assertEquals(4L, ((Number) m.get("categoryCount")).longValue());
        assertEquals(12L, ((Number) m.get("packageCount")).longValue());
        assertEquals(11L, ((Number) m.get("activePackageCount")).longValue());
        assertEquals(6L, ((Number) m.get("consultantCount")).longValue());
        assertEquals(8L, ((Number) m.get("bookingCount")).longValue());
        assertEquals(6, ((List<?>) m.get("modules")).size());
    }

    @Test
    @DisplayName("TC-ADV-01: currentPath + menu Gói tư vấn được tô đậm")
    void adv01() throws Exception {
        mvc.perform(get("/consultation/list"))
                .andExpect(model().attribute("currentPath", "/consultation/list"))
                .andExpect(content().string(containsString("class=\"nav-link active\" href=\"/consultation/list\"")));
    }

    @Test
    @DisplayName("TC-ADV-02: Link đổi sang tiếng Anh giữ nguyên tham số")
    void adv02() throws Exception {
        // Gửi tham số trên URL (giống trình duyệt). .param() của MockMvc KHÔNG tạo query string
        // nên getQueryString() = null -> lần chạy 1 fail giả (xem results/debug/D2).
        mvc.perform(get("/consultation/search?keyword=cv"))
                .andExpect(model().attribute("langUrlEn", "/consultation/search?keyword=cv&lang=en"));
    }

    @Test
    @DisplayName("TC-ADV-03: Ngôn ngữ được nhớ bằng cookie cho trang sau")
    void adv03() throws Exception {
        MvcResult first = mvc.perform(get("/home/index").param("lang", "en")).andReturn();
        Cookie lang = first.getResponse().getCookie("lang");
        assertNotNull(lang);
        mvc.perform(get("/home/about").cookie(lang))
                .andExpect(content().string(containsString("<html lang=\"en\"")));
    }

    @Test
    @DisplayName("TC-ADV-04: lang=fr (không hỗ trợ) -> hiển thị tiếng Việt")
    void adv04() throws Exception {
        mvc.perform(get("/home/index").param("lang", "fr"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("GÓI TƯ VẤN NỔI BẬT")))
                .andExpect(content().string(not(containsString("FEATURED PACKAGES"))));
    }

    @Test
    @Tag("bug")
    @DisplayName("TC-ADV-05: lang=fr -> thẻ html lang=vi (BUG-04)")
    void adv05() throws Exception {
        mvc.perform(get("/home/index").param("lang", "fr"))
                .andExpect(content().string(containsString("<html lang=\"vi\"")));
    }
}
