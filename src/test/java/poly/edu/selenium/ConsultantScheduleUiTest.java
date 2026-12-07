package poly.edu.selenium;

import org.springframework.beans.factory.annotation.Autowired;
import org.testng.annotations.AfterClass;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;
import poly.edu.entity.Account;
import poly.edu.repository.AccountRepository;
import poly.edu.selenium.pages.LoginPage;
import poly.edu.selenium.pages.ProfilePage;
import poly.edu.selenium.pages.SchedulePage;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertTrue;

/**
 * Y4 – Vai trò CONSULTANT (chuyên viên, tài khoản mẫu "tuan"): xem lịch tư vấn được phân công và sửa hồ sơ.
 * Chuyên viên không có CRUD thật: chỉ ĐỌC lịch (lọc theo phạm vi) và SỬA hồ sơ của chính mình.
 * "tuan" là tài khoản mẫu dùng chung nên hồ sơ được trả về như cũ ở cuối UI-20 và trong @AfterClass.
 */
public class ConsultantScheduleUiTest extends BaseUiTest {

    private static final String USERNAME = "tuan";
    private static final String PASSWORD = "123456";

    @Autowired AccountRepository accountRepository;

    private String originalFullname;
    private String originalEmail;

    @BeforeClass(alwaysRun = true, dependsOnMethods = "openBrowser")
    public void loginAsConsultant() {
        Account tuan = accountRepository.findById(USERNAME).orElseThrow();
        originalFullname = tuan.getFullname();
        originalEmail = tuan.getEmail();
        new LoginPage(driver, baseUrl).open().loginAs(USERNAME, PASSWORD);
    }

    @Test(groups = {"smoke"}, priority = 1,
            description = "UI-19: Chuyên viên xem lịch được phân công -> mặc định 'Từ hôm nay trở đi', lọc 'Tất cả' có thêm buổi đã qua, mở chi tiết")
    public void viewSchedule() {
        SchedulePage page = new SchedulePage(driver, baseUrl).open();

        assertEquals(page.title(), "Lịch tư vấn được phân công");
        assertEquals(page.selectedScope(), "upcoming");
        int upcoming = page.rowCount();
        assertTrue(upcoming > 0, "tuan có buổi tư vấn sắp tới trong dữ liệu mẫu");
        assertEquals(page.pastRowCount(), 0, "Phạm vi 'sắp tới' không có buổi đã qua");
        assertEquals(page.subtitle(), "Có " + upcoming + " buổi tư vấn.");

        page.filterScope("all");

        assertEquals(page.selectedScope(), "all", "Bộ lọc giữ nguyên lựa chọn sau khi tải lại");
        assertTrue(page.rowCount() > upcoming, "'Tất cả' phải nhiều hơn 'sắp tới'");
        assertTrue(page.pastRowCount() > 0, "'Tất cả' có buổi đã qua (dòng bị làm mờ)");
        assertEquals(page.subtitle(), "Có " + page.rowCount() + " buổi tư vấn.");

        page.openFirstDetail();

        assertTrue(page.currentPath().startsWith("/booking/detail/"), "Mở được chi tiết lịch đặt từ bảng lịch");
    }

    @Test(groups = {"regression"}, priority = 2,
            description = "UI-20: Chuyên viên sửa hồ sơ (họ tên, email) -> lưu đúng, rồi trả về như cũ")
    public void updateProfile() {
        String newName = originalFullname + " (Selenium)";
        String newEmail = "selenium." + originalEmail;

        ProfilePage profile = new ProfilePage(driver, baseUrl).open();
        profile.update(newName, newEmail);

        assertEquals(profile.successMessage(), "Đã cập nhật hồ sơ.");
        assertEquals(profile.fullnameValue(), newName);
        assertEquals(profile.emailValue(), newEmail);
        assertEquals(profile.loggedInName(), newName, "Header phải hiện họ tên mới");

        profile.update(originalFullname, originalEmail);

        assertEquals(profile.successMessage(), "Đã cập nhật hồ sơ.");
        assertEquals(profile.fullnameValue(), originalFullname);
        assertFalse(profile.loggedInName().contains("Selenium"), "Hồ sơ đã trả về như cũ");
    }

    /** Phòng khi UI-20 lỗi giữa chừng: trả hồ sơ "tuan" về như ban đầu để không ảnh hưởng test khác. */
    @AfterClass(alwaysRun = true)
    public void restoreProfile() {
        accountRepository.findById(USERNAME).ifPresent(a -> {
            a.setFullname(originalFullname);
            a.setEmail(originalEmail);
            accountRepository.save(a);
        });
    }
}
