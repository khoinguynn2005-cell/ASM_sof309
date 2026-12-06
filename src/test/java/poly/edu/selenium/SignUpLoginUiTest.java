package poly.edu.selenium;

import org.springframework.beans.factory.annotation.Autowired;
import org.testng.annotations.AfterClass;
import org.testng.annotations.Test;
import poly.edu.repository.AccountRepository;
import poly.edu.selenium.pages.LoginPage;
import poly.edu.selenium.pages.SignUpPage;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertTrue;

/** Y4 – Kịch bản giao diện: đăng ký tài khoản mới, đăng nhập, đăng xuất. */
public class SignUpLoginUiTest extends BaseUiTest {

    /** Username duy nhất mỗi lần chạy (chỉ chữ thường, số, gạch dưới – đúng quy tắc BR-36). */
    private final String username = "ui_" + System.currentTimeMillis() % 100_000_000;
    private static final String FULLNAME = "Sinh Viên Selenium";
    private static final String PASSWORD = "matkhau1";

    @Autowired AccountRepository accountRepository;

    @Test(groups = {"smoke"}, priority = 1, description = "UI-01: Đăng ký hợp lệ -> sang trang đăng nhập, điền sẵn username")
    public void signUpValid() {
        SignUpPage page = new SignUpPage(driver, baseUrl).open();
        page.signUp(username, FULLNAME, username + "@gmail.com", PASSWORD, PASSWORD);

        assertEquals(page.currentPath(), "/auth/login");
        assertTrue(page.successMessage().contains("Đăng ký thành công"));
        assertEquals(new LoginPage(driver, baseUrl).usernameValue(), username);
    }

    // Review Y6 – quyết định #3: cần tài khoản của UI-01; UI-01 lỗi -> UI-02, UI-03 Skipped thay vì Fail
    @Test(groups = {"smoke"}, priority = 2, dependsOnMethods = "signUpValid",
            description = "UI-02: Đăng nhập bằng tài khoản vừa đăng ký -> trang chủ, header có họ tên")
    public void loginWithNewAccount() {
        LoginPage page = new LoginPage(driver, baseUrl).open();
        page.loginAs(username, PASSWORD);

        assertEquals(page.currentPath(), "/home/index");
        assertTrue(page.successMessage().contains("Xin chào " + FULLNAME));
        assertEquals(page.loggedInName(), FULLNAME);
    }

    @Test(groups = {"regression"}, priority = 3, dependsOnMethods = "loginWithNewAccount",
            description = "UI-03: Đăng xuất -> header không còn tên người dùng")
    public void logout() {
        LoginPage page = new LoginPage(driver, baseUrl);
        page.logout();

        assertEquals(page.currentPath(), "/home/index");
        assertTrue(page.successMessage().contains("Bạn đã đăng xuất"));
        assertEquals(page.loggedInName(), "");
    }

    @Test(groups = {"regression"}, priority = 4, description = "UI-04: Đăng ký sai (trùng username, email sai, mật khẩu không khớp) -> báo lỗi từng ô")
    public void signUpInvalid() {
        SignUpPage page = new SignUpPage(driver, baseUrl).open();
        page.signUp("minhlinh", "X", "a@b", "123456", "654321");

        assertEquals(page.currentPath(), "/account/sign-up");
        assertEquals(page.fieldError("username"), "Tên đăng nhập đã được sử dụng");
        assertTrue(page.fieldError("email").startsWith("Email không đúng định dạng"));
        assertEquals(page.fieldError("confirmPassword"), "Mật khẩu nhập lại không khớp");
    }

    @Test(groups = {"regression"}, priority = 5, description = "UI-05: Đăng nhập sai mật khẩu -> thông báo lỗi, vẫn ở trang đăng nhập")
    public void loginWrongPassword() {
        LoginPage page = new LoginPage(driver, baseUrl).open();
        page.loginAs("minhlinh", "sai_mat_khau");

        assertEquals(page.currentPath(), "/auth/login");
        assertEquals(page.errorMessage(), "Tên đăng nhập hoặc mật khẩu không đúng.");
    }

    /** Dọn dữ liệu: xóa tài khoản đã tạo qua giao diện (không có lịch đặt nên xóa được). */
    @AfterClass(alwaysRun = true)
    public void cleanUp() {
        accountRepository.findById(username).ifPresent(accountRepository::delete);
    }
}
