package poly.edu.selenium;

import org.openqa.selenium.Alert;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.events.WebDriverListener;

/**
 * Chế độ TRÌNH DIỄN (thuyết trình): làm chậm từng thao tác của trình duyệt để người xem kịp theo dõi.
 * Mặc định tự bật khi Chrome HIỆN (1500 ms) và tắt khi chạy ẩn/CI; chỉnh bằng -DslowMo=<mili giây> (0 = tắt).
 * Cách chọn tốc độ nằm ở BaseUiTest.openBrowser().
 *
 * Gắn vào WebDriver bằng EventFiringDecorator (xem BaseUiTest) nên MỌI Page Object và test đều được làm chậm
 * mà không phải sửa từng hàm:
 *   - Trước khi bấm hoặc gõ: cuộn phần tử ra giữa, viền đỏ quanh phần tử rồi dừng để người thuyết minh kịp nói.
 *   - Sau khi bấm, gõ, mở trang: dừng thêm cho người xem thấy kết quả.
 *   - Hộp thoại xác nhận (confirm): dừng trước khi bấm OK để đọc câu hỏi.
 */
public class SlowMoListener implements WebDriverListener {

    private final WebDriver rawDriver;
    private final long delayMs;

    public SlowMoListener(WebDriver rawDriver, long delayMs) {
        this.rawDriver = rawDriver;
        this.delayMs = delayMs;
    }

    private void pause(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    /** Viền đỏ quanh phần tử sắp thao tác. Lỗi (phần tử vừa biến mất...) thì bỏ qua, không làm hỏng test. */
    private void highlight(WebElement element) {
        try {
            ((JavascriptExecutor) rawDriver).executeScript(
                    "arguments[0].scrollIntoView({block: 'center', behavior: 'instant'});"
                            + "arguments[0].style.outline = '4px solid #e53935';"
                            + "arguments[0].style.outlineOffset = '2px';", element);
        } catch (RuntimeException ignored) {
            // không quan trọng với kết quả test
        }
    }

    @Override
    public void beforeClick(WebElement element) {
        highlight(element);
        pause(delayMs / 2);
    }

    @Override
    public void afterClick(WebElement element) {
        pause(delayMs);
    }

    @Override
    public void beforeSendKeys(WebElement element, CharSequence... keysToSend) {
        highlight(element);
        pause(delayMs / 2);
    }

    @Override
    public void afterSendKeys(WebElement element, CharSequence... keysToSend) {
        pause(delayMs / 2);
    }

    @Override
    public void afterGet(WebDriver driver, String url) {
        pause(delayMs);
    }

    @Override
    public void beforeAccept(Alert alert) {
        pause(delayMs);
    }
}
