package poly.edu.selenium.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.net.URI;
import java.time.Duration;
import java.util.List;

/**
 * Page Object nền: phần dùng chung của mọi trang (thông báo flash, lỗi dưới ô nhập, header).
 * Test KHÔNG dùng driver.findElement trực tiếp mà gọi qua Page Object -> khi giao diện đổi chỉ sửa 1 chỗ.
 */
public abstract class BasePage {

    protected final WebDriver driver;
    protected final WebDriverWait wait;
    protected final String baseUrl;

    protected BasePage(WebDriver driver, String baseUrl) {
        this.driver = driver;
        this.baseUrl = baseUrl;
        this.wait = new WebDriverWait(driver, Duration.ofSeconds(10));
    }

    protected void open(String path) {
        driver.get(baseUrl + path);
    }

    protected void type(By locator, String text) {
        WebElement input = wait.until(ExpectedConditions.visibilityOfElementLocated(locator));
        input.clear();
        input.sendKeys(text);
    }

    /** Đường dẫn hiện tại (không gồm host, cổng). */
    public String currentPath() {
        return URI.create(driver.getCurrentUrl()).getPath();
    }

    public String currentQuery() {
        return URI.create(driver.getCurrentUrl()).getQuery();
    }

    public String successMessage() {
        return wait.until(ExpectedConditions.visibilityOfElementLocated(By.cssSelector(".alert-success"))).getText();
    }

    public String errorMessage() {
        return wait.until(ExpectedConditions.visibilityOfElementLocated(By.cssSelector(".alert-error"))).getText();
    }

    /** Lỗi hiện dưới ô nhập có name = field. */
    public String fieldError(String field) {
        By locator = By.xpath("//input[@name='" + field + "']/following-sibling::span[contains(@class,'field-error')]");
        return wait.until(ExpectedConditions.visibilityOfElementLocated(locator)).getText();
    }

    /** Họ tên người đang đăng nhập trên header (rỗng nếu chưa đăng nhập). */
    public String loggedInName() {
        List<WebElement> names = driver.findElements(By.cssSelector(".profile-name"));
        return names.isEmpty() ? "" : names.get(0).getAttribute("textContent").trim();
    }
}
