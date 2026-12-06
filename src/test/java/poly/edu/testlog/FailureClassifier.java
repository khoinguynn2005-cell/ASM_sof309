package poly.edu.testlog;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;

/**
 * Phân loại một lỗi test vào nhóm {@link FailureCategory} dựa trên TÊN class và message
 * của cả chuỗi nguyên nhân. Không in gì ra console, không phụ thuộc Spring/Selenium/JUnit.
 */
public final class FailureClassifier {

    private static final int MAX_DEPTH = 20;
    private static final String HINT_DB_SQL = "So sánh với dữ liệu mẫu database/database.sql";

    private static final List<String> APP_PACKAGES = List.of(
            "poly.edu.controller.", "poly.edu.service.", "poly.edu.repository.",
            "poly.edu.entity.", "poly.edu.dto.", "poly.edu.config.", "poly.edu.interceptor.");

    private FailureClassifier() {
    }

    /** Một cấp trong chuỗi nguyên nhân. */
    private record Link(String className, String message) {
    }

    /** Phân loại lỗi; null trả về UNKNOWN. */
    public static Diagnosis classify(Throwable t) {
        if (t == null) {
            return new Diagnosis(FailureCategory.UNKNOWN, "Không có thông tin lỗi", "");
        }
        List<Link> chain = chain(t);

        Diagnosis infra = classifyInfrastructure(chain);
        if (infra != null) {
            return infra;
        }
        Diagnosis ui = classifyUi(chain);
        if (ui != null) {
            return ui;
        }
        Diagnosis data = classifyData(chain);
        if (data != null) {
            return data;
        }
        if (t instanceof AssertionError) {
            return new Diagnosis(FailureCategory.BUSINESS, firstLine(t.getMessage(), 300),
                    "So sánh mong đợi và thực tế; nếu lệch số liệu mẫu thì chạy lại database.sql, "
                            + "nếu dữ liệu đúng thì xem hàm service/controller liên quan");
        }
        for (Link l : chain) {
            if (l.className.equals("java.lang.NullPointerException")
                    || l.className.equals("java.lang.ClassCastException")) {
                return new Diagnosis(FailureCategory.CODE,
                        "Ngoại lệ " + shortName(l.className) + ": " + firstLine(l.message, 300),
                        "Xem dòng lỗi trong stack trace để sửa code. "
                                + "Nếu Spring context lỗi trước đó thì đây chỉ là lỗi dây chuyền "
                                + "(biến @Autowired bị null).");
            }
        }
        return new Diagnosis(FailureCategory.UNKNOWN,
                shortName(chain.get(0).className) + ": " + firstLine(chain.get(0).message, 300),
                "Xem stack trace để xác định nguyên nhân.");
    }

    /** Vị trí "TênClass.tênHàm (File.java:dòng)" của frame đầu tiên thuộc poly.edu, không phải testlog. */
    public static String location(Throwable t) {
        return findFrame(t, false);
    }

    /** Như {@link #location} nhưng chỉ lấy frame thuộc code ứng dụng (controller/service/...). */
    public static String appLocation(Throwable t) {
        return findFrame(t, true);
    }

    /** Dòng đầu của chuỗi, cắt tối đa max ký tự (thêm "..." khi cắt); null trả về chuỗi rỗng. */
    public static String firstLine(String s, int max) {
        if (s == null) {
            return "";
        }
        int nl = s.indexOf('\n');
        String line = nl >= 0 ? s.substring(0, nl) : s;
        if (line.endsWith("\r")) {
            line = line.substring(0, line.length() - 1);
        }
        if (max < 0) {
            max = 0;
        }
        return line.length() > max ? line.substring(0, max) + "..." : line;
    }

    // ---------------------------------------------------------------- nội bộ

    private static List<Link> chain(Throwable t) {
        List<Link> out = new ArrayList<>();
        Set<Throwable> seen = Collections.newSetFromMap(new IdentityHashMap<>());
        Throwable cur = t;
        while (cur != null && out.size() < MAX_DEPTH && seen.add(cur)) {
            out.add(new Link(cur.getClass().getName(), cur.getMessage()));
            cur = cur.getCause();
        }
        return out;
    }

