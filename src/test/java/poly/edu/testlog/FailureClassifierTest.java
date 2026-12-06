package poly.edu.testlog;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;

import org.junit.jupiter.api.Test;

/**
 * Test thuần (không Spring, không DB) cho {@link FailureClassifier}.
 */
public class FailureClassifierTest {

    @Test
    void placeholderDbChuaNap() {
        Throwable t = new IllegalStateException("Failed to load ApplicationContext",
                new RuntimeException("Driver ... claims to not accept jdbcUrl, ${DB_URL}"));
        Diagnosis d = FailureClassifier.classify(t);
        assertEquals(FailureCategory.INFRASTRUCTURE, d.category());
        assertTrue(d.cause().contains("Biến môi trường"));
    }

    @Test
    void loginFailed() {
        Diagnosis d = FailureClassifier.classify(new RuntimeException("Login failed for user 'sa'."));
        assertEquals(FailureCategory.INFRASTRUCTURE, d.category());
        assertTrue(d.cause().contains("đăng nhập"));
    }

    @Test
    void tcpIpKhongKetNoi() {
        Diagnosis d = FailureClassifier.classify(
                new RuntimeException("The TCP/IP connection to the host localhost, port 1433 has failed"));
        assertEquals(FailureCategory.INFRASTRUCTURE, d.category());
        assertTrue(d.cause().contains("1433"));
    }

    @Test
    void failureThreshold() {
        Diagnosis d = FailureClassifier.classify(
                new IllegalStateException("ApplicationContext failure threshold (1) exceeded"));
        assertEquals(FailureCategory.INFRASTRUCTURE, d.category());
    }

    @Test
    void failedToLoadContextKhongCoNguyenNhanKhac() {
        Diagnosis d = FailureClassifier.classify(
                new IllegalStateException("Failed to load ApplicationContext for [WebMergedContextConfiguration]"));
        assertEquals(FailureCategory.INFRASTRUCTURE, d.category());
        assertTrue(d.cause().contains("Spring context"));
    }

    @Test
    void seleniumNoSuchElementVaTimeout() {
        assertEquals(FailureCategory.UI, FailureClassifier.classify(
                new org.openqa.selenium.NoSuchElementException("no such element")).category());
        assertEquals(FailureCategory.UI, FailureClassifier.classify(
                new org.openqa.selenium.TimeoutException("timeout")).category());
    }

    @Test
    void optionalRong() {
        Diagnosis d = FailureClassifier.classify(new java.util.NoSuchElementException("No value present"));
        assertEquals(FailureCategory.DATA, d.category());
    }

    @Test
    void assertionError() {
        Diagnosis d = FailureClassifier.classify(new AssertionError("expected: <3> but was: <2>"));
        assertEquals(FailureCategory.BUSINESS, d.category());
        assertTrue(d.cause().contains("expected"));
    }

    @Test
    void nullPointer() {
        assertEquals(FailureCategory.CODE, FailureClassifier.classify(new NullPointerException()).category());
    }

    @Test
    void khongRoNguyenNhan() {
        Diagnosis d = FailureClassifier.classify(new IllegalArgumentException("lạ"));
        assertEquals(FailureCategory.UNKNOWN, d.category());
        assertEquals("IllegalArgumentException: lạ", d.cause());
    }

    @Test
    void nullTraVeUnknown() {
        assertEquals(FailureCategory.UNKNOWN, FailureClassifier.classify(null).category());
    }

    @Test
    void chuoiNguyenNhanVongKhongTreo() {
        Exception a = new Exception("a");
        Exception b = new Exception("b");
        a.initCause(b);
        b.initCause(a);
        assertTimeoutPreemptively(Duration.ofSeconds(5), () -> {
            assertEquals(FailureCategory.UNKNOWN, FailureClassifier.classify(a).category());
        });
    }

    @Test
    void chuoiRatSauKhongTreo() {
        Throwable t = new RuntimeException("day");
        for (int i = 0; i < 500; i++) {
            t = new RuntimeException("cap " + i, t);
        }
        Throwable top = t;
        assertTimeoutPreemptively(Duration.ofSeconds(5), () -> {
            assertNotNull(FailureClassifier.classify(top));
        });
    }

    @Test
    void luatCuTheUuTienHonAssertionError() {
        Throwable t = new AssertionError("loi ngoai", new RuntimeException("Login failed for user 'sa'."));
        assertEquals(FailureCategory.INFRASTRUCTURE, FailureClassifier.classify(t).category());
    }

    @Test
    void firstLineCacTruongHop() {
        assertEquals("", FailureClassifier.firstLine(null, 10));
        assertEquals("dong 1", FailureClassifier.firstLine("dong 1\ndong 2", 50));
        assertEquals("dong 1", FailureClassifier.firstLine("dong 1\r\ndong 2", 50));
        assertEquals("abcde...", FailureClassifier.firstLine("abcdefghij", 5));
        assertEquals("abcde", FailureClassifier.firstLine("abcde", 5));
    }

    @Test
    void locationLoaiTestlogNenLaNull() {
        Throwable t = new RuntimeException("tao ngay trong test");
        // Lỗi được tạo trong package poly.edu.testlog nên bị loại: đúng định nghĩa là null.
        assertNull(FailureClassifier.location(t));
        assertNull(FailureClassifier.appLocation(t));
        assertNull(FailureClassifier.location(null));
    }
}
