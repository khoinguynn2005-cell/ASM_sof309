package poly.edu.testlog;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Test thuần (không Spring, không DB) cho {@link ConsoleReporter}.
 */
public class ConsoleReporterTest {

    private ByteArrayOutputStream buffer;

    @BeforeEach
    void setUp() throws Exception {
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

    private static int count(String s, String part) {
        int n = 0;
        for (int i = s.indexOf(part); i >= 0; i = s.indexOf(part, i + 1)) {
            n++;
        }
        return n;
    }

    private static Throwable infra() {
        return new IllegalStateException("Failed to load ApplicationContext",
                new RuntimeException("Login failed for user 'sa'."));
    }

    @Test
    void startedVaPassed() {
        ConsoleReporter.testStarted("TC01");
        ConsoleReporter.testPassed("TC01", 12);
        assertEquals("[RUN ] TC01\n[PASS] TC01 (12 ms)\n", out());
    }

    @Test
    void failNghiepVu() {
        ConsoleReporter.testFailed("TC02", new AssertionError("expected: <3> but was: <2>"));
        String o = out();
        assertTrue(o.startsWith("[FAIL] TC02\n"));
        assertTrue(o.contains("Nhóm lỗi   : " + FailureCategory.BUSINESS.getLabel()));
        assertTrue(o.contains("Nguyên nhân: expected"));
        assertTrue(o.contains("       Gợi ý      : "));
        assertFalse(o.contains("Vị trí test"));
    }

    @Test
    void haTangLapChiInMotDong() {
        ConsoleReporter.testFailed("A", infra());
        ConsoleReporter.testFailed("B", infra());
        String o = out();
        assertEquals(1, count(o, "Nhóm lỗi"));
        assertEquals(1, count(o, "cùng nguyên nhân hạ tầng"));
        assertTrue(o.contains("[FAIL] B\n       (cùng nguyên nhân hạ tầng như test lỗi trước: "));
    }

    @Test
    void passXoaTrangThaiHaTang() {
        ConsoleReporter.testFailed("A", infra());
        ConsoleReporter.testPassed("B", 1);
        ConsoleReporter.testFailed("C", infra());
        assertEquals(2, count(out(), "Nhóm lỗi"));
        assertEquals(0, count(out(), "cùng nguyên nhân hạ tầng"));
    }

    @Test
    void loiNghiepVuXoaTrangThaiHaTang() {
        ConsoleReporter.testFailed("A", infra());
        ConsoleReporter.testFailed("B", new AssertionError("expected: <1> but was: <2>"));
        ConsoleReporter.testFailed("C", infra());
        assertEquals(3, count(out(), "Nhóm lỗi"));
        assertEquals(0, count(out(), "cùng nguyên nhân hạ tầng"));
    }

    @Test
    void skipKhongLyDo() {
        ConsoleReporter.testSkipped("S", null);
        assertEquals("[SKIP] S\n", out());
    }

    @Test
    void skipPhuThuoc() {
        ConsoleReporter.testSkipped("S", new RuntimeException(
                "Method x depends on not successfully finished methods [a.b.C.m()]"));
        String o = out();
        assertTrue(o.contains("phụ thuộc"));
        assertTrue(o.contains("(a.b.C.m())"));
    }

    @Test
    void skipHaTang() {
        ConsoleReporter.testSkipped("S", new IllegalStateException("Failed to load ApplicationContext for [x]"));
        assertTrue(out().contains(FailureCategory.INFRASTRUCTURE.getLabel()));
    }

    @Test
    void skipHaTangLapVaMatGocTuFail() {
        ConsoleReporter.testFailed("A", infra());
        ConsoleReporter.testSkipped("S", infra());
        assertTrue(out().contains("[SKIP] S\n       Lý do: (cùng nguyên nhân hạ tầng như trên)\n"));
    }

    @Test
    void tenNullHoacRong() {
        ConsoleReporter.testStarted(null);
        ConsoleReporter.testPassed("  ", 1);
        assertEquals(2, count(out(), "(không tên)"));
    }

    @Test
    void songSongKhongCatDong() throws Exception {
        int threads = 8;
        int each = 50;
        CountDownLatch go = new CountDownLatch(1);
        List<Thread> list = new ArrayList<>();
        for (int i = 0; i < threads; i++) {
            final int id = i;
            Thread th = new Thread(() -> {
                try {
                    go.await();
                } catch (InterruptedException e) {
                    return;
                }
                for (int k = 0; k < each; k++) {
                    ConsoleReporter.testPassed("T" + id + "-" + k, k);
                }
            });
            list.add(th);
            th.start();
        }
        go.countDown();
        for (Thread th : list) {
            th.join();
        }
        String[] lines = out().split("\n");
        assertEquals(threads * each, lines.length);
        for (String l : lines) {
            assertTrue(l.matches("\\[PASS\\] T\\d+-\\d+ \\(\\d+ ms\\)"), "dòng bị cắt: " + l);
        }
    }

    /**
     * Ví dụ hình dạng log thật; chỉ chạy khi có -Dtestlog.demo=true. In ra System.out; nếu truyền -Dtestlog.demoFile=đường_dẫn
     * thì ghi thêm bản UTF-8 vào file đó (để xem tiếng Việt đúng dấu).
     */
    @Test
    void inViDuMinhHoa() throws Exception {
        if (!Boolean.getBoolean("testlog.demo")) {
            return;
        }
        ConsoleReporter.testStarted("TC-DEMO-01 dat lich");
        ConsoleReporter.testPassed("TC-DEMO-01 dat lich", 34);
        ConsoleReporter.testFailed("TC-DEMO-02 tong tien gio hang", new AssertionError("expected: <3> but was: <2>"));
        ConsoleReporter.testFailed("TC-DEMO-03 trang chu", infra());
        ConsoleReporter.testFailed("TC-DEMO-04 trang dich vu", infra());
        ConsoleReporter.testSkipped("TC-DEMO-05 admin", new RuntimeException(
                "Method admin depends on not successfully finished methods [poly.edu.AdminTest.login()]"));
        String demo = out();
        String file = System.getProperty("testlog.demoFile");
        if (file != null && !file.isBlank()) {
            Files.writeString(Path.of(file), demo, StandardCharsets.UTF_8);
        }
        ConsoleReporter.resetOutput();
        System.out.print(demo);
        assertTrue(demo.contains("[SKIP]"));
    }
}
