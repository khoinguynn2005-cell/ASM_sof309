package poly.edu.selenium.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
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

    /**
     * Bấm nút gửi form rồi CHỜ trang mới tải xong (trang cũ bị thay thế -> thẻ html cũ "stale").
     * Review Y6 – quyết định #1: bản v1 kiểm tra URL ngay sau click, dễ chập chờn trên CI chậm.
     */
    protected void clickAndWaitForNewPage(WebElement button) {
        WebElement oldPage = driver.findElement(By.tagName("html"));
        scrollToCenterAndClick(button);
        wait.until(ExpectedConditions.stalenessOf(oldPage));
        waitForPageLoaded();
    }

    /**
     * Trang cũ "stale" mới chỉ là trang mới BẮT ĐẦU tải. Chờ thêm readyState = complete, tránh lỗi ngẫu nhiên
     * "Node with given id does not belong to the document" khi đọc URL / phần tử lúc trang đang thay (UI-05, 07/12/2026).
     */
    protected void waitForPageLoaded() {
        wait.until(d -> "complete".equals(((JavascriptExecutor) d).executeScript("return document.readyState")));
    }

    /** Như trên nhưng có hộp thoại confirm() của trình duyệt cần bấm OK trước. */
    protected void clickConfirmAndWaitForNewPage(WebElement button) {
        WebElement oldPage = driver.findElement(By.tagName("html"));
        scrollToCenterAndClick(button);
        wait.until(ExpectedConditions.alertIsPresent()).accept();
        wait.until(ExpectedConditions.stalenessOf(oldPage));
        waitForPageLoaded();
    }

    /**
     * Cuộn nút ra GIỮA màn hình rồi mới bấm. Khi hiện Chrome thật, cửa sổ bị co theo màn hình laptop
     * nên nút ở cuối form có thể nằm ngoài vùng nhìn thấy -> ElementClickInterceptedException.
     * Dùng behavior 'instant' vì CSS của site bật scroll-behavior: smooth (cuộn chưa xong đã bấm).
     */
    protected void scrollToCenterAndClick(WebElement button) {
        ((JavascriptExecutor) driver).executeScript(
                "arguments[0].scrollIntoView({block: 'center', behavior: 'instant'});", button);
        wait.until(ExpectedConditions.elementToBeClickable(button)).click();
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
