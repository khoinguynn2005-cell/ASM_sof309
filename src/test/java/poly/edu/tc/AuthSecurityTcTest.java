package poly.edu.tc;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MvcResult;
import poly.edu.TestSessions;
import poly.edu.dto.AuthUser;
import poly.edu.service.SessionService;

import java.util.Arrays;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

/** Test case GĐ2: AuthController, AuthInterceptor (ma trận phân quyền), LogInterceptor. */
@DisplayName("GĐ2 – Đăng nhập, phân quyền, ghi log")
@ExtendWith(OutputCaptureExtension.class)
class AuthSecurityTcTest extends TcSupport {

    private MvcResult login(MockHttpSession session, String username, String password) throws Exception {
        return mvc.perform(post("/auth/login").session(session).param("username", username).param("password", password))
                .andReturn();
    }

    private static AuthUser userIn(MockHttpSession session) {
        return (AuthUser) session.getAttribute(SessionService.USER_KEY);
    }

    // ============================ AUTH ============================

    @Test
    @DisplayName("TC-AUTH-01: Mở trang đăng nhập")
    void auth01() throws Exception {
        mvc.perform(get("/auth/login"))
                .andExpect(status().isOk()).andExpect(view().name("auth/login"))
                .andExpect(content().string(containsString("name=\"username\"")))
                .andExpect(content().string(containsString("name=\"password\"")));
    }

    @Test
    @Tag("smoke")
    @DisplayName("TC-AUTH-02: Đăng nhập STUDENT đúng -> trang chủ + lời chào")
    void auth02() throws Exception {
        MockHttpSession s = guest();
        mvc.perform(post("/auth/login").session(s).param("username", "minhlinh").param("password", "123456"))
                .andExpect(redirectedUrl("/home/index"))
                .andExpect(flash().attribute("successKey", "login.success"))
                .andExpect(flash().attribute("messageArg", "Nguyễn Minh Linh"));
        assertEquals("STUDENT", userIn(s).getRole());
    }

    @Test
    @DisplayName("TC-AUTH-03: Đăng nhập ADMIN -> trang quản trị")
    void auth03() throws Exception {
        assertEquals("/admin/index", login(guest(), "admin", "123456").getResponse().getRedirectedUrl());
    }

    @Test
    @DisplayName("TC-AUTH-04: Đăng nhập CONSULTANT -> lịch tư vấn")
    void auth04() throws Exception {
        assertEquals("/consultant/schedule", login(guest(), "tuan", "123456").getResponse().getRedirectedUrl());
    }

    @Test
    @DisplayName("TC-AUTH-05: Sai mật khẩu -> thông báo chung, không đăng nhập")
    void auth05() throws Exception {
        MockHttpSession s = guest();
        mvc.perform(post("/auth/login").session(s).param("username", "minhlinh").param("password", "sai123"))
                .andExpect(status().isOk()).andExpect(view().name("auth/login"))
                .andExpect(content().string(containsString("Tên đăng nhập hoặc mật khẩu không đúng.")));
        assertNull(userIn(s));
    }

    @Test
    @DisplayName("TC-AUTH-06: Username không tồn tại -> cùng thông báo như sai mật khẩu")
    void auth06() throws Exception {
        mvc.perform(post("/auth/login").param("username", "khongco").param("password", "123456"))
                .andExpect(content().string(containsString("Tên đăng nhập hoặc mật khẩu không đúng.")));
    }

    @Test
    @DisplayName("TC-AUTH-07: Tài khoản bị khóa, đúng mật khẩu -> báo bị khóa")
    void auth07() throws Exception {
        MockHttpSession s = guest();
        mvc.perform(post("/auth/login").session(s).param("username", "locked").param("password", "123456"))
                .andExpect(content().string(containsString("Tài khoản đã bị khóa, vui lòng liên hệ quản trị viên.")));
        assertNull(userIn(s));
    }

    @Test
    @DisplayName("TC-AUTH-08: Tài khoản bị khóa, sai mật khẩu -> không lộ trạng thái khóa")
    void auth08() throws Exception {
        mvc.perform(post("/auth/login").param("username", "locked").param("password", "sai"))
                .andExpect(content().string(containsString("Tên đăng nhập hoặc mật khẩu không đúng.")));
    }

    @Test
    @DisplayName("TC-AUTH-09: Bỏ trống cả hai ô -> lỗi dưới từng ô")
    void auth09() throws Exception {
        mvc.perform(post("/auth/login").param("username", "").param("password", ""))
                .andExpect(model().attributeHasFieldErrors("loginForm", "username", "password"))
                .andExpect(content().string(containsString("Vui lòng nhập tên đăng nhập")))
                .andExpect(content().string(containsString("Vui lòng nhập mật khẩu")));
    }

    @Test
    @DisplayName("TC-AUTH-10: Bị chặn -> đăng nhập -> quay lại đúng trang")
    void auth10() throws Exception {
        MockHttpSession s = guest();
        mvc.perform(get("/booking/list").session(s)).andExpect(redirectedUrl("/auth/login"));
        mvc.perform(post("/auth/login").session(s).param("username", "minhlinh").param("password", "123456"))
                .andExpect(redirectedUrl("/booking/list"));
    }

    @Test
    @DisplayName("TC-AUTH-11: Đã đăng nhập mở lại trang login -> về trang của vai trò")
    void auth11() throws Exception {
        mvc.perform(get("/auth/login").session(TestSessions.admin())).andExpect(redirectedUrl("/admin/index"));
    }

