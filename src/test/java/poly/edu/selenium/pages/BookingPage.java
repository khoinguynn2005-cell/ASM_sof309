package poly.edu.selenium.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Danh sách lịch đặt /booking/list và chi tiết /booking/detail/{id} của người đang đăng nhập. */
public class BookingPage extends BasePage {

    private static final By HIGHLIGHT_ROW = By.cssSelector("tr.row-highlight");
    private static final By STATUS_BADGE = By.cssSelector("h1 .badge");
    private static final By CANCEL_BUTTON = By.cssSelector("form[action*='/booking/cancel/'] button[type=submit]");

    public BookingPage(WebDriver driver, String baseUrl) {
        super(driver, baseUrl);
    }

    public BookingPage openDetail(long id) {
        open("/booking/detail/" + id);
        return this;
    }

    /** Mã lịch vừa đặt, lấy từ thông báo "... Mã lịch của bạn là #12 ..." (hoặc "#12."). */
    public long bookingIdFromMessage() {
        Matcher m = Pattern.compile("#(\\d+)").matcher(successMessage());
        if (!m.find()) {
            throw new AssertionError("Thông báo không có mã lịch: " + successMessage());
        }
        return Long.parseLong(m.group(1));
    }

    /** Lịch vừa đặt được tô nổi bật trong danh sách. */
    public boolean hasHighlightedRow() {
        return !driver.findElements(HIGHLIGHT_ROW).isEmpty();
    }

    public String highlightedRowText() {
        return driver.findElement(HIGHLIGHT_ROW).getText();
    }

    public String statusText() {
        return driver.findElement(STATUS_BADGE).getText();
    }

    public boolean hasCancelButton() {
        return !driver.findElements(CANCEL_BUTTON).isEmpty();
    }

    /** Bấm "Hủy lịch", đồng ý hộp thoại xác nhận, chờ trang chi tiết tải lại. */
    public void cancel() {
        clickConfirmAndWaitForNewPage(driver.findElement(CANCEL_BUTTON));
    }
}
