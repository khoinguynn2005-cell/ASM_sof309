package poly.edu;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;
import poly.edu.dto.AuthUser;
import poly.edu.entity.Account;
import poly.edu.repository.AccountRepository;
import poly.edu.service.SessionService;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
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

/**
 * GĐ2 - Tài khoản + bảo mật (ACCOUNT-01, SECURITY-01, SECURITY-02).
 * Đăng nhập THẬT bằng tài khoản mẫu (mật khẩu 123456, lưu BCrypt).
 * @Transactional: đăng ký / đổi mật khẩu trong test tự rollback, không làm bẩn database.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@ExtendWith(OutputCaptureExtension.class)
class AuthFlowTest {

    @Autowired MockMvc mvc;
    @Autowired AccountRepository accountRepository;
    @Autowired PasswordEncoder passwordEncoder;

    private MvcResult login(MockHttpSession session, String username, String password) throws Exception {
        return mvc.perform(post("/auth/login").session(session)
                .param("username", username).param("password", password)).andReturn();
    }

    private static AuthUser userIn(MockHttpSession session) {
        return (AuthUser) session.getAttribute(SessionService.USER_KEY);
    }

    // ===================== AuthInterceptor =====================

    @Test
    void khach_vaoTrangCanDangNhap_bichuyenSangLogin_roiQuayLaiDungTrang() throws Exception {
        MockHttpSession session = new MockHttpSession();
        mvc.perform(get("/booking/list").session(session))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/auth/login"));

        // Đăng nhập xong quay lại đúng /booking/list (không phải trang chủ)
        mvc.perform(post("/auth/login").session(session).param("username", "minhlinh").param("password", "123456"))
                .andExpect(redirectedUrl("/booking/list"));
        assertEquals("STUDENT", userIn(session).getRole());
    }

    @Test
    void sinhVien_vaoTrangAdmin_biChan() throws Exception {
        mvc.perform(get("/admin/index").session(TestSessions.student()))
                .andExpect(redirectedUrl("/auth/access-denied"));
        mvc.perform(get("/auth/access-denied").session(TestSessions.student()))
                .andExpect(status().isForbidden())
                .andExpect(content().string(containsString("không có quyền")));
    }

    @Test
    void consultantVaAdmin_khongDungGioDatLich() throws Exception {
        mvc.perform(get("/cart/index").session(TestSessions.consultant())).andExpect(redirectedUrl("/auth/access-denied"));
        mvc.perform(get("/cart/index").session(TestSessions.admin())).andExpect(redirectedUrl("/auth/access-denied"));
        mvc.perform(get("/booking/form").session(TestSessions.consultant())).andExpect(redirectedUrl("/auth/access-denied"));
    }

    @Test
    void maTranPhanQuyen_cacTruongHopDuocPhep() throws Exception {
        mvc.perform(get("/cart/index")).andExpect(status().isOk());                                        // Guest
        mvc.perform(get("/consultation/list")).andExpect(status().isOk());                                 // Guest
        mvc.perform(get("/booking/list").session(TestSessions.consultant())).andExpect(status().isOk());   // Consultant
        mvc.perform(get("/consultant/schedule").session(TestSessions.admin())).andExpect(status().isOk()); // Admin
        mvc.perform(get("/consultant/schedule").session(TestSessions.student()))
                .andExpect(redirectedUrl("/auth/access-denied"));                                          // Student
    }

    @Test
    void logInterceptor_ghiLogCaRequestBiChan(CapturedOutput output) throws Exception {
        mvc.perform(get("/admin/index").session(TestSessions.student()));
        assertTrue(output.getOut().contains("[ACCESS]"));
        assertTrue(output.getOut().contains("GET /admin/index | user=minhlinh | role=STUDENT | BLOCKED"));
    }

    // ===================== Đăng nhập / đăng xuất =====================

    @Test
    void dangNhapDung_theoVaiTro() throws Exception {
        MockHttpSession s1 = new MockHttpSession();
        assertEquals("/home/index", login(s1, "minhlinh", "123456").getResponse().getRedirectedUrl());
        MockHttpSession s2 = new MockHttpSession();
        assertEquals("/admin/index", login(s2, "admin", "123456").getResponse().getRedirectedUrl());
        MockHttpSession s3 = new MockHttpSession();
        assertEquals("/consultant/schedule", login(s3, "tuan", "123456").getResponse().getRedirectedUrl());
    }

    @Test
    void dangNhapSai_hoacTaiKhoanBiKhoa() throws Exception {
        mvc.perform(post("/auth/login").param("username", "minhlinh").param("password", "sai"))
                .andExpect(status().isOk())
                .andExpect(view().name("auth/login"))
                .andExpect(content().string(containsString("Tên đăng nhập hoặc mật khẩu không đúng")));
        mvc.perform(post("/auth/login").param("username", "locked").param("password", "123456"))
                .andExpect(content().string(containsString("Tài khoản đã bị khóa")));
        mvc.perform(post("/auth/login").param("username", "").param("password", ""))
                .andExpect(model().attributeHasFieldErrors("loginForm", "username", "password"));
    }

    @Test
    void dangXuat_xoaSession() throws Exception {
        MockHttpSession session = TestSessions.student();
        mvc.perform(get("/auth/logout").session(session)).andExpect(redirectedUrl("/home/index"));
        assertTrue(session.isInvalid());
    }

    // ===================== Đăng ký =====================

    @Test
    void dangKy_thanhCong_matKhauDuocMaHoa_vaDangNhapDuoc() throws Exception {
        mvc.perform(post("/account/sign-up")
                        .param("username", "sv_test01").param("fullname", "Sinh Viên Test")
                        .param("email", "sv.test01@gmail.com")
                        .param("password", "matkhau1").param("confirmPassword", "matkhau1"))
                .andExpect(redirectedUrl("/auth/login?username=sv_test01"))
                .andExpect(flash().attribute("successKey", "signup.success"));

        Account created = accountRepository.findById("sv_test01").orElseThrow();
        assertEquals("STUDENT", created.getRole());
        assertTrue(created.getPassword().startsWith("$2a$"), "Mật khẩu phải lưu dạng BCrypt");
        assertTrue(passwordEncoder.matches("matkhau1", created.getPassword()));

        MockHttpSession session = new MockHttpSession();
        login(session, "sv_test01", "matkhau1");
        assertNotNull(userIn(session));
    }

    @Test
    void dangKy_trungUsernameEmail_saiEmail_matKhauKhongKhop() throws Exception {
        mvc.perform(post("/account/sign-up")
                        .param("username", "minhlinh").param("fullname", "X")
                        .param("email", "minhlinh@student.edu.vn")
                        .param("password", "123456").param("confirmPassword", "654321"))
                .andExpect(model().attributeHasFieldErrorCode("signUpForm", "username", "account.username.exists"))
                .andExpect(model().attributeHasFieldErrorCode("signUpForm", "email", "account.email.exists"))
                .andExpect(model().attributeHasFieldErrorCode("signUpForm", "confirmPassword", "account.confirmPassword.mismatch"));
        // "a@b" không có tên miền .xx -> bị từ chối (BUG-03 đã sửa ở GĐ2)
        mvc.perform(post("/account/sign-up")
                        .param("username", "abcd").param("fullname", "X").param("email", "a@b")
                        .param("password", "123456").param("confirmPassword", "123456"))
                .andExpect(model().attributeHasFieldErrorCode("signUpForm", "email", "Pattern"));
    }

    // ===================== Hồ sơ / mật khẩu =====================

    @Test
    void hoSo_canDangNhap_vaCapNhatDuoc() throws Exception {
        mvc.perform(get("/account/profile")).andExpect(redirectedUrl("/auth/login"));
        MockHttpSession session = TestSessions.student();
        mvc.perform(post("/account/profile").session(session)
                        .param("fullname", "Nguyễn Minh Linh 2").param("email", "minhlinh@student.edu.vn"))
                .andExpect(redirectedUrl("/account/profile"));
        assertEquals("Nguyễn Minh Linh 2", accountRepository.findById("minhlinh").orElseThrow().getFullname());
        assertEquals("Nguyễn Minh Linh 2", userIn(session).getFullname());   // header cập nhật theo
        // Email đã thuộc tài khoản khác
        mvc.perform(post("/account/profile").session(session)
                        .param("fullname", "X").param("email", "khoa.le@student.edu.vn"))
                .andExpect(model().attributeHasFieldErrorCode("profileForm", "email", "account.email.exists"));
    }

    @Test
    void doiMatKhau() throws Exception {
        MockHttpSession session = TestSessions.student();
        mvc.perform(post("/account/change-password").session(session)
                        .param("currentPassword", "sai").param("newPassword", "moi123456").param("confirmPassword", "moi123456"))
                .andExpect(model().attributeHasFieldErrorCode("changePasswordForm", "currentPassword", "account.currentPassword.wrong"));
        mvc.perform(post("/account/change-password").session(session)
                        .param("currentPassword", "123456").param("newPassword", "moi123456").param("confirmPassword", "moi123456"))
                .andExpect(redirectedUrl("/account/profile"));
        assertTrue(passwordEncoder.matches("moi123456", accountRepository.findById("minhlinh").orElseThrow().getPassword()));
    }

    @Test
    void quenMatKhau_taoMatKhauTam_dangNhapDuoc() throws Exception {
        MvcResult result = mvc.perform(post("/account/forgot-password")
                        .param("username", "khoa").param("email", "KHOA.LE@student.edu.vn"))
                .andExpect(redirectedUrl("/account/forgot-password"))
                .andReturn();
        String temp = (String) result.getFlashMap().get("tempPassword");
        assertNotNull(temp);
        assertEquals(8, temp.length());
        MockHttpSession session = new MockHttpSession();
        login(session, "khoa", temp);
        assertNotNull(userIn(session));

        // Không khớp -> báo chung, không tạo mật khẩu
        mvc.perform(post("/account/forgot-password").param("username", "khoa").param("email", "sai@gmail.com"))
                .andExpect(content().string(containsString("không khớp")));
        // Tài khoản bị khóa cũng không đặt lại được
        MockHttpSession locked = new MockHttpSession();
        mvc.perform(post("/account/forgot-password").session(locked)
                        .param("username", "locked").param("email", "locked@student.edu.vn"))
                .andExpect(status().isOk());
        assertNull(userIn(locked));
    }

    // ===================== Lịch tư vấn của Consultant =====================

    @Test
    void consultant_chiThayBuoiCuaMinh() throws Exception {
        // tuan = chuyên viên #1: 4 buổi (#1, #6, #7, #11), 2 buổi từ hôm nay trở đi
        mvc.perform(get("/consultant/schedule").session(TestSessions.consultant()).param("scope", "all"))
                .andExpect(model().attribute("details", hasSize(4)));
        mvc.perform(get("/consultant/schedule").session(TestSessions.consultant()))
                .andExpect(model().attribute("details", hasSize(2)));
        // Admin xem được tất cả 12 buổi
        mvc.perform(get("/consultant/schedule").session(TestSessions.admin()).param("scope", "all"))
                .andExpect(model().attribute("details", hasSize(12)));
    }
}
