package poly.edu.selenium.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

/** Trang xác nhận đặt lịch từ giỏ /booking/checkout. Họ tên và email được điền sẵn từ tài khoản. */
public class CheckoutPage extends BasePage {

    private static final By SUBMIT = By.cssSelector("form.form-card button[type=submit]");

    public CheckoutPage(WebDriver driver, String baseUrl) {
        super(driver, baseUrl);
    }

    public void confirm(String phone, String note) {
        type(By.name("phone"), phone);
        type(By.name("note"), note);
        clickAndWaitForNewPage(driver.findElement(SUBMIT));
    }
}
