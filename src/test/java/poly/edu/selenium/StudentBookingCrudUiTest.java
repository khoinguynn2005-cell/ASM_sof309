package poly.edu.selenium;

import org.springframework.beans.factory.annotation.Autowired;
import org.testng.annotations.AfterClass;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;
import poly.edu.repository.AccountRepository;
import poly.edu.repository.BookingRepository;
import poly.edu.selenium.pages.BookingFormPage;
import poly.edu.selenium.pages.BookingPage;
import poly.edu.selenium.pages.CartPage;
import poly.edu.selenium.pages.ChangePasswordPage;
import poly.edu.selenium.pages.CheckoutPage;
import poly.edu.selenium.pages.ConsultationListPage;
import poly.edu.selenium.pages.LoginPage;
import poly.edu.selenium.pages.ProfilePage;
import poly.edu.selenium.pages.SignUpPage;

import java.time.LocalDate;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertTrue;

/**
 * Y4 – Vai trò STUDENT (khách hàng đã đăng nhập): sửa hồ sơ, đổi mật khẩu, đặt lịch (form nhanh và qua giỏ), hủy lịch.
 * Dùng tài khoản do chính lớp này đăng ký (không đụng tới minhlinh) và xóa lịch + tài khoản trong @AfterClass.
 * Các test chạy nối tiếp trong cùng một phiên đăng nhập nên có dependsOnMethods.
 */
public class StudentBookingCrudUiTest extends BaseUiTest {

    private static final String OLD_PASSWORD = "matkhau1";
    private static final String NEW_PASSWORD = "matkhau2";
    private static final String PHONE = "0912345678";

    /** Chỉ chữ thường, số, gạch dưới (BR-36); duy nhất mỗi lần chạy. */
    private final String username = "uis_" + System.currentTimeMillis() % 100_000_000;
    private final String newFullname = "Sinh Viên Đã Sửa";
    private final String newEmail = username + "_moi@gmail.com";

    @Autowired AccountRepository accountRepository;
    @Autowired BookingRepository bookingRepository;

    private LoginPage login;
    private BookingPage bookings;
    private long quickBookingId;

    @BeforeClass(alwaysRun = true, dependsOnMethods = "openBrowser")
    public void registerAndLogin() {
        login = new LoginPage(driver, baseUrl);
        bookings = new BookingPage(driver, baseUrl);
        new SignUpPage(driver, baseUrl).open()
                .signUp(username, "Sinh Viên Student", username + "@gmail.com", OLD_PASSWORD, OLD_PASSWORD);
        login.open().loginAs(username, OLD_PASSWORD);
    }

    @Test(groups = {"regression"}, priority = 1,
            description = "UI-14: Student sửa hồ sơ (họ tên, email) -> thông báo, dữ liệu mới được giữ lại")
    public void updateProfile() {
        ProfilePage profile = new ProfilePage(driver, baseUrl).open();
        profile.update(newFullname, newEmail);

        assertEquals(profile.successMessage(), "Đã cập nhật hồ sơ.");
        assertEquals(profile.fullnameValue(), newFullname);
        assertEquals(profile.emailValue(), newEmail);
        assertEquals(profile.loggedInName(), newFullname, "Header phải hiện họ tên mới");
    }

    @Test(groups = {"regression"}, priority = 2, dependsOnMethods = "updateProfile",
            description = "UI-15: Đổi mật khẩu -> đăng nhập lại: mật khẩu cũ bị từ chối, mật khẩu mới vào được")
    public void changePassword() {
        ChangePasswordPage page = new ChangePasswordPage(driver, baseUrl).open();
        page.change(OLD_PASSWORD, NEW_PASSWORD, NEW_PASSWORD);
        assertEquals(page.successMessage(), "Đã đổi mật khẩu.");

        login.logout();
        login.open().loginAs(username, OLD_PASSWORD);
        assertEquals(login.currentPath(), "/auth/login");
        assertEquals(login.errorMessage(), "Tên đăng nhập hoặc mật khẩu không đúng.");

        login.loginAs(username, NEW_PASSWORD);
        assertEquals(login.currentPath(), "/home/index");
        assertTrue(login.successMessage().contains("Xin chào " + newFullname));
    }

    @Test(groups = {"smoke"}, priority = 3, dependsOnMethods = "changePassword",
            description = "UI-16: Đặt lịch bằng form nhanh -> sang danh sách, lịch mới được tô nổi bật, trạng thái Mới")
    public void bookQuick() {
        String date = LocalDate.now().plusDays(30).toString();
        BookingFormPage form = new BookingFormPage(driver, baseUrl).open();
        form.book(newFullname, newEmail, PHONE, 1, 1, date, 1, "Đặt bằng form nhanh (Selenium)");

        assertEquals(bookings.currentPath(), "/booking/list");
        assertTrue(bookings.successMessage().startsWith("Đặt lịch thành công"));
        quickBookingId = bookings.bookingIdFromMessage();
        assertTrue(bookings.hasHighlightedRow(), "Lịch vừa đặt phải được tô nổi bật");
        assertTrue(bookings.highlightedRowText().contains("#" + quickBookingId));

        bookings.openDetail(quickBookingId);
        assertEquals(bookings.statusText(), "Mới");
    }

    @Test(groups = {"regression"}, priority = 4, dependsOnMethods = "changePassword",
            description = "UI-17: Thêm gói vào giỏ, chọn chuyên viên/ngày/giờ, checkout -> lịch mới ở trạng thái Mới")
    public void bookFromCart() {
        new ConsultationListPage(driver, baseUrl).open().addToCart(1);

        CartPage cart = new CartPage(driver, baseUrl);
        cart.chooseFirstConsultant(0);
        cart.chooseTimeSlot(0, 2);
        cart.setDate(0, LocalDate.now().plusDays(31).toString());
        cart.continueToCheckout();
        assertEquals(cart.currentPath(), "/booking/checkout");

        new CheckoutPage(driver, baseUrl).confirm(PHONE, "Đặt qua giỏ (Selenium)");

        assertTrue(bookings.currentPath().startsWith("/booking/detail/"));
        assertTrue(bookings.successMessage().startsWith("Đặt lịch thành công! Mã lịch của bạn là #"));
        assertEquals(bookings.statusText(), "Mới");
    }

    @Test(groups = {"smoke"}, priority = 5, dependsOnMethods = "bookQuick",
            description = "UI-18: Hủy lịch đã đặt -> thông báo, trạng thái Đã hủy, không còn nút Hủy lịch")
    public void cancelBooking() {
        bookings.openDetail(quickBookingId);
        assertTrue(bookings.hasCancelButton(), "Lịch mới đặt (ngày +30) phải hủy được");
        bookings.cancel();

        assertEquals(bookings.successMessage(), "Đã hủy lịch đặt.");
        assertEquals(bookings.statusText(), "Đã hủy");
        assertFalse(bookings.hasCancelButton());
    }

    /** Dọn dữ liệu: xóa lịch của tài khoản test (kéo theo chi tiết), rồi xóa tài khoản. */
    @AfterClass(alwaysRun = true)
    public void cleanUp() {
        bookingRepository.deleteAll(bookingRepository.findByAccount_UsernameOrderByBookingDateDescIdDesc(username));
        accountRepository.findById(username).ifPresent(accountRepository::delete);
    }
}
