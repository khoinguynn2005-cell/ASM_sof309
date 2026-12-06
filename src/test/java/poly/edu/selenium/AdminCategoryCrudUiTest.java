package poly.edu.selenium;

import org.springframework.beans.factory.annotation.Autowired;
import org.testng.annotations.AfterClass;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;
import poly.edu.repository.ConsultationCategoryRepository;
import poly.edu.selenium.pages.AdminCategoryPage;
import poly.edu.selenium.pages.LoginPage;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertTrue;

/** Y4 – Kịch bản giao diện CRUD trên trang quản trị Loại tư vấn (đăng nhập admin). */
public class AdminCategoryCrudUiTest extends BaseUiTest {

    private static final String ID = "UI_CAT";
    private static final String NAME = "Loại UI Selenium";
    private static final String NEW_NAME = "Loại UI đã sửa";

    @Autowired ConsultationCategoryRepository categoryRepository;

    private AdminCategoryPage page;

    @BeforeClass(alwaysRun = true, dependsOnMethods = "openBrowser")
    public void loginAsAdmin() {
        categoryRepository.findById(ID).ifPresent(categoryRepository::delete);   // lần chạy trước lỗi giữa chừng
        new LoginPage(driver, baseUrl).open().loginAs("admin", "123456");
        page = new AdminCategoryPage(driver, baseUrl);
    }

    @Test(groups = {"smoke"}, priority = 1, description = "UI-06: Thêm loại tư vấn (mã chữ thường) -> hiện trong bảng với mã in hoa")
    public void create() {
        page.open().create("ui_cat", NAME);

        assertTrue(page.successMessage().contains(NAME));
        assertTrue(page.hasRow(ID));
        assertEquals(page.nameOf(ID), NAME);
    }

    @Test(groups = {"regression"}, priority = 2, description = "UI-07: Thêm trùng mã -> lỗi dưới ô Mã loại")
    public void createDuplicate() {
        page.open().create(ID, "Tên khác");

        assertEquals(page.fieldError("id"), "Mã loại đã tồn tại");
    }

    @Test(groups = {"regression"}, priority = 3, description = "UI-08: Sửa tên loại -> bảng cập nhật, mã không đổi được")
    public void update() {
        page.open().openEdit(ID);
        assertTrue(page.idIsReadOnly(), "Ở chế độ sửa, ô Mã loại phải chỉ đọc");   // v1 có mô tả nhưng thiếu kiểm tra này
        page.rename(NEW_NAME);

        assertTrue(page.successMessage().contains(NEW_NAME));
        assertEquals(page.nameOf(ID), NEW_NAME);
    }

    @Test(groups = {"regression"}, priority = 4, description = "UI-09: Xóa loại còn gói (SKILL) -> báo không xóa được")
    public void deleteInUse() {
        page.open().delete("SKILL");

        assertTrue(page.errorMessage().startsWith("Không xóa được"));
        assertTrue(page.hasRow("SKILL"));
    }

    // Review Y6 – quyết định #3: phụ thuộc UI-06; nếu thêm thất bại thì UI-10 báo Skipped (không Fail khó hiểu)
    @Test(groups = {"smoke"}, priority = 5, dependsOnMethods = "create",
            description = "UI-10: Xóa loại vừa tạo -> biến mất khỏi bảng")
    public void delete() {
        page.open().delete(ID);

        assertEquals(page.successMessage(), "Đã xóa.");
        assertFalse(page.hasRow(ID));
    }

    @AfterClass(alwaysRun = true)
    public void cleanUp() {
        categoryRepository.findById(ID).ifPresent(categoryRepository::delete);
    }
}
