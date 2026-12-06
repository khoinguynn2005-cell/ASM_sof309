package poly.edu.testlog;

import org.testng.ITestListener;
import org.testng.ITestResult;

/**
 * Cầu nối TestNG (Selenium) sang {@link ConsoleReporter}. Không ghi file, không đụng báo cáo Extent.
 */
public class TestNgLogListener implements ITestListener {

    @Override
    public void onTestStart(ITestResult result) {
        ConsoleReporter.testStarted(nameOf(result));
    }

    @Override
    public void onTestSuccess(ITestResult result) {
        ConsoleReporter.testPassed(nameOf(result), result.getEndMillis() - result.getStartMillis());
    }

    @Override
    public void onTestFailure(ITestResult result) {
        ConsoleReporter.testFailed(nameOf(result), result.getThrowable());
    }

    @Override
    public void onTestSkipped(ITestResult result) {
        ConsoleReporter.testSkipped(nameOf(result), result.getThrowable());
    }

    /** Tên: description nếu có, không thì TênClassNgắn.tênHàm. */
    static String nameOf(ITestResult result) {
        if (result == null || result.getMethod() == null) {
            return null;
        }
        String desc = result.getMethod().getDescription();
        if (desc != null && !desc.isBlank()) {
            return desc;
        }
        String cls = result.getTestClass() != null && result.getTestClass().getRealClass() != null
                ? result.getTestClass().getRealClass().getSimpleName() : "";
        String method = result.getMethod().getMethodName();
        return cls.isEmpty() ? method : cls + "." + method;
    }
}
