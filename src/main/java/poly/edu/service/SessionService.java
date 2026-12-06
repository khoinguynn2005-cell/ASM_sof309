package poly.edu.service;

import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import poly.edu.dto.AuthUser;

import java.util.Optional;

/**
 * Đọc/ghi thông tin đăng nhập trong HttpSession.
 *
 * HttpSession được Spring tiêm vào một bean singleton dưới dạng proxy: mỗi lần gọi,
 * proxy tự lấy đúng session của request hiện tại -> mỗi người dùng một session riêng.
 */
@Service
@RequiredArgsConstructor
public class SessionService {

    public static final String USER_KEY = "authUser";
    /** URL người dùng định vào trước khi bị chuyển sang trang đăng nhập. */
    public static final String REDIRECT_KEY = "redirectAfterLogin";

    private final HttpSession session;

    public Optional<AuthUser> getUser() {
        return Optional.ofNullable((AuthUser) session.getAttribute(USER_KEY));
    }

    public void setUser(AuthUser user) {
        session.setAttribute(USER_KEY, user);
    }

    /** Lấy rồi xóa URL đã lưu (chỉ dùng 1 lần sau khi đăng nhập). */
    public Optional<String> popRedirectUrl() {
        String url = (String) session.getAttribute(REDIRECT_KEY);
        session.removeAttribute(REDIRECT_KEY);
        return Optional.ofNullable(url);
    }
}
