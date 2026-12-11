package poly.edu.selenium;

import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.support.events.EventFiringDecorator;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.testng.AbstractTestNGSpringContextTests;
import org.testng.annotations.AfterClass;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Listeners;

import java.util.Map;

/**
 * Lớp nền cho kịch bản Selenium (Y4): TestNG + Spring Boot chạy server thật ở cổng ngẫu nhiên.
 * - Mỗi lớp test mở 1 trình duyệt Chrome (mặc định hiện Chrome; -Dheadless=true để chạy ẩn, CI dùng cách này).
 * - Selenium Manager (có sẵn trong Selenium 4) tự tải chromedriver khớp phiên bản Chrome.
 * - Dữ liệu tạo qua giao diện KHÔNG tự rollback -> mỗi lớp tự dọn trong @AfterClass.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestPropertySource(properties = "app.upload.dir=target/test-uploads")
@Listeners({ExtentReportListener.class, poly.edu.testlog.TestNgLogListener.class})
public abstract class BaseUiTest extends AbstractTestNGSpringContextTests {

    @LocalServerPort
    protected int port;

    /** Độ trễ mặc định mỗi thao tác khi hiện Chrome (không headless) và không truyền -DslowMo. */
    private static final long DEFAULT_SLOW_MO_MS = 1000;

    protected WebDriver driver;
    protected String baseUrl;

    /** Chạy SAU khi Spring đã inject (springTestContextPrepareTestInstance) để có port. */
    @BeforeClass(alwaysRun = true, dependsOnMethods = "springTestContextPrepareTestInstance")
    public void openBrowser() {
        ChromeOptions options = new ChromeOptions();
        boolean headless = Boolean.parseBoolean(System.getProperty("headless", "false"));
        if (headless) {
            // Chạy ẩn (CI): tự đặt kích thước "màn hình ảo"
            options.addArguments("--headless=new", "--window-size=1366,900");
        } else {
            // Hiện Chrome trên máy thật: phóng to vừa màn hình. Không ép 900px vì laptop có thể thấp hơn
            // -> nút cuối form nằm ngoài vùng nhìn thấy, bấm bị ElementClickInterceptedException.
            options.addArguments("--start-maximized");
        }
        options.addArguments("--no-sandbox", "--disable-dev-shm-usage");
        // Tắt trình quản lý mật khẩu + cảnh báo "mật khẩu bị lộ" của Chrome. Tài khoản mẫu dùng 123456 nên vài giây
        // sau khi đăng nhập Chrome bật hộp thoại cảnh báo, hộp thoại này chặn mọi thao tác gõ / bấm
        // -> test chờ trang mới bị Timeout ngẫu nhiên (gặp ở UI-19, UI-20 ngày 07/12/2026).
        options.setExperimentalOption("prefs", Map.of(
                "credentials_enable_service", false,
                "profile.password_manager_enabled", false,
                "profile.password_manager_leak_detection", false));
        options.addArguments("--disable-features=PasswordLeakDetection");
        WebDriver chrome = new ChromeDriver(options);
        // Chế độ trình diễn: làm chậm từng thao tác để người xem kịp theo dõi.
        //  - Hiện Chrome (chạy trên máy, kể cả bấm Run trong IDE): mặc định chậm 1000 ms.
        //  - Headless (CI): mặc định 0 = chạy nhanh.
        //  - Tự chỉnh: -DslowMo=1500 (chậm hơn) hoặc -DslowMo=0 (tắt).
        String slowMoProp = System.getProperty("slowMo", "").trim();
        long slowMo = slowMoProp.isEmpty() ? (headless ? 0 : DEFAULT_SLOW_MO_MS) : Long.parseLong(slowMoProp);
        driver = slowMo > 0
                ? new EventFiringDecorator<>(new SlowMoListener(chrome, slowMo)).decorate(chrome)
                : chrome;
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
