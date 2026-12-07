package poly.edu.selenium.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.Select;

import java.util.List;

/**
 * Giỏ đặt lịch /cart/index. Một form bao cả bảng; mỗi dòng có các ô items[i].consultantId / preferredDate /
 * preferredTime, các nút gửi tới URL khác nhau bằng formaction (xem chú thích đầu cart/index.html).
 */
public class CartPage extends BasePage {

    private static final By ROWS = By.cssSelector("table.cart-table tbody tr");
    private static final By EMPTY_STATE = By.cssSelector(".empty-state");
    /** "Cập nhật giỏ": nút gửi KHÔNG có formaction (các nút còn lại đều có). */
    private static final By UPDATE = By.xpath("//form//button[@type='submit' and not(@formaction) and contains(@class,'button-outline')]");
    private static final By CLEAR = By.cssSelector("button[formaction$='/cart/clear']");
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

    public boolean isEmpty() {
        return !driver.findElements(EMPTY_STATE).isEmpty();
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

    /** Chọn chuyên viên đầu tiên (bỏ dòng "-- Chọn --") ở dòng row; trả về tên chuyên viên vừa chọn. */
    public String chooseFirstConsultant(int row) {
        Select select = new Select(field(row, "consultantId"));
        select.selectByIndex(1);
        return select.getFirstSelectedOption().getText();
    }

    /** Chọn khung giờ đầu tiên (bỏ dòng "-- Chọn --") ở dòng row; trả về khung giờ vừa chọn. */
    public String chooseFirstTimeSlot(int row) {
        return chooseTimeSlot(row, 1);
    }

    /** Chọn khung giờ thứ slotIndex (1 = khung giờ đầu tiên, bỏ dòng "-- Chọn --") ở dòng row. */
    public String chooseTimeSlot(int row, int slotIndex) {
        Select select = new Select(field(row, "preferredTime"));
        select.selectByIndex(slotIndex);
        return select.getFirstSelectedOption().getText();
    }

    /**
     * Đặt ngày cho ô type=date bằng JS (yyyy-MM-dd). Không dùng sendKeys vì định dạng gõ vào ô date
     * phụ thuộc ngôn ngữ của Chrome (dd/MM/yyyy hay MM/dd/yyyy) -> dễ sai theo từng máy.
     */
    public void setDate(int row, String isoDate) {
        ((JavascriptExecutor) driver).executeScript(
                "arguments[0].value = arguments[1];", field(row, "preferredDate"), isoDate);
    }

    public String selectedConsultant(int row) {
        return new Select(field(row, "consultantId")).getFirstSelectedOption().getText();
    }

    public String selectedTimeSlot(int row) {
        return new Select(field(row, "preferredTime")).getFirstSelectedOption().getText();
    }

    public String dateOf(int row) {
        return field(row, "preferredDate").getAttribute("value");
    }

    public void update() {
        clickAndWaitForNewPage(driver.findElement(UPDATE));
    }

    /** Lưu giỏ rồi sang trang xác nhận đặt lịch. */
    public void continueToCheckout() {
        clickAndWaitForNewPage(driver.findElement(CHECKOUT));
    }

    /** Bấm "Bỏ" ở dòng row (không có hộp thoại xác nhận). */
    public void removeRow(int row) {
        WebElement button = driver.findElements(ROWS).get(row)
                .findElement(By.cssSelector("button[formaction*='/cart/remove/']"));
        clickAndWaitForNewPage(button);
    }

    /** Bấm "Xóa giỏ", đồng ý hộp thoại xác nhận, chờ trang tải lại. */
    public void clear() {
        clickConfirmAndWaitForNewPage(driver.findElement(CLEAR));
        wait.until(ExpectedConditions.visibilityOfElementLocated(EMPTY_STATE));
    }
}
