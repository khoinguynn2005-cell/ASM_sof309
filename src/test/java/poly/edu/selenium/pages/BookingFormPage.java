package poly.edu.selenium.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.Select;

/** Trang đặt lịch nhanh /booking/form (một gói, không qua giỏ). */
public class BookingFormPage extends BasePage {

    private static final By SUBMIT = By.cssSelector("form.form-card button[type=submit]");

    public BookingFormPage(WebDriver driver, String baseUrl) {
        super(driver, baseUrl);
    }

    public BookingFormPage open() {
        open("/booking/form");
        return this;
    }

    /**
     * Điền form và gửi. packageIndex / consultantIndex / slotIndex tính từ 1 (bỏ dòng "-- Chọn --").
     * Ngày đặt bằng JS (yyyy-MM-dd) vì định dạng gõ vào ô date phụ thuộc ngôn ngữ Chrome.
     */
    public void book(String fullName, String email, String phone,
                     int packageIndex, int consultantIndex, String isoDate, int slotIndex, String note) {
        type(By.name("fullName"), fullName);
        type(By.name("email"), email);
        type(By.name("phone"), phone);
        new Select(driver.findElement(By.name("consultationPackageId"))).selectByIndex(packageIndex);
        // site.js tự chọn chuyên viên phụ trách khi đổi gói; chọn lại theo ý test để dữ liệu ổn định
        new Select(driver.findElement(By.name("consultantId"))).selectByIndex(consultantIndex);
        ((JavascriptExecutor) driver).executeScript(
                "arguments[0].value = arguments[1];", driver.findElement(By.name("preferredDate")), isoDate);
        new Select(driver.findElement(By.name("preferredTime"))).selectByIndex(slotIndex);
        type(By.name("note"), note);
        clickAndWaitForNewPage(driver.findElement(SUBMIT));
    }

    /** Tên đầy đủ của gói đang chọn ("Tên gói · giá"). */
    public String selectedPackage() {
        return new Select(driver.findElement(By.name("consultationPackageId"))).getFirstSelectedOption().getText();
    }
}
