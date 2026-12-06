package poly.edu.testlog;

import java.io.PrintStream;

/**
 * Nơi duy nhất định dạng và in log test ra console. Mỗi lần ghi dựng cả khối rồi in một lần
 * trong khối synchronized để nhiều luồng không chen dòng nhau. Không in stack trace.
 */
public final class ConsoleReporter {

    private static final String INDENT = "       ";
    private static final String NO_NAME = "(không tên)";
    private static final String DEPENDS = "depends on not successfully finished methods";

    private static final Object LOCK = new Object();
    private static PrintStream out = System.out;
    /** Lỗi hạ tầng đã in đầy đủ gần nhất (null nếu chưa có hoặc đã xóa). */
    private static Diagnosis lastInfra;

    private ConsoleReporter() {
    }

    /** Đổi nơi in (dùng cho test để bắt chuỗi). */
    public static void useOutput(PrintStream stream) {
        synchronized (LOCK) {
            out = stream == null ? System.out : stream;
        }
    }

    /** Trả đầu ra về System.out. */
    public static void resetOutput() {
        synchronized (LOCK) {
            out = System.out;
        }
    }

    /** Xóa trạng thái gộp lỗi lặp. */
    public static void resetState() {
        synchronized (LOCK) {
            lastInfra = null;
        }
    }

    public static void testStarted(String name) {
        emit("[RUN ] " + nameOf(name) + "\n");
    }

    public static void testPassed(String name, long millis) {
        synchronized (LOCK) {
            lastInfra = null;
            print("[PASS] " + nameOf(name) + " (" + millis + " ms)\n");
        }
    }

    public static void testFailed(String name, Throwable t) {
        synchronized (LOCK) {
            Diagnosis d = FailureClassifier.classify(t);
            StringBuilder sb = new StringBuilder();
            sb.append("[FAIL] ").append(nameOf(name)).append('\n');
            if (isRepeatedInfra(d)) {
                sb.append(INDENT).append("(cùng nguyên nhân hạ tầng như test lỗi trước: ")
                        .append(d.cause()).append(")\n");
            } else {
                line(sb, "Nhóm lỗi   ", d.category().getLabel());
                line(sb, "Nguyên nhân", d.cause());
                line(sb, "Vị trí test", FailureClassifier.location(t));
                line(sb, "Hàm app lỗi", FailureClassifier.appLocation(t));
                line(sb, "Gợi ý      ", d.hint());
                lastInfra = d.category() == FailureCategory.INFRASTRUCTURE ? d : null;
            }
            print(sb.toString());
        }
    }

    public static void testSkipped(String name, Throwable reason) {
        synchronized (LOCK) {
            StringBuilder sb = new StringBuilder();
            sb.append("[SKIP] ").append(nameOf(name)).append('\n');
            String msg = reason == null ? null : reason.getMessage();
            if (reason == null) {
                // chỉ một dòng
            } else if (msg != null && msg.contains(DEPENDS)) {
                int open = msg.indexOf('[');
                int close = msg.lastIndexOf(']');
                String detail = open >= 0 && close > open ? msg.substring(open + 1, close) : "";
                String shown = FailureClassifier.firstLine(detail, 150);
                sb.append(INDENT).append("Lý do: test phụ thuộc vào test trước chưa thành công");
                if (!shown.isEmpty()) {
                    sb.append(" (").append(shown).append(')');
                }
                sb.append('\n');
            } else {
                Diagnosis d = FailureClassifier.classify(reason);
                if (isRepeatedInfra(d)) {
                    sb.append(INDENT).append("Lý do: (cùng nguyên nhân hạ tầng như trên)\n");
                } else {
                    line(sb, "Nhóm lỗi   ", d.category().getLabel());
                    line(sb, "Nguyên nhân", d.cause());
                    line(sb, "Gợi ý      ", d.hint());
                    if (d.category() == FailureCategory.INFRASTRUCTURE) {
                        lastInfra = d;
                    }
                }
            }
            print(sb.toString());
        }
    }

    // ---------------------------------------------------------------- nội bộ

    private static boolean isRepeatedInfra(Diagnosis d) {
        return d.category() == FailureCategory.INFRASTRUCTURE && d.sameCauseAs(lastInfra);
    }

    private static void line(StringBuilder sb, String label, String value) {
        if (value == null || value.isEmpty()) {
            return;
        }
        sb.append(INDENT).append(label).append(": ").append(value).append('\n');
    }

    private static String nameOf(String name) {
        return name == null || name.isBlank() ? NO_NAME : name;
    }

    private static void emit(String block) {
        synchronized (LOCK) {
            print(block);
        }
    }

    private static void print(String block) {
        out.print(block);
        out.flush();
    }
}
