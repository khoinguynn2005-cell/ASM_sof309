package poly.edu.selenium.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

/** Trang đổi mật khẩu /account/change-password. */
public class ChangePasswordPage extends BasePage {

    private static final By SUBMIT = By.cssSelector("form.auth-card button[type=submit]");

    public ChangePasswordPage(WebDriver driver, String baseUrl) {
        super(driver, baseUrl);
    }

    public ChangePasswordPage open() {
        open("/account/change-password");
        return this;
    }

    public void change(String currentPassword, String newPassword, String confirmPassword) {
        type(By.name("currentPassword"), currentPassword);
        type(By.name("newPassword"), newPassword);
        type(By.name("confirmPassword"), confirmPassword);
        clickAndWaitForNewPage(driver.findElement(SUBMIT));
    }
}
