package poly.edu.testlog;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.testng.IClass;
import org.testng.ITestNGMethod;
import org.testng.ITestResult;

/**
 * Test thuần (mock ITestResult, không Chrome, không Spring) cho {@link TestNgLogListener}.
 */
public class TestNgLogListenerTest {

    private ByteArrayOutputStream buffer;
    private final TestNgLogListener listener = new TestNgLogListener();

    @BeforeEach
    void setUp() {
        ConsoleReporter.resetState();
        buffer = new ByteArrayOutputStream();
        ConsoleReporter.useOutput(new PrintStream(buffer, true, StandardCharsets.UTF_8));
    }

    @AfterEach
    void tearDown() {
        ConsoleReporter.resetOutput();
    }

    private String out() {
        return buffer.toString(StandardCharsets.UTF_8);
    }

    private static ITestResult result(String description, String method, Throwable t, long start, long end) {
        ITestResult r = mock(ITestResult.class);
        ITestNGMethod m = mock(ITestNGMethod.class);
        IClass c = mock(IClass.class);
        when(m.getDescription()).thenReturn(description);
        when(m.getMethodName()).thenReturn(method);
        doReturn(TestNgLogListenerTest.class).when(c).getRealClass();
        when(r.getMethod()).thenReturn(m);
        when(r.getTestClass()).thenReturn(c);
        when(r.getThrowable()).thenReturn(t);
        when(r.getStartMillis()).thenReturn(start);
        when(r.getEndMillis()).thenReturn(end);
        return r;
    }

    @Test
    void tenLayTuDescriptionHoacClassMethod() {
        assertEquals("Đăng nhập đúng", TestNgLogListener.nameOf(result("Đăng nhập đúng", "login", null, 0, 0)));
        assertEquals("TestNgLogListenerTest.login", TestNgLogListener.nameOf(result("", "login", null, 0, 0)));
        assertEquals("TestNgLogListenerTest.login", TestNgLogListener.nameOf(result(null, "login", null, 0, 0)));
    }

    @Test
    void startVaSuccess() {
        ITestResult r = result(null, "login", null, 1000, 1042);
        listener.onTestStart(r);
        listener.onTestSuccess(r);
        assertEquals("[RUN ] TestNgLogListenerTest.login\n[PASS] TestNgLogListenerTest.login (42 ms)\n", out());
    }

    @Test
    void failIn() {
        listener.onTestFailure(result(null, "total", new AssertionError("expected: <3> but was: <2>"), 0, 1));
        String o = out();
        assertTrue(o.contains("[FAIL] TestNgLogListenerTest.total"));
        assertTrue(o.contains(FailureCategory.BUSINESS.getLabel()));
    }

    @Test
    void skipPhuThuoc() {
        listener.onTestSkipped(result(null, "b", new org.testng.SkipException(
                "Method b depends on not successfully finished methods [a()]"), 0, 0));
        String o = out();
        assertTrue(o.contains("[SKIP] TestNgLogListenerTest.b"));
        assertTrue(o.contains("phụ thuộc"));
    }

    @Test
    void skipContextLoi() {
        listener.onTestSkipped(result(null, "c",
                new IllegalStateException("Failed to load ApplicationContext for [x]"), 0, 0));
        assertTrue(out().contains(FailureCategory.INFRASTRUCTURE.getLabel()));
    }

    @Test
    void skipKhongThrowable() {
        listener.onTestSkipped(result(null, "d", null, 0, 0));
        assertEquals("[SKIP] TestNgLogListenerTest.d\n", out());
    }
}
