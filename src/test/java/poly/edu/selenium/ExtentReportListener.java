package poly.edu.selenium;

import com.aventstack.extentreports.ExtentReports;
import com.aventstack.extentreports.ExtentTest;
import com.aventstack.extentreports.MediaEntityBuilder;
import com.aventstack.extentreports.reporter.ExtentSparkReporter;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;
import org.testng.ITestContext;
import org.testng.ITestListener;
import org.testng.ITestResult;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Ghi kết quả TestNG ra báo cáo HTML Extent: target/extent-report/ExtentReport.html
 * (GitHub Actions upload thư mục này làm artifact). Test fail -> đính kèm ảnh chụp màn hình.
 */
public class ExtentReportListener implements ITestListener {

    public static final String REPORT = "target/extent-report/ExtentReport.html";

    private static final ExtentReports EXTENT = create();
    private static final Map<String, ExtentTest> TESTS = new ConcurrentHashMap<>();

    private static ExtentReports create() {
        ExtentSparkReporter spark = new ExtentSparkReporter(REPORT);
        spark.config().setDocumentTitle("CareerPath Booking – Selenium");
        spark.config().setReportName("Kiểm thử giao diện: đăng ký, đăng nhập, CRUD Loại tư vấn");
        spark.config().setEncoding("UTF-8");
        ExtentReports extent = new ExtentReports();
        extent.attachReporter(spark);
        extent.setSystemInfo("Ứng dụng", "CareerPath Booking Portal (GĐ2)");
        extent.setSystemInfo("Trình duyệt", "Chrome " + (Boolean.parseBoolean(System.getProperty("headless", "false")) ? "headless" : ""));
        extent.setSystemInfo("Java", System.getProperty("java.version"));
        return extent;
    }

    private static String key(ITestResult result) {
        return result.getTestClass().getName() + "#" + result.getMethod().getMethodName();
    }

    @Override
    public void onTestStart(ITestResult result) {
        String description = result.getMethod().getDescription();
        ExtentTest test = EXTENT.createTest(description != null ? description : result.getMethod().getMethodName(),
                result.getTestClass().getRealClass().getSimpleName() + "." + result.getMethod().getMethodName());
        test.assignCategory(result.getMethod().getGroups());
        TESTS.put(key(result), test);
    }

    @Override
    public void onTestSuccess(ITestResult result) {
        ExtentTest test = TESTS.get(key(result));
        String message = "Pass (" + (result.getEndMillis() - result.getStartMillis()) + " ms)";
        // Review Y6 – quyết định #4: đính kèm ảnh màn hình cả khi Pass để làm minh chứng trong báo cáo
        String base64 = screenshot(result);
        if (base64 != null) {
            test.pass(message, MediaEntityBuilder.createScreenCaptureFromBase64String(base64).build());
        } else {
            test.pass(message);
        }
    }

    private static String screenshot(ITestResult result) {
        if (result.getInstance() instanceof BaseUiTest ui && ui.getDriver() instanceof TakesScreenshot shot) {
            return shot.getScreenshotAs(OutputType.BASE64);
        }
        return null;
    }

    @Override
    public void onTestFailure(ITestResult result) {
        ExtentTest test = TESTS.get(key(result));
        test.fail(result.getThrowable());
        String base64 = screenshot(result);
        if (base64 != null) {
            WebDriver driver = ((BaseUiTest) result.getInstance()).getDriver();
            test.fail("Màn hình lúc lỗi – " + driver.getCurrentUrl(),
                    MediaEntityBuilder.createScreenCaptureFromBase64String(base64).build());
        }
    }

    @Override
    public void onTestSkipped(ITestResult result) {
        ExtentTest test = TESTS.computeIfAbsent(key(result), k -> EXTENT.createTest(result.getMethod().getMethodName()));
        test.skip(result.getThrowable() != null ? result.getThrowable().getMessage() : "Skipped");
    }

    @Override
    public void onFinish(ITestContext context) {
        EXTENT.flush();
    }
}
