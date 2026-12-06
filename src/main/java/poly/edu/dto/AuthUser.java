package poly.edu.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import poly.edu.entity.Account;

import java.io.Serializable;

/**
 * Người đang đăng nhập, lưu trong HttpSession (key "authUser").
 *
 * Vì sao không lưu thẳng Entity Account vào session:
 *  - Account có mật khẩu (dù đã mã hóa) và danh sách bookings (quan hệ LAZY) -> nặng, dễ lỗi
 *    LazyInitializationException khi đọc ở request sau.
 *  - Chỉ cần vài thông tin để hiển thị và phân quyền.
 * Serializable: session có thể được ghi xuống đĩa khi server khởi động lại.
 */
@Getter
@AllArgsConstructor
public class AuthUser implements Serializable {

    private final String username;
    private final String fullname;
    private final String email;
    private final String role;

    public static AuthUser from(Account account) {
        return new AuthUser(account.getUsername(), account.getFullname(), account.getEmail(), account.getRole());
    }

    public boolean isAdmin() {
        return Account.ROLE_ADMIN.equals(role);
    }

    public boolean isConsultant() {
        return Account.ROLE_CONSULTANT.equals(role);
    }

    public boolean isStudent() {
        return Account.ROLE_STUDENT.equals(role);
    }
}
