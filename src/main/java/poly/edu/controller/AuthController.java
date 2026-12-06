package poly.edu.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import poly.edu.dto.AccountForms.LoginForm;
import poly.edu.dto.AuthUser;
import poly.edu.service.AccountService;
import poly.edu.service.AccountService.LoginResult;
import poly.edu.service.SessionService;

import java.util.Optional;

/**
 * Đăng nhập / đăng xuất / không đủ quyền (ACCOUNT-01, SECURITY-01).
 *
 * Luồng đăng nhập:
 *   AuthInterceptor chặn URL cần đăng nhập -> nhớ URL -> redirect /auth/login
 *   POST /auth/login đúng -> lưu AuthUser vào session -> quay lại URL đã nhớ (hoặc trang chủ theo vai trò)
 */
@Controller
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AccountService accountService;
    private final SessionService sessionService;

    @GetMapping("/login")
    public String loginForm(@RequestParam Optional<String> username, Model model) {
        if (sessionService.getUser().isPresent()) {
            return "redirect:" + homeOf(sessionService.getUser().get());   // đã đăng nhập rồi
        }
        LoginForm form = new LoginForm();
        username.ifPresent(form::setUsername);   // vừa đăng ký xong: điền sẵn tên đăng nhập
        model.addAttribute("loginForm", form);
        return "auth/login";
    }

    @PostMapping("/login")
    public String login(@Valid @ModelAttribute("loginForm") LoginForm form, BindingResult result,
                        HttpServletRequest request, RedirectAttributes redirectAttributes) {
        if (result.hasErrors()) {
            return "auth/login";
        }
        LoginResult login = accountService.login(form.getUsername(), form.getPassword());
        switch (login.status()) {
            case INVALID -> result.reject("login.invalid");
            case LOCKED -> result.reject("login.locked");
            case OK -> { }
        }
        if (result.hasErrors()) {
            form.setPassword(null);   // không hiện lại mật khẩu đã gõ
            return "auth/login";
        }

        // Đổi mã session sau khi đăng nhập: chống "session fixation" (kẻ xấu cài sẵn mã session cho nạn nhân).
        // changeSessionId() giữ nguyên dữ liệu trong session (vd: giỏ đặt lịch của khách).
        request.changeSessionId();
        AuthUser user = AuthUser.from(login.account());
        sessionService.setUser(user);
        redirectAttributes.addFlashAttribute("successKey", "login.success");
        redirectAttributes.addFlashAttribute("messageArg", user.getFullname());

        String target = sessionService.popRedirectUrl().filter(AuthController::isSafeRedirect).orElse(homeOf(user));
        return "redirect:" + target;
    }

    @GetMapping("/logout")
    public String logout(HttpSession session, RedirectAttributes redirectAttributes) {
        session.invalidate();   // xóa toàn bộ session: thông tin đăng nhập + giỏ đặt lịch
        redirectAttributes.addFlashAttribute("successKey", "logout.success");
        return "redirect:/home/index";
    }

    @GetMapping("/access-denied")
    public String accessDenied(HttpServletResponse response) {
        response.setStatus(HttpServletResponse.SC_FORBIDDEN);   // 403
        return "auth/access-denied";
    }

    /** Trang đích mặc định sau khi đăng nhập, theo vai trò. */
    static String homeOf(AuthUser user) {
        if (user.isAdmin()) {
            return "/admin/index";
        }
        if (user.isConsultant()) {
            return "/consultant/schedule";
        }
        return "/home/index";
    }

    /** Chỉ quay lại đường dẫn nội bộ ("/booking/list"), không cho "//trang-la.com" hay "http://...". */
    private static boolean isSafeRedirect(String url) {
        return url.startsWith("/") && !url.startsWith("//") && !url.contains("\\") && !url.startsWith("/auth/");
    }
}
