package poly.edu.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import poly.edu.dto.AccountForms.ChangePasswordForm;
import poly.edu.dto.AccountForms.ForgotPasswordForm;
import poly.edu.dto.AccountForms.ProfileForm;
import poly.edu.dto.AccountForms.SignUpForm;
import poly.edu.dto.AuthUser;
import poly.edu.entity.Account;
import poly.edu.service.AccountService;
import poly.edu.service.SessionService;

import java.util.Optional;

/**
 * Quản lý tài khoản của chính người dùng (ACCOUNT-01).
 *
 * | URL                       | Ai vào được                         |
 * |---------------------------|-------------------------------------|
 * | /account/sign-up          | Tất cả (dành cho người chưa có TK)  |
 * | /account/forgot-password  | Tất cả                              |
 * | /account/profile          | Đã đăng nhập (AuthInterceptor chặn) |
 * | /account/change-password  | Đã đăng nhập                        |
 *
 * Các method dưới đây KHÔNG tự kiểm tra đăng nhập: AuthInterceptor đã làm việc đó tập trung.
 */
@Controller
@RequestMapping("/account")
@RequiredArgsConstructor
public class AccountController {

    private final AccountService accountService;
    private final SessionService sessionService;

    // ===================== Đăng ký =====================

    @GetMapping("/sign-up")
    public String signUpForm(Model model) {
        model.addAttribute("signUpForm", new SignUpForm());
        return "account/sign-up";
    }

    @PostMapping("/sign-up")
    public String signUp(@Valid @ModelAttribute("signUpForm") SignUpForm form, BindingResult result,
                         RedirectAttributes redirectAttributes) {
        if (!result.hasFieldErrors("confirmPassword") && form.getPassword() != null
                && !form.getPassword().equals(form.getConfirmPassword())) {
            result.rejectValue("confirmPassword", "account.confirmPassword.mismatch");
        }
        if (!result.hasFieldErrors("username") && accountService.usernameExists(form.getUsername())) {
            result.rejectValue("username", "account.username.exists");
        }
        if (!result.hasFieldErrors("email") && accountService.emailExists(form.getEmail())) {
            result.rejectValue("email", "account.email.exists");
        }
        if (result.hasErrors()) {
            form.setPassword(null);          // không hiện lại mật khẩu
            form.setConfirmPassword(null);
            return "account/sign-up";
        }
        Account account = accountService.register(form);
        redirectAttributes.addFlashAttribute("successKey", "signup.success");
        redirectAttributes.addAttribute("username", account.getUsername());   // -> /auth/login?username=...
        return "redirect:/auth/login";
    }

    // ===================== Hồ sơ =====================

    @GetMapping("/profile")
    public String profile(Model model) {
        Account account = currentAccount();
        ProfileForm form = new ProfileForm();
        form.setFullname(account.getFullname());
        form.setEmail(account.getEmail());
        model.addAttribute("profileForm", form);
        model.addAttribute("account", account);
        return "account/profile";
    }

    @PostMapping("/profile")
    public String updateProfile(@Valid @ModelAttribute("profileForm") ProfileForm form, BindingResult result,
                                Model model, RedirectAttributes redirectAttributes) {
        AuthUser user = sessionService.getUser().orElseThrow();
        if (!result.hasFieldErrors("email") && accountService.emailUsedByOther(form.getEmail(), user.getUsername())) {
            result.rejectValue("email", "account.email.exists");
        }
        if (result.hasErrors()) {
            model.addAttribute("account", currentAccount());
            return "account/profile";
        }
        Account updated = accountService.updateProfile(user.getUsername(), form);
        sessionService.setUser(AuthUser.from(updated));   // cập nhật tên hiển thị trên header
        redirectAttributes.addFlashAttribute("successKey", "profile.success");
        return "redirect:/account/profile";
    }

    // ===================== Đổi mật khẩu =====================

    @GetMapping("/change-password")
    public String changePasswordForm(Model model) {
        model.addAttribute("changePasswordForm", new ChangePasswordForm());
        return "account/change-password";
    }

    @PostMapping("/change-password")
    public String changePassword(@Valid @ModelAttribute("changePasswordForm") ChangePasswordForm form,
                                 BindingResult result, RedirectAttributes redirectAttributes) {
        String username = sessionService.getUser().orElseThrow().getUsername();
        if (!result.hasFieldErrors("currentPassword")
                && !accountService.checkPassword(username, form.getCurrentPassword())) {
            result.rejectValue("currentPassword", "account.currentPassword.wrong");
        }
        if (!result.hasFieldErrors("confirmPassword") && form.getNewPassword() != null
                && !form.getNewPassword().equals(form.getConfirmPassword())) {
            result.rejectValue("confirmPassword", "account.confirmPassword.mismatch");
        }
        if (!result.hasFieldErrors("newPassword") && form.getNewPassword() != null
                && form.getNewPassword().equals(form.getCurrentPassword())) {
            result.rejectValue("newPassword", "account.newPassword.same");
        }
        if (result.hasErrors()) {
            return "account/change-password";
        }
        accountService.changePassword(username, form.getNewPassword());
        redirectAttributes.addFlashAttribute("successKey", "changePassword.success");
        return "redirect:/account/profile";
    }

    // ===================== Quên mật khẩu =====================

    @GetMapping("/forgot-password")
    public String forgotPasswordForm(Model model) {
        model.addAttribute("forgotPasswordForm", new ForgotPasswordForm());
        return "account/forgot-password";
    }

    /**
     * Đúng username + email -> tạo mật khẩu tạm, đưa qua flash attribute (chỉ hiện 1 lần,
     * F5 là mất) rồi redirect. Sai -> báo chung chung, không nói sai username hay email.
     */
    @PostMapping("/forgot-password")
    public String forgotPassword(@Valid @ModelAttribute("forgotPasswordForm") ForgotPasswordForm form,
                                 BindingResult result, RedirectAttributes redirectAttributes) {
        if (result.hasErrors()) {
            return "account/forgot-password";
        }
        Optional<String> temp = accountService.resetPassword(form.getUsername(), form.getEmail());
        if (temp.isEmpty()) {
            result.reject("forgot.notMatch");
            return "account/forgot-password";
        }
        redirectAttributes.addFlashAttribute("tempPassword", temp.get());
        redirectAttributes.addFlashAttribute("resetUsername", form.getUsername().trim());
        return "redirect:/account/forgot-password";
    }

    private Account currentAccount() {
        return accountService.findById(sessionService.getUser().orElseThrow().getUsername()).orElseThrow();
    }
}
