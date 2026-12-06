package poly.edu.selenium.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

/** Trang /auth/login. */
public class LoginPage extends BasePage {

    private static final By USERNAME = By.name("username");
    private static final By PASSWORD = By.name("password");
    private static final By SUBMIT = By.cssSelector("form.auth-card button[type=submit]");

    public LoginPage(WebDriver driver, String baseUrl) {
        super(driver, baseUrl);
    }

    public LoginPage open() {
        open("/auth/login");
        return this;
    }

    public void loginAs(String username, String password) {
        type(USERNAME, username);
        type(PASSWORD, password);
        clickAndWaitForNewPage(driver.findElement(SUBMIT));
    }

    public String usernameValue() {
        return driver.findElement(USERNAME).getAttribute("value");
    }

    public void logout() {
        open("/auth/logout");
    }
}