    private static boolean anyMessageHas(List<Link> chain, String... needles) {
        for (Link l : chain) {
            if (l.message == null) {
                continue;
            }
            for (String n : needles) {
                if (l.message.contains(n)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean anyClassHas(List<Link> chain, String part) {
        for (Link l : chain) {
            if (l.className.contains(part)) {
                return true;
            }
        }
        return false;
    }

    private static Diagnosis infra(String cause, String hint) {
        return new Diagnosis(FailureCategory.INFRASTRUCTURE, cause, hint);
    }

    private static Diagnosis classifyInfrastructure(List<Link> c) {
        if (anyMessageHas(c, "${DB_", "claims to not accept jdbcUrl", "Could not resolve placeholder 'DB_")) {
            return infra("Biến môi trường DB chưa được nạp (${DB_URL}/${DB_USERNAME}/${DB_PASSWORD} còn nguyên)",
                    "Nạp biến DB_* (db.properties, .env hoặc biến môi trường Windows), xem README mục 3");
        }
        if (anyMessageHas(c, "Login failed for user")) {
            return infra("SQL Server từ chối đăng nhập (sai mật khẩu hoặc chưa bật SQL Authentication)",
                    "Kiểm tra mật khẩu tài khoản sa, bật Mixed Mode và Enable cho sa (README mục 6)");
        }
        if (anyMessageHas(c, "The TCP/IP connection to the host", "Connection refused")) {
            return infra("Không kết nối được SQL Server (cổng 1433)",
                    "Bật TCP/IP cổng 1433 và khởi động lại dịch vụ SQL Server (README mục 6)");
        }
        if (anyMessageHas(c, "Cannot open database")) {
            return infra("Chưa có database CareerPathBooking", "Chạy database/database.sql (README mục 2)");
        }
        if (anyMessageHas(c, "Schema-validation", "missing table", "missing column")) {
            return infra("Cấu trúc bảng không khớp entity", "Chạy lại database/database.sql");
        }
        if (anyMessageHas(c, "already in use") && anyMessageHas(c, "Port", "port")) {
            return infra("Cổng đang bị chiếm", "Tắt ứng dụng đang chạy ở cổng đó");
        }
        if (anyClassHas(c, "SessionNotCreatedException")
                || anyMessageHas(c, "cannot find Chrome binary", "Unable to obtain driver", "chrome not reachable")) {
            return infra("Không mở được trình duyệt Chrome cho Selenium",
                    "Cài Chrome, kiểm tra mạng (Selenium Manager tải chromedriver) hoặc chạy -Dheadless=true");
        }
        if (anyMessageHas(c, "ApplicationContext failure threshold")) {
            return infra("Spring context đã lỗi ở test trước nên test này không chạy được",
                    "Xem nguyên nhân gốc ở test lỗi đầu tiên");
        }
        if (anyMessageHas(c, "Failed to load ApplicationContext")) {
            return infra("Không khởi động được Spring context",
                    "Xem nguyên nhân gốc trong log Spring phía trên");
        }
        return null;
    }

    private static Diagnosis classifyUi(List<Link> c) {
        for (Link l : c) {
            String n = l.className;
            if (!n.startsWith("org.openqa.selenium.")) {
                continue;
            }
            String detail = firstLine(l.message, 200);
            if (n.endsWith(".NoSuchElementException")) {
                return ui("Không tìm thấy phần tử trên trang: " + detail,
                        "Kiểm tra locator (id/css/xpath) và trang đã tải xong chưa");
            }
            if (n.endsWith(".TimeoutException")) {
                return ui("Chờ quá thời gian: " + detail,
                        "Tăng thời gian chờ hoặc kiểm tra điều kiện chờ, trang có chuyển hướng/lỗi không");
            }
            if (n.endsWith(".StaleElementReferenceException")) {
                return ui("Phần tử đã bị làm mới trên trang (stale): " + detail,
                        "Tìm lại phần tử sau khi trang/DOM thay đổi, tránh giữ WebElement cũ");
            }
            if (n.endsWith(".ElementClickInterceptedException")) {
                return ui("Phần tử bị che nên không click được: " + detail,
                        "Cuộn tới phần tử, chờ popup/overlay biến mất hoặc click bằng JavaScript");
            }
            if (n.endsWith(".ElementNotInteractableException")) {
                return ui("Phần tử không thể thao tác (ẩn hoặc bị vô hiệu): " + detail,
                        "Chờ phần tử hiển thị/cho phép thao tác trước khi tương tác");
            }
            return ui("Lỗi trình điều khiển trình duyệt (" + shortName(n) + "): " + detail,
                    "Xem message Selenium, kiểm tra phiên bản Chrome/chromedriver và trạng thái trang");
        }
        return null;
    }

    private static Diagnosis ui(String cause, String hint) {
        return new Diagnosis(FailureCategory.UI, cause, hint);
    }

    private static Diagnosis classifyData(List<Link> c) {
        for (Link l : c) {
            if (l.className.equals("java.util.NoSuchElementException")
                    && l.message != null && l.message.contains("No value present")) {
                return new Diagnosis(FailureCategory.DATA,
                        "Không có dữ liệu trong DB (Optional rỗng: No value present)", HINT_DB_SQL);
            }
        }
        if (anyClassHas(c, "DataIntegrityViolationException")) {
            return new Diagnosis(FailureCategory.DATA,
                    "Vi phạm ràng buộc dữ liệu (trùng khóa, thiếu khóa ngoại hoặc null)", HINT_DB_SQL);
        }
        if (anyClassHas(c, "EmptyResultDataAccessException")) {
            return new Diagnosis(FailureCategory.DATA,
                    "Truy vấn không trả về dòng dữ liệu nào", HINT_DB_SQL);
        }
        return null;
    }

    private static String shortName(String className) {
        int i = className.lastIndexOf('.');
        return i >= 0 ? className.substring(i + 1) : className;
    }

    private static String findFrame(Throwable t, boolean appOnly) {
        if (t == null) {
            return null;
        }
        Set<Throwable> seen = Collections.newSetFromMap(new IdentityHashMap<>());
        Throwable cur = t;
        int depth = 0;
        while (cur != null && depth < MAX_DEPTH && seen.add(cur)) {
            for (StackTraceElement e : cur.getStackTrace()) {
                String cn = e.getClassName();
                if (!cn.startsWith("poly.edu.") || cn.contains(".testlog.")) {
                    continue;
                }
                if (appOnly && APP_PACKAGES.stream().noneMatch(cn::startsWith)) {
                    continue;
                }
                return shortName(cn) + "." + e.getMethodName()
                        + " (" + e.getFileName() + ":" + e.getLineNumber() + ")";
            }
            cur = cur.getCause();
            depth++;
        }
        return null;
    }
}
