package poly.edu.selenium.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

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

    /*
     * Review Y6 – quyết định #2: tìm nút theo đường dẫn (href / action) thay vì theo chữ "Sửa" / "Xóa",
     * để kịch bản không hỏng khi đổi ngôn ngữ giao diện (?lang=en -> "Edit" / "Delete").
     */
    private static By editLink(String id) {
        return By.cssSelector("a[href$='/admin/category/edit/" + id + "']");
    }

    private static By deleteButton(String id) {
        return By.cssSelector("form[action$='/admin/category/delete/" + id + "'] button[type=submit]");
    }

    public void create(String id, String name) {
        type(ID, id);
        type(NAME, name);
        clickAndWaitForNewPage(driver.findElement(SUBMIT));
    }

    public boolean hasRow(String id) {
        return !driver.findElements(row(id)).isEmpty();
    }

    public String nameOf(String id) {
        return driver.findElement(row(id)).findElement(By.xpath("td[2]")).getText();
    }

    /** Bấm "Sửa" ở dòng của loại -> form chuyển sang chế độ sửa. */
    public void openEdit(String id) {
        clickAndWaitForNewPage(driver.findElement(editLink(id)));
    }

    /** Đang ở chế độ sửa: đổi tên rồi lưu. */
    public void rename(String newName) {
        type(NAME, newName);
        clickAndWaitForNewPage(driver.findElement(SUBMIT));
    }

    public boolean idIsReadOnly() {
        return driver.findElement(ID).getAttribute("readonly") != null;
    }

    /** Bấm Xóa, đồng ý hộp thoại xác nhận của trình duyệt, chờ trang tải lại. */
    public void delete(String id) {
        clickConfirmAndWaitForNewPage(driver.findElement(deleteButton(id)));
    }

    public List<WebElement> rows() {
        return driver.findElements(By.xpath("//table//tr[td]"));
    }
}
