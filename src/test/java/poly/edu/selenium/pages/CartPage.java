package poly.edu.selenium.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.Select;

import java.util.List;

/**
 * Giỏ đặt lịch /cart/index. Một form bao cả bảng; mỗi dòng có các ô items[i].consultantId / preferredDate /
 * preferredTime, các nút gửi tới URL khác nhau bằng formaction (xem chú thích đầu cart/index.html).
 */
public class CartPage extends BasePage {

    private static final By ROWS = By.cssSelector("table.cart-table tbody tr");
    /** "Tiếp tục đặt lịch": lưu giỏ rồi sang /booking/checkout (formaction có next=checkout). */
    private static final By CHECKOUT = By.cssSelector("button[formaction*='next=checkout']");

    public CartPage(WebDriver driver, String baseUrl) {
        super(driver, baseUrl);
    }

    public CartPage open() {
        open("/cart/index");
        return this;
    }

    public int rowCount() {
        return driver.findElements(ROWS).size();
    }

    /** Tên các gói trong giỏ theo thứ tự dòng. */
    public List<String> packageNames() {
        return driver.findElements(ROWS).stream()
                .map(r -> r.findElement(By.cssSelector(".cart-package a")).getText())
                .toList();
    }

    private WebElement field(int row, String name) {
        return driver.findElement(By.name("items[" + row + "]." + name));
    }

    /** Chọn chuyên viên đầu tiên (bỏ dòng "-- Chọn --") ở dòng row. */
    public void chooseFirstConsultant(int row) {
        new Select(field(row, "consultantId")).selectByIndex(1);
    }

    /** Chọn khung giờ thứ slotIndex (1 = khung giờ đầu tiên, bỏ dòng "-- Chọn --") ở dòng row. */
    public void chooseTimeSlot(int row, int slotIndex) {
        new Select(field(row, "preferredTime")).selectByIndex(slotIndex);
    }

    /**
     * Đặt ngày cho ô type=date bằng JS (yyyy-MM-dd). Không dùng sendKeys vì định dạng gõ vào ô date
     * phụ thuộc ngôn ngữ của Chrome (dd/MM/yyyy hay MM/dd/yyyy) -> dễ sai theo từng máy.
     */
    public void setDate(int row, String isoDate) {
        ((JavascriptExecutor) driver).executeScript(
                "arguments[0].value = arguments[1];", field(row, "preferredDate"), isoDate);
    }

    /** Lưu giỏ rồi sang trang xác nhận đặt lịch. */
    public void continueToCheckout() {
        clickAndWaitForNewPage(driver.findElement(CHECKOUT));
    }
}
