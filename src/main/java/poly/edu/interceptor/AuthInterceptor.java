package poly.edu.interceptor;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.server.PathContainer;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.util.pattern.PathPattern;
import org.springframework.web.util.pattern.PathPatternParser;
import poly.edu.dto.AuthUser;
import poly.edu.service.SessionService;

import java.io.IOException;
import java.util.List;
import java.util.Set;

/**
 * Bảo mật URL tập trung (SECURITY-01): Controller KHÔNG tự kiểm tra quyền lặp lại.
 *
 * Mỗi request (trừ file tĩnh) đi qua preHandle() TRƯỚC khi vào Controller:
 *   - URL không thuộc luật nào            -> cho qua (trang công khai)
 *   - Chưa đăng nhập, URL cần đăng nhập   -> redirect /auth/login (nhớ URL để quay lại)
 *   - Đã đăng nhập nhưng role không đủ    -> redirect /auth/access-denied
 *
 * Ma trận phân quyền (trang 28 của đề) + các luật chi tiết hơn được ghi chú bên dưới.
 * Luật được xét TỪ TRÊN XUỐNG, gặp luật khớp đầu tiên thì dừng.
 */
@Component
public class AuthInterceptor implements HandlerInterceptor {

    /** Đặt vào request khi bị chặn, LogInterceptor đọc để ghi "BLOCKED". */
    public static final String BLOCKED_ATTR = "auth.blocked";

    private static final String GUEST = "GUEST";
    private static final String STUDENT = "STUDENT";
    private static final String CONSULTANT = "CONSULTANT";
    private static final String ADMIN = "ADMIN";

    /** pattern + các vai trò được phép; null = ai cũng vào được (kể cả chưa đăng nhập). */
    private record Rule(PathPattern pattern, Set<String> allowed) {
        static Rule of(String pattern, String... roles) {
            return new Rule(PathPatternParser.defaultInstance.parse(pattern),
                    roles.length == 0 ? null : Set.of(roles));
        }
    }

    private static final List<Rule> RULES = List.of(
            // Đăng ký, quên mật khẩu: dành cho người CHƯA đăng nhập -> mở cho tất cả
            Rule.of("/account/sign-up"),
            Rule.of("/account/forgot-password"),
            // /account/**: Guest Không, Student/Consultant/Admin Có
            Rule.of("/account/**", STUDENT, CONSULTANT, ADMIN),
            // /cart/**: Guest Có, Student Có, Consultant Không, Admin Không
            Rule.of("/cart/**", GUEST, STUDENT),
            // Chi tiết hơn ma trận: TẠO / HỦY lịch chỉ dành cho Student (giỏ đặt lịch cũng chỉ Student dùng);
            // Consultant/Admin vẫn XEM được lịch qua /booking/list, /booking/detail
            Rule.of("/booking/form", STUDENT),
            Rule.of("/booking/save", STUDENT),
            Rule.of("/booking/checkout", STUDENT),
            Rule.of("/booking/cancel/**", STUDENT),
            Rule.of("/booking/my-packages", STUDENT),
            // /booking/**: Guest Không, còn lại Có (dữ liệu được lọc theo người đăng nhập trong Service)
            Rule.of("/booking/**", STUDENT, CONSULTANT, ADMIN),
            // /consultant/schedule/**: chỉ Consultant và Admin
            Rule.of("/consultant/schedule/**", CONSULTANT, ADMIN),
            // /admin/** (category, package, consultant, account, booking, report): chỉ Admin
            Rule.of("/admin/**", ADMIN)
    );

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws IOException {
        String path = request.getRequestURI().substring(request.getContextPath().length());
        Rule rule = findRule(path);
        if (rule == null || rule.allowed() == null) {
            return true;                                        // trang công khai
        }

        HttpSession session = request.getSession(false);
        AuthUser user = session == null ? null : (AuthUser) session.getAttribute(SessionService.USER_KEY);
        String role = user == null ? GUEST : user.getRole();

        if (rule.allowed().contains(role)) {
            return true;
        }

        request.setAttribute(BLOCKED_ATTR, true);
        if (user == null) {
            // Nhớ URL (chỉ GET) để đăng nhập xong quay lại đúng trang đang định vào
            if ("GET".equalsIgnoreCase(request.getMethod())) {
                String query = request.getQueryString();
                request.getSession().setAttribute(SessionService.REDIRECT_KEY, path + (query == null ? "" : "?" + query));
            }
            response.sendRedirect(request.getContextPath() + "/auth/login");
        } else {
            response.sendRedirect(request.getContextPath() + "/auth/access-denied");
        }
        return false;                                           // dừng, không vào Controller
    }

    private Rule findRule(String path) {
        PathContainer container = PathContainer.parsePath(path);
        return RULES.stream().filter(r -> r.pattern().matches(container)).findFirst().orElse(null);
    }
}
