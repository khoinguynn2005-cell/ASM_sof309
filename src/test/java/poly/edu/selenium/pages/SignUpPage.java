package poly.edu.selenium.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

/** Trang /account/sign-up. */
public class SignUpPage extends BasePage {

    private static final By SUBMIT = By.cssSelector("form.auth-card button[type=submit]");

    public SignUpPage(WebDriver driver, String baseUrl) {
        super(driver, baseUrl);
    }

    public SignUpPage open() {
        open("/account/sign-up");
        return this;
    }

    public void signUp(String username, String fullname, String email, String password, String confirmPassword) {
        type(By.name("username"), username);
        type(By.name("fullname"), fullname);
        type(By.name("email"), email);
        type(By.name("password"), password);
        type(By.name("confirmPassword"), confirmPassword);
        clickAndWaitForNewPage(driver.findElement(SUBMIT));
    }
}
