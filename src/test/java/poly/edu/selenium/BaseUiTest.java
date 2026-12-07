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

    /** Tốc độ mặc định khi Chrome hiện trên màn hình (mili giây mỗi thao tác). */
    private static final long DEFAULT_SLOW_MO_MS = 1500;

    @LocalServerPort
    protected int port;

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
        // Tài khoản mẫu dùng mật khẩu 123456 (có trong danh sách bị lộ) -> Chrome hiện hộp "Change your password"
        // sau khi đăng nhập, hộp này chiếm focus nên mọi lần bấm / gõ phím tiếp theo đều không có tác dụng.
        // Tắt trình quản lý mật khẩu và kiểm tra mật khẩu bị lộ để hộp đó không xuất hiện.
        options.setExperimentalOption("prefs", java.util.Map.of(
                "credentials_enable_service", false,
                "profile.password_manager_enabled", false,
                "profile.password_manager_leak_detection", false));
        options.addArguments("--disable-features=PasswordLeakDetection,PasswordCheck,SafetyCheck");
        WebDriver chrome = new ChromeDriver(options);
        // Chế độ trình diễn: làm chậm từng thao tác để người xem theo dõi kịp.
        //  - Không truyền gì ("auto"): Chrome HIỆN -> chậm 1500 ms; Chrome ẨN (CI) -> không chậm.
        //  - -DslowMo=2500: tự chọn tốc độ; -DslowMo=0: tắt hẳn (chạy nhanh dù Chrome hiện).
        String slowMoProp = System.getProperty("slowMo", "auto");
        long slowMo = (slowMoProp.isBlank() || "auto".equalsIgnoreCase(slowMoProp))
                ? (headless ? 0 : DEFAULT_SLOW_MO_MS)
                : Long.parseLong(slowMoProp);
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
