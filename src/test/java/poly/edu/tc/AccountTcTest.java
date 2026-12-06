package poly.edu.tc;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import poly.edu.TestSessions;
import poly.edu.dto.AuthUser;
import poly.edu.entity.Account;
import poly.edu.repository.AccountRepository;
import poly.edu.service.SessionService;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasProperty;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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

/** Test case GĐ2: AccountController (đăng ký, hồ sơ, đổi mật khẩu, quên mật khẩu). */
@DisplayName("GĐ2 – Tài khoản")
class AccountTcTest extends TcSupport {

    @Autowired AccountRepository accountRepository;
    @Autowired PasswordEncoder passwordEncoder;

    /** Đăng ký hợp lệ (sv_test01), ghi đè bằng các cặp (tên, giá trị). */
    private ResultActions signUp(String... overrides) throws Exception {
        Map<String, String> p = new LinkedHashMap<>();
        p.put("username", "sv_test01");
        p.put("password", "matkhau1");
        p.put("confirmPassword", "matkhau1");
        p.put("fullname", "Sinh Viên Test");
        p.put("email", "sv.test01@gmail.com");
        for (int i = 0; i < overrides.length; i += 2) {
            p.put(overrides[i], overrides[i + 1]);
        }
        var req = post("/account/sign-up");
        p.forEach(req::param);
        return mvc.perform(req);
    }

    private boolean canLogin(String username, String password) throws Exception {
        MockHttpSession s = guest();
        mvc.perform(post("/auth/login").session(s).param("username", username).param("password", password));
        return s.getAttribute(SessionService.USER_KEY) != null;
    }

    private ResultActions changePassword(MockHttpSession s, String current, String next) throws Exception {
        return mvc.perform(post("/account/change-password").session(s)
                .param("currentPassword", current).param("newPassword", next).param("confirmPassword", next));
    }

    // ============================ Đăng ký ============================

    @Test
    @DisplayName("TC-ACC-01: Mở trang đăng ký")
    void acc01() throws Exception {
        mvc.perform(get("/account/sign-up")).andExpect(status().isOk()).andExpect(view().name("account/sign-up"));
    }

    @Test
    @Tag("smoke")
    @DisplayName("TC-ACC-02: Đăng ký hợp lệ -> STUDENT, BCrypt, đăng nhập được")
    void acc02() throws Exception {
        signUp().andExpect(redirectedUrl("/auth/login?username=sv_test01"))
                .andExpect(flash().attribute("successKey", "signup.success"));
        Account a = accountRepository.findById("sv_test01").orElseThrow();
        assertEquals("STUDENT", a.getRole());
        assertTrue(a.getActive());
        assertTrue(a.getPassword().startsWith("$2"));
        assertTrue(canLogin("sv_test01", "matkhau1"));
    }

    @Test
    @DisplayName("TC-ACC-03: Username đã tồn tại")
    void acc03() throws Exception {
        signUp("username", "minhlinh")
                .andExpect(model().attributeHasFieldErrorCode("signUpForm", "username", "account.username.exists"))
                .andExpect(content().string(containsString("Tên đăng nhập đã được sử dụng")));
    }

    @Test
    @DisplayName("TC-ACC-04: Username 3 ký tự -> lỗi")
    void acc04() throws Exception {
        signUp("username", "abc").andExpect(model().attributeHasFieldErrorCode("signUpForm", "username", "Pattern"));
    }

    @Test
    @DisplayName("TC-ACC-05: Username 4 ký tự -> đăng ký được")
    void acc05() throws Exception {
        signUp("username", "abcd").andExpect(redirectedUrl("/auth/login?username=abcd"));
        assertTrue(accountRepository.existsById("abcd"));
    }

    @Test
    @DisplayName("TC-ACC-06: Username có dấu cách / tiếng Việt -> lỗi")
    void acc06() throws Exception {
        signUp("username", "minh linh").andExpect(model().attributeHasFieldErrorCode("signUpForm", "username", "Pattern"));
        signUp("username", "minhlính").andExpect(model().attributeHasFieldErrorCode("signUpForm", "username", "Pattern"));
    }

    @Test
    @DisplayName("TC-ACC-07: Mật khẩu 5 ký tự -> lỗi")
    void acc07() throws Exception {
        signUp("password", "12345", "confirmPassword", "12345")
                .andExpect(model().attributeHasFieldErrorCode("signUpForm", "password", "Size"))
                .andExpect(content().string(containsString("Mật khẩu từ 6 đến 50 ký tự")));
    }

    @Test
    @DisplayName("TC-ACC-08: Nhập lại mật khẩu không khớp")
    void acc08() throws Exception {
        signUp("password", "123456", "confirmPassword", "654321")
                .andExpect(model().attributeHasFieldErrorCode("signUpForm", "confirmPassword", "account.confirmPassword.mismatch"))
                .andExpect(content().string(containsString("Mật khẩu nhập lại không khớp")));
    }

    @Test
    @DisplayName("TC-ACC-09: Email thiếu tên miền a@b -> lỗi")
    void acc09() throws Exception {
        signUp("email", "a@b").andExpect(model().attributeHasFieldErrorCode("signUpForm", "email", "Pattern"));
    }

