package poly.edu.selenium;

import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;
import poly.edu.selenium.pages.CartPage;
import poly.edu.selenium.pages.ConsultationListPage;

import java.time.LocalDate;
import java.util.List;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertTrue;

/**
 * Y4 – Vai trò KHÁCH (chưa đăng nhập): CRUD trên giỏ đặt lịch.
 * Giỏ chỉ nằm trong session của trình duyệt (CartService @SessionScope), không ghi database,
 * nên lớp này không cần dọn dữ liệu: mỗi lớp mở Chrome mới -> giỏ bắt đầu trống.
 */
public class GuestCartCrudUiTest extends BaseUiTest {

    private ConsultationListPage list;
    private CartPage cart;

    private String firstPackage;
    private String secondPackage;

    @BeforeClass(alwaysRun = true, dependsOnMethods = "openBrowser")
    public void prepare() {
        list = new ConsultationListPage(driver, baseUrl);
        cart = new CartPage(driver, baseUrl);
    }

    @Test(groups = {"smoke"}, priority = 1,
            description = "UI-11: Khách thêm 2 gói vào giỏ -> thông báo, giỏ có đủ 2 dòng")
    public void addToCart() {
        firstPackage = list.open().addToCart(0);
        assertTrue(cart.successMessage().contains(firstPackage), "Thông báo phải nêu tên gói vừa thêm");
        assertEquals(cart.rowCount(), 1);

        secondPackage = list.open().addToCart(1);
        assertTrue(cart.successMessage().contains(secondPackage));
        assertEquals(cart.packageNames(), List.of(firstPackage, secondPackage));
    }

    @Test(groups = {"regression"}, priority = 2, dependsOnMethods = "addToCart",
            description = "UI-12: Chọn chuyên viên, ngày, khung giờ cho gói đầu -> Cập nhật giỏ lưu lại đúng")
    public void updateCart() {
        cart.open();
        String consultant = cart.chooseFirstConsultant(0);
        String slot = cart.chooseFirstTimeSlot(0);
        String date = LocalDate.now().plusDays(2).toString();
        cart.setDate(0, date);
        cart.update();

        assertEquals(cart.successMessage(), "Đã cập nhật giỏ đặt lịch.");
        assertEquals(cart.selectedConsultant(0), consultant);
        assertEquals(cart.selectedTimeSlot(0), slot);
        assertEquals(cart.dateOf(0), date);
        assertEquals(cart.rowCount(), 2, "Cập nhật không làm mất gói nào");
    }

    @Test(groups = {"smoke"}, priority = 3, dependsOnMethods = "addToCart",
            description = "UI-13: Bỏ 1 gói rồi xóa cả giỏ -> giỏ còn 1 dòng, sau đó trống")
    public void removeAndClear() {
        cart.open().removeRow(0);

        assertEquals(cart.successMessage(), "Đã bỏ gói khỏi giỏ.");
        assertEquals(cart.rowCount(), 1);
        assertFalse(cart.packageNames().contains(firstPackage), "Gói đã bỏ không còn trong giỏ");

        cart.clear();

        assertEquals(cart.successMessage(), "Đã xóa giỏ đặt lịch.");
        assertTrue(cart.isEmpty());
        assertEquals(cart.rowCount(), 0);
    }
}
