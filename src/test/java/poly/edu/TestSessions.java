package poly.edu;

import org.springframework.mock.web.MockHttpSession;
import poly.edu.dto.AuthUser;
import poly.edu.service.SessionService;

/**
 * Tạo session "đã đăng nhập" cho test MockMvc, theo đúng tài khoản mẫu trong database.sql.
 * Dùng: mvc.perform(get("/booking/list").session(TestSessions.student()))
 * (Cách này bỏ qua bước nhập mật khẩu; luồng đăng nhập thật được test riêng trong AuthFlowTest.)
 */
public final class TestSessions {

    private TestSessions() {
    }

    public static MockHttpSession as(String username, String fullname, String role) {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute(SessionService.USER_KEY,
                new AuthUser(username, fullname, username + "@careerpath.vn", role));
        return session;
    }

    /** minhlinh: có 3 lịch (#1, #3, #8) */
    public static MockHttpSession student() {
        return as("minhlinh", "Nguyễn Minh Linh", "STUDENT");
    }

    /** khoa: có 2 lịch (#2, #5) */
    public static MockHttpSession otherStudent() {
        return as("khoa", "Lê Minh Khoa", "STUDENT");
    }

    /** tuan: gắn với chuyên viên #1 Nguyễn Anh Tuấn */
    public static MockHttpSession consultant() {
        return as("tuan", "Nguyễn Anh Tuấn", "CONSULTANT");
    }

    public static MockHttpSession admin() {
        return as("admin", "Quản trị viên", "ADMIN");
    }
}
