package poly.edu.selenium.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

/** Trang hồ sơ cá nhân /account/profile (sửa họ tên và email). */
public class ProfilePage extends BasePage {

    private static final By FULLNAME = By.name("fullname");
    private static final By EMAIL = By.name("email");
    private static final By SUBMIT = By.cssSelector("form.form-card button[type=submit]");

    public ProfilePage(WebDriver driver, String baseUrl) {
        super(driver, baseUrl);
    }

    public ProfilePage open() {
        open("/account/profile");
        return this;
    }

    public void update(String fullname, String email) {
        type(FULLNAME, fullname);
        type(EMAIL, email);
        clickAndWaitForNewPage(driver.findElement(SUBMIT));
    }

    public String fullnameValue() {
        return driver.findElement(FULLNAME).getAttribute("value");
    }

    public String emailValue() {
        return driver.findElement(EMAIL).getAttribute("value");
    }
}
