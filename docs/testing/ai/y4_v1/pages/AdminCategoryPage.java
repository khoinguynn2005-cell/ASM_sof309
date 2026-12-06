package poly.edu.selenium.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;

import java.util.List;

/** Trang quản trị Loại tư vấn /admin/category/index: form thêm/sửa + bảng danh sách. */
public class AdminCategoryPage extends BasePage {

    private static final By ID = By.name("id");
    private static final By NAME = By.name("name");
    private static final By SUBMIT = By.cssSelector("form.form-card button[type=submit]");

    public AdminCategoryPage(WebDriver driver, String baseUrl) {
        super(driver, baseUrl);
    }

    public AdminCategoryPage open() {
        open("/admin/category/index");
        return this;
    }

    private static By row(String id) {
        return By.xpath("//table//tr[td[1][normalize-space()='" + id + "']]");
    }

    public void create(String id, String name) {
        type(ID, id);
        type(NAME, name);
        driver.findElement(SUBMIT).click();
    }

    public boolean hasRow(String id) {
        return !driver.findElements(row(id)).isEmpty();
    }

    public String nameOf(String id) {
        return driver.findElement(row(id)).findElement(By.xpath("td[2]")).getText();
    }

    public void edit(String id, String newName) {
        driver.findElement(row(id)).findElement(By.linkText("Sửa")).click();
        type(NAME, newName);
        driver.findElement(SUBMIT).click();
    }

    public boolean idIsReadOnly() {
        return driver.findElement(ID).getAttribute("readonly") != null;
    }

    /** Bấm Xóa rồi đồng ý hộp thoại xác nhận của trình duyệt. */
    public void delete(String id) {
        driver.findElement(row(id)).findElement(By.cssSelector("button.danger")).click();
        wait.until(ExpectedConditions.alertIsPresent()).accept();
    }

    public List<WebElement> rows() {
        return driver.findElements(By.xpath("//table//tr[td]"));
    }
}
