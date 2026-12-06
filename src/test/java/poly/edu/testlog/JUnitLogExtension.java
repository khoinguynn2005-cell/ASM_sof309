package poly.edu.testlog;

import org.junit.jupiter.api.extension.BeforeEachCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.TestWatcher;

/**
 * Cầu nối JUnit 5 sang {@link ConsoleReporter}; được JUnit tự phát hiện (autodetection).
 */
public class JUnitLogExtension implements BeforeEachCallback, TestWatcher {

    private static final ExtensionContext.Namespace NS = ExtensionContext.Namespace.create(JUnitLogExtension.class);
    private static final String START = "start-nanos";

    @Override
    public void beforeEach(ExtensionContext ctx) {
        ctx.getStore(NS).put(START, System.nanoTime());
        ConsoleReporter.testStarted(nameOf(ctx));
    }

    @Override
    public void testSuccessful(ExtensionContext ctx) {
        ConsoleReporter.testPassed(nameOf(ctx), elapsedMillis(ctx));
    }

    @Override
    public void testFailed(ExtensionContext ctx, Throwable cause) {
        ConsoleReporter.testFailed(nameOf(ctx), cause);
    }

    @Override
    public void testAborted(ExtensionContext ctx, Throwable cause) {
        ConsoleReporter.testSkipped(nameOf(ctx), cause);
    }

    @Override
    public void testDisabled(ExtensionContext ctx, java.util.Optional<String> reason) {
        ConsoleReporter.testSkipped(nameOf(ctx), null);
    }

    private static long elapsedMillis(ExtensionContext ctx) {
        Long start = ctx.getStore(NS).get(START, Long.class);
        return start == null ? 0 : (System.nanoTime() - start) / 1_000_000;
    }

    /** Tên mặc định dạng "method(ThamSo)" khi test không có @DisplayName. */
    private static boolean isDefaultName(ExtensionContext ctx, String display) {
        return ctx.getTestMethod().map(m -> display.startsWith(m.getName() + "(")).orElse(false);
    }

    private static String nameOf(ExtensionContext ctx) {
        String display = ctx.getDisplayName();
        if (display != null && (display.endsWith("()") || isDefaultName(ctx, display))) {
            String cls = ctx.getTestClass().map(Class::getSimpleName).orElse("");
            return cls.isEmpty() ? display : cls + "." + display;
        }
        return display;
    }
}
