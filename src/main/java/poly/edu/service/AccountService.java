package poly.edu.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import poly.edu.dto.AdminForms;
import poly.edu.repository.BookingRepository;
import poly.edu.repository.ConsultantRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import poly.edu.dto.AccountForms.ProfileForm;
import poly.edu.dto.AccountForms.SignUpForm;
import poly.edu.entity.Account;
import poly.edu.repository.AccountRepository;

import java.security.SecureRandom;
import java.util.Optional;

/**
 * Nghiệp vụ tài khoản của người dùng (ACCOUNT-01): đăng nhập, đăng ký, hồ sơ, mật khẩu.
 * Mật khẩu luôn được mã hóa BCrypt trước khi lưu; so sánh bằng passwordEncoder.matches().
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AccountService {

    public enum LoginStatus { OK, INVALID, LOCKED }

    public record LoginResult(LoginStatus status, Account account) {
    }

    // Bỏ các ký tự dễ nhầm (0/O, 1/l/I) để người dùng gõ lại mật khẩu tạm không sai
    private static final String TEMP_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnpqrstuvwxyz23456789";
    private static final int TEMP_LENGTH = 8;
    private static final SecureRandom RANDOM = new SecureRandom();

    private final AccountRepository accountRepository;
    private final PasswordEncoder passwordEncoder;
    private final BookingRepository bookingRepository;
    private final ConsultantRepository consultantRepository;

    /**
     * Đăng nhập. Sai username HOẶC sai mật khẩu đều trả INVALID (không nói rõ sai cái nào,
     * để người lạ không dò được username nào tồn tại). Chỉ báo LOCKED khi mật khẩu đúng.
     */
    public LoginResult login(String username, String rawPassword) {
        Optional<Account> found = accountRepository.findById(username.trim());
        if (found.isEmpty() || !passwordEncoder.matches(rawPassword, found.get().getPassword())) {
            return new LoginResult(LoginStatus.INVALID, null);
        }
        Account account = found.get();
        if (!Boolean.TRUE.equals(account.getActive())) {
            return new LoginResult(LoginStatus.LOCKED, null);   // tài khoản inactive không được đăng nhập
        }
        return new LoginResult(LoginStatus.OK, account);
    }

    public Optional<Account> findById(String username) {
        return accountRepository.findById(username);
    }

    public boolean usernameExists(String username) {
        return accountRepository.existsById(username.trim());
    }

    public boolean emailExists(String email) {
        return accountRepository.existsByEmailIgnoreCase(email.trim());
    }

    public boolean emailUsedByOther(String email, String username) {
        return accountRepository.existsByEmailIgnoreCaseAndUsernameNot(email.trim(), username);
    }

    /** Đăng ký: luôn là STUDENT, đang hoạt động. Controller đã kiểm tra trùng username/email. */
    @Transactional
    public Account register(SignUpForm form) {
        Account account = new Account();
        account.setUsername(form.getUsername().trim());
        account.setPassword(passwordEncoder.encode(form.getPassword()));
        account.setFullname(form.getFullname().trim());
        account.setEmail(form.getEmail().trim());
        account.setRole(Account.ROLE_STUDENT);
        account.setActive(true);
        return accountRepository.save(account);
    }

    @Transactional
    public Account updateProfile(String username, ProfileForm form) {
        Account account = accountRepository.findById(username).orElseThrow();
        account.setFullname(form.getFullname().trim());
        account.setEmail(form.getEmail().trim());
        return account;   // đang trong @Transactional: Hibernate tự UPDATE khi kết thúc, không cần save()
    }

    public boolean checkPassword(String username, String rawPassword) {
        return accountRepository.findById(username)
                .map(a -> passwordEncoder.matches(rawPassword, a.getPassword()))
                .orElse(false);
    }

    @Transactional
    public void changePassword(String username, String newRawPassword) {
        Account account = accountRepository.findById(username).orElseThrow();
        account.setPassword(passwordEncoder.encode(newRawPassword));
    }

    /**
     * Quên mật khẩu: username + email khớp và tài khoản đang hoạt động -> tạo mật khẩu tạm 8 ký tự,
     * lưu bản mã hóa, trả bản thô để hiện cho người dùng MỘT lần. Không khớp -> Optional.empty().
     */
    @Transactional
    public Optional<String> resetPassword(String username, String email) {
        return accountRepository.findById(username.trim())
                .filter(a -> Boolean.TRUE.equals(a.getActive()))
                .filter(a -> a.getEmail().equalsIgnoreCase(email.trim()))
                .map(a -> {
                    String temp = randomPassword();
                    a.setPassword(passwordEncoder.encode(temp));
                    return temp;
                });
    }

    // ===================== Quản trị tài khoản (DATA-04) =====================

    public enum AdminResult { OK, NOT_FOUND, SELF, IN_USE }

    public static final List<String> ROLES = List.of(Account.ROLE_ADMIN, Account.ROLE_CONSULTANT, Account.ROLE_STUDENT);

    /** Tìm theo username/email chứa từ khóa + role, 10 tài khoản / trang. */
    public Page<Account> search(String keyword, String role, int page) {
        String r = role == null || role.isBlank() ? null : role;
        return accountRepository.search(QueryUtils.likePattern(keyword), r,
                PageRequest.of(Math.max(page, 1) - 1, 10, Sort.by("username")));
    }

    public List<Account> findConsultantAccounts() {
        return accountRepository.findByRoleOrderByUsernameAsc(Account.ROLE_CONSULTANT);
    }

    /** Admin thêm (editing = false, bắt buộc có mật khẩu) hoặc sửa tài khoản (mật khẩu trống = giữ nguyên). */
    @Transactional
    public Account saveByAdmin(AdminForms.AccountAdminForm form) {
        Account account = form.isEditing()
                ? accountRepository.findById(form.getUsername()).orElseThrow()
                : new Account();
        if (!form.isEditing()) {
            account.setUsername(form.getUsername().trim());
        }
        if (form.getPassword() != null && !form.getPassword().isBlank()) {
            account.setPassword(passwordEncoder.encode(form.getPassword()));
        }
        account.setFullname(form.getFullname().trim());
        account.setEmail(form.getEmail().trim());
        account.setRole(form.getRole());
        account.setActive(Boolean.TRUE.equals(form.getActive()));
        return accountRepository.save(account);
    }

    /** Khóa / mở tài khoản. Admin không tự khóa chính mình (tránh mất quyền quản trị). */
    @Transactional
    public AdminResult toggleActive(String username, String currentAdmin) {
        if (username.equalsIgnoreCase(currentAdmin)) {
            return AdminResult.SELF;
        }
        return accountRepository.findById(username).map(a -> {
            a.setActive(!Boolean.TRUE.equals(a.getActive()));
            return AdminResult.OK;
        }).orElse(AdminResult.NOT_FOUND);
    }

    /** Không xóa chính mình, tài khoản đã đặt lịch hoặc đang gắn với chuyên viên -> gợi ý khóa. */
    @Transactional
    public AdminResult delete(String username, String currentAdmin) {
        if (username.equalsIgnoreCase(currentAdmin)) {
            return AdminResult.SELF;
        }
        if (!accountRepository.existsById(username)) {
            return AdminResult.NOT_FOUND;
        }
        if (bookingRepository.existsByAccount_Username(username) || consultantRepository.existsByAccount_Username(username)) {
            return AdminResult.IN_USE;
        }
        accountRepository.deleteById(username);
        return AdminResult.OK;
    }

    public static AdminForms.AccountAdminForm toAdminForm(Account a) {
        AdminForms.AccountAdminForm form = new AdminForms.AccountAdminForm();
        form.setEditing(true);
        form.setUsername(a.getUsername());
        form.setFullname(a.getFullname());
        form.setEmail(a.getEmail());
        form.setRole(a.getRole());
        form.setActive(a.getActive());
        return form;   // không đưa mật khẩu ra form
    }

    private static String randomPassword() {
        StringBuilder sb = new StringBuilder(TEMP_LENGTH);
        for (int i = 0; i < TEMP_LENGTH; i++) {
            sb.append(TEMP_CHARS.charAt(RANDOM.nextInt(TEMP_CHARS.length())));
        }
        return sb.toString();
    }
}
