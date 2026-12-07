package poly.edu.selenium.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.Select;

/** Lịch tư vấn được phân công /consultant/schedule: bộ lọc phạm vi (sắp tới / tất cả) và bảng buổi tư vấn. */
public class SchedulePage extends BasePage {

    private static final By ROWS = By.cssSelector("table.table tbody tr");
    private static final By PAST_ROWS = By.cssSelector("table.table tbody tr.row-past");
    private static final By FILTER_BUTTON = By.cssSelector("form.toolbar button[type=submit]");
    private static final By TITLE = By.cssSelector(".page-header h1");
    private static final By SUBTITLE = By.cssSelector(".page-header p");
    private static final By DETAIL_LINK = By.cssSelector("table.table tbody tr a.text-link");

    public SchedulePage(WebDriver driver, String baseUrl) {
        super(driver, baseUrl);
    }

    public SchedulePage open() {
        open("/consultant/schedule");
        return this;
    }

    public String title() {
        return driver.findElement(TITLE).getText();
    }

    /** Dòng phụ đề, ví dụ "Có 2 buổi tư vấn." */
    public String subtitle() {
        return driver.findElement(SUBTITLE).getText();
    }

    public int rowCount() {
        return driver.findElements(ROWS).size();
    }

    /** Số buổi đã qua (dòng bị làm mờ bằng class row-past). */
    public int pastRowCount() {
        return driver.findElements(PAST_ROWS).size();
    }

    /** Chọn phạm vi "upcoming" hoặc "all" rồi bấm Lọc, chờ trang tải lại. */
    public void filterScope(String scope) {
        new Select(driver.findElement(By.name("scope"))).selectByValue(scope);
        clickAndWaitForNewPage(driver.findElement(FILTER_BUTTON));
    }

    public String selectedScope() {
        return new Select(driver.findElement(By.name("scope"))).getFirstSelectedOption().getAttribute("value");
    }

    /** Bấm "Chi tiết" ở dòng đầu tiên, chờ sang trang chi tiết lịch đặt. */
    public void openFirstDetail() {
        WebElement link = driver.findElements(DETAIL_LINK).get(0);
        clickAndWaitForNewPage(link);
    }
}
