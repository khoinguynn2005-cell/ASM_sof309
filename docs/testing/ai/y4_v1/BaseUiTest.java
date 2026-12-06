package poly.edu.selenium;

import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.testng.AbstractTestNGSpringContextTests;
import org.testng.annotations.AfterClass;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Listeners;

/**
 * Lớp nền cho kịch bản Selenium (Y4): TestNG + Spring Boot chạy server thật ở cổng ngẫu nhiên.
 * - Mỗi lớp test mở 1 trình duyệt Chrome (mặc định headless; -Dheadless=false để xem).
 * - Selenium Manager (có sẵn trong Selenium 4) tự tải chromedriver khớp phiên bản Chrome.
 * - Dữ liệu tạo qua giao diện KHÔNG tự rollback -> mỗi lớp tự dọn trong @AfterClass.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestPropertySource(properties = "app.upload.dir=target/test-uploads")
@Listeners(ExtentReportListener.class)
public abstract class BaseUiTest extends AbstractTestNGSpringContextTests {

    @LocalServerPort
    protected int port;

    protected WebDriver driver;
    protected String baseUrl;

    /** Chạy SAU khi Spring đã inject (springTestContextPrepareTestInstance) để có port. */
    @BeforeClass(alwaysRun = true, dependsOnMethods = "springTestContextPrepareTestInstance")
    public void openBrowser() {
        ChromeOptions options = new ChromeOptions();
        if (Boolean.parseBoolean(System.getProperty("headless", "true"))) {
            options.addArguments("--headless=new");
        }
        options.addArguments("--window-size=1366,900", "--no-sandbox", "--disable-dev-shm-usage");
        driver = new ChromeDriver(options);
        baseUrl = "http://localhost:" + port;
    }

    @AfterClass(alwaysRun = true)
    public void closeBrowser() {
        if (driver != null) {
            driver.quit();
        }
    }

    /** Listener dùng để chụp màn hình khi test fail. */
    public WebDriver getDriver() {
        return driver;
    }
}