    @Test
    @DisplayName("TC-ACC-10: Email trùng (khác hoa thường) -> lỗi")
    void acc10() throws Exception {
        signUp("email", "MINHLINH@student.edu.vn")
                .andExpect(model().attributeHasFieldErrorCode("signUpForm", "email", "account.email.exists"))
                .andExpect(content().string(containsString("Email đã được tài khoản khác sử dụng")));
    }

    // ============================ Hồ sơ ============================

    @Test
    @DisplayName("TC-ACC-11: Xem hồ sơ: họ tên, email đúng; không có ô mật khẩu")
    void acc11() throws Exception {
        mvc.perform(get("/account/profile").session(TestSessions.student()))
                .andExpect(status().isOk())
                .andExpect(model().attribute("profileForm", hasProperty("fullname", is("Nguyễn Minh Linh"))))
                .andExpect(model().attribute("profileForm", hasProperty("email", is("minhlinh@student.edu.vn"))))
                .andExpect(content().string(not(containsString("type=\"password\""))));
    }

    @Test
    @DisplayName("TC-ACC-12: Cập nhật hồ sơ -> DB và tên trên header đổi theo")
    void acc12() throws Exception {
        MockHttpSession s = TestSessions.student();
        mvc.perform(post("/account/profile").session(s)
                        .param("fullname", "Nguyễn Minh Linh 2").param("email", "minhlinh@student.edu.vn"))
                .andExpect(redirectedUrl("/account/profile"));
        assertEquals("Nguyễn Minh Linh 2", accountRepository.findById("minhlinh").orElseThrow().getFullname());
        assertEquals("Nguyễn Minh Linh 2", ((AuthUser) s.getAttribute(SessionService.USER_KEY)).getFullname());
    }

    @Test
    @DisplayName("TC-ACC-13: Cập nhật email trùng tài khoản khác -> lỗi")
    void acc13() throws Exception {
        mvc.perform(post("/account/profile").session(TestSessions.student())
                        .param("fullname", "Nguyễn Minh Linh").param("email", "khoa.le@student.edu.vn"))
                .andExpect(model().attributeHasFieldErrorCode("profileForm", "email", "account.email.exists"));
    }

    // ============================ Đổi mật khẩu ============================

    @Test
    @DisplayName("TC-ACC-14: Sai mật khẩu hiện tại")
    void acc14() throws Exception {
        changePassword(TestSessions.student(), "sai", "moi123456")
                .andExpect(model().attributeHasFieldErrorCode("changePasswordForm", "currentPassword", "account.currentPassword.wrong"))
                .andExpect(content().string(containsString("Mật khẩu hiện tại không đúng")));
    }

    @Test
    @DisplayName("TC-ACC-15: Mật khẩu mới trùng mật khẩu cũ")
    void acc15() throws Exception {
        changePassword(TestSessions.student(), "123456", "123456")
                .andExpect(model().attributeHasFieldErrorCode("changePasswordForm", "newPassword", "account.newPassword.same"));
    }

    @Test
    @DisplayName("TC-ACC-16: Đổi mật khẩu thành công -> mật khẩu mới dùng được, cũ thì không")
    void acc16() throws Exception {
        changePassword(TestSessions.student(), "123456", "moi123456").andExpect(redirectedUrl("/account/profile"));
        assertTrue(passwordEncoder.matches("moi123456", accountRepository.findById("minhlinh").orElseThrow().getPassword()));
        assertTrue(canLogin("minhlinh", "moi123456"));
        assertFalse(canLogin("minhlinh", "123456"));
    }

    // ============================ Quên mật khẩu ============================

    @Test
    @DisplayName("TC-ACC-17: Quên mật khẩu đúng thông tin -> mật khẩu tạm 8 ký tự đăng nhập được")
    void acc17() throws Exception {
        MvcResult r = mvc.perform(post("/account/forgot-password").param("username", "khoa").param("email", "KHOA.LE@student.edu.vn"))
                .andExpect(redirectedUrl("/account/forgot-password")).andReturn();
        String temp = (String) r.getFlashMap().get("tempPassword");
        assertNotNull(temp);
        assertEquals(8, temp.length());
        assertTrue(canLogin("khoa", temp));
    }

    @Test
    @DisplayName("TC-ACC-18: Email không khớp -> thông báo chung")
    void acc18() throws Exception {
        mvc.perform(post("/account/forgot-password").param("username", "khoa").param("email", "sai@gmail.com"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Tên đăng nhập và email không khớp, hoặc tài khoản đang bị khóa.")));
    }

    @Test
    @DisplayName("TC-ACC-19: Tài khoản bị khóa -> không tạo mật khẩu tạm")
    void acc19() throws Exception {
        String hash = accountRepository.findById("locked").orElseThrow().getPassword();
        MvcResult r = mvc.perform(post("/account/forgot-password").param("username", "locked").param("email", "locked@student.edu.vn"))
                .andExpect(content().string(containsString("Tên đăng nhập và email không khớp, hoặc tài khoản đang bị khóa.")))
                .andReturn();
        assertNull(r.getFlashMap().get("tempPassword"));
        assertEquals(hash, accountRepository.findById("locked").orElseThrow().getPassword());
    }
}