    @Test
    @DisplayName("TC-AUTH-12: Đăng xuất -> hủy session")
    void auth12() throws Exception {
        MockHttpSession s = TestSessions.student();
        mvc.perform(get("/auth/logout").session(s))
                .andExpect(redirectedUrl("/home/index"))
                .andExpect(flash().attribute("successKey", "logout.success"));
        assertTrue(s.isInvalid());
    }

    @Test
    @DisplayName("TC-AUTH-13: Trang không đủ quyền -> 403 + tên tài khoản")
    void auth13() throws Exception {
        mvc.perform(get("/auth/access-denied").session(TestSessions.student()))
                .andExpect(status().isForbidden())
                .andExpect(view().name("auth/access-denied"))
                .andExpect(content().string(containsString("minhlinh")));
    }

    @Test
    @DisplayName("TC-AUTH-14: Đổi mã session sau đăng nhập (chống session fixation)")
    void auth14() throws Exception {
        MockHttpSession s = guest();
        String before = s.getId();
        login(s, "minhlinh", "123456");
        assertNotEquals(before, s.getId());
    }

    // ============================ SEC: ma trận phân quyền ============================

    @Test
    @DisplayName("TC-SEC-01: Khách vào trang quản trị -> đăng nhập")
    void sec01() throws Exception {
        mvc.perform(get("/admin/index")).andExpect(redirectedUrl("/auth/login"));
    }

    @Test
    @Tag("smoke")
    @DisplayName("TC-SEC-02: STUDENT vào trang quản trị -> không đủ quyền")
    void sec02() throws Exception {
        mvc.perform(get("/admin/index").session(TestSessions.student())).andExpect(redirectedUrl("/auth/access-denied"));
    }

    @Test
    @DisplayName("TC-SEC-03: CONSULTANT vào quản trị loại tư vấn -> không đủ quyền")
    void sec03() throws Exception {
        mvc.perform(get("/admin/category/index").session(TestSessions.consultant()))
                .andExpect(redirectedUrl("/auth/access-denied"));
    }

    @Test
    @DisplayName("TC-SEC-04: CONSULTANT, ADMIN vào giỏ -> không đủ quyền")
    void sec04() throws Exception {
        mvc.perform(get("/cart/index").session(TestSessions.consultant())).andExpect(redirectedUrl("/auth/access-denied"));
        mvc.perform(get("/cart/index").session(TestSessions.admin())).andExpect(redirectedUrl("/auth/access-denied"));
    }

    @Test
    @DisplayName("TC-SEC-05: STUDENT vào lịch tư vấn -> không đủ quyền")
    void sec05() throws Exception {
        mvc.perform(get("/consultant/schedule").session(TestSessions.student()))
                .andExpect(redirectedUrl("/auth/access-denied"));
    }

    @Test
    @DisplayName("TC-SEC-06: Khách dùng giỏ -> được phép")
    void sec06() throws Exception {
        mvc.perform(get("/cart/index")).andExpect(status().isOk());
    }

    @Test
    @DisplayName("TC-SEC-07: Khách: đăng ký, quên mật khẩu được; hồ sơ phải đăng nhập")
    void sec07() throws Exception {
        mvc.perform(get("/account/sign-up")).andExpect(status().isOk());
        mvc.perform(get("/account/forgot-password")).andExpect(status().isOk());
        mvc.perform(get("/account/profile")).andExpect(redirectedUrl("/auth/login"));
    }

    @Test
    @DisplayName("TC-SEC-08: CONSULTANT không đặt lịch nhưng xem được danh sách lịch")
    void sec08() throws Exception {
        mvc.perform(get("/booking/form").session(TestSessions.consultant())).andExpect(redirectedUrl("/auth/access-denied"));
        mvc.perform(get("/booking/list").session(TestSessions.consultant())).andExpect(status().isOk());
    }

    @Test
    @DisplayName("TC-SEC-09: ADMIN vào lịch tư vấn -> được phép")
    void sec09() throws Exception {
        mvc.perform(get("/consultant/schedule").session(TestSessions.admin())).andExpect(status().isOk());
    }

    // ============================ LOG ============================

    @Test
    @DisplayName("TC-LOG-01: Ghi log request bị chặn")
    void log01(CapturedOutput output) throws Exception {
        mvc.perform(get("/admin/index").session(TestSessions.student()));
        String line = Arrays.stream(output.getOut().split("\\R"))
                .filter(l -> l.contains("[ACCESS]") && l.contains("GET /admin/index")).reduce((a, b) -> b).orElse("");
        assertTrue(line.contains("user=minhlinh | role=STUDENT | BLOCKED | 302"), line);
        assertTrue(line.matches(".*\\d+ ?ms.*"), line);
    }

    @Test
    @DisplayName("TC-LOG-02: Ghi log request của khách")
    void log02(CapturedOutput output) throws Exception {
        mvc.perform(get("/home/index"));
        assertTrue(output.getOut().contains("GET /home/index | user=- | role=GUEST | ALLOWED | 200"));
    }

    @Test
    @DisplayName("TC-LOG-03: Không ghi log file tĩnh")
    void log03(CapturedOutput output) throws Exception {
        mvc.perform(get("/css/app.css"));
        assertFalse(output.getOut().contains("GET /css/app.css"));
    }
}
