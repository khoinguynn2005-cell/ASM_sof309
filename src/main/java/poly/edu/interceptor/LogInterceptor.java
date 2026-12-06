package poly.edu.interceptor;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;
import poly.edu.dto.AuthUser;
import poly.edu.service.SessionService;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Ghi log mọi request ra console (SECURITY-02): URL, HTTP method, username, role,
 * thời gian truy cập, kết quả ALLOWED/BLOCKED. Không lưu database (đề không bắt buộc).
 *
 * Ví dụ:
 *   [ACCESS] 03/12/2026 10:15:02 | GET /admin/index | user=minhlinh | role=STUDENT | BLOCKED | 302 | 4ms
 */
@Slf4j
@Component
public class LogInterceptor implements HandlerInterceptor {

    private static final String START_ATTR = "log.startTime";
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        request.setAttribute(START_ATTR, System.currentTimeMillis());
        return true;
    }

    /**
     * afterCompletion chạy SAU KHI trả response, kể cả khi AuthInterceptor đã chặn (vì preHandle
     * của LogInterceptor đã trả true) -> ghi được cả request bị chặn.
     */
    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        HttpSession session = request.getSession(false);
        AuthUser user = session == null ? null : (AuthUser) session.getAttribute(SessionService.USER_KEY);
        boolean blocked = request.getAttribute(AuthInterceptor.BLOCKED_ATTR) != null;
        Long start = (Long) request.getAttribute(START_ATTR);
        long duration = start == null ? 0 : System.currentTimeMillis() - start;
        String query = request.getQueryString();

        log.info("[ACCESS] {} | {} {} | user={} | role={} | {} | {} | {}ms",
                LocalDateTime.now().format(TIME),
                request.getMethod(),
                request.getRequestURI() + (query == null ? "" : "?" + query),
                user == null ? "-" : user.getUsername(),
                user == null ? "GUEST" : user.getRole(),
                blocked ? "BLOCKED" : "ALLOWED",
                response.getStatus(),
                duration);
    }
}
