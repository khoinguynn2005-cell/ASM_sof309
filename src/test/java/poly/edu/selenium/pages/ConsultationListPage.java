package poly.edu.selenium.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

import java.util.List;

/** Trang danh sách gói tư vấn /consultation/list: chỉ dùng phần "thêm vào giỏ" trên thẻ gói. */
public class ConsultationListPage extends BasePage {

    /** Nút "+" thêm vào giỏ trên thẻ gói (chỉ hiện với gói đang mở, khách / student). */
    private static final By ADD_TO_CART = By.cssSelector("a.button-cart");

    public ConsultationListPage(WebDriver driver, String baseUrl) {
        super(driver, baseUrl);
    }

    public ConsultationListPage open() {
        open("/consultation/list");
        return this;
    }

    /**
     * Bấm nút thêm vào giỏ của thẻ gói thứ index (0 = thẻ đầu có nút), chờ chuyển sang trang giỏ.
     * Trả về tên gói để test đối chiếu với thông báo và dòng trong giỏ.
     */
    public String addToCart(int index) {
        List<WebElement> buttons = driver.findElements(ADD_TO_CART);
        WebElement button = buttons.get(index);
        String name = button.findElement(By.xpath("./ancestor::article[contains(@class,'package-card')]//h3"))
                .getText();
        clickAndWaitForNewPage(button);
        return name;
    }
}
