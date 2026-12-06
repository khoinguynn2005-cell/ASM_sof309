package poly.edu.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * Các form của chức năng tài khoản (ACCOUNT-01), gom vào 1 file vì form nào cũng nhỏ.
 * Mỗi class lồng là một DTO riêng, dùng với @Valid @ModelAttribute trong Controller.
 */
public final class AccountForms {

    private AccountForms() {
    }

    /** /auth/login */
    @Data
    public static class LoginForm {
        @NotBlank(message = "{login.username.NotBlank}")
        private String username;

        @NotBlank(message = "{login.password.NotBlank}")
        private String password;
    }

    /** /account/sign-up */
    @Data
    public static class SignUpForm {
        @NotBlank(message = "{account.username.NotBlank}")
        @Pattern(regexp = ValidationRules.USERNAME, message = "{account.username.Pattern}")
        private String username;

        @NotBlank(message = "{account.password.NotBlank}")
        @Size(min = 6, max = 50, message = "{account.password.Size}")
        private String password;

        @NotBlank(message = "{account.confirmPassword.NotBlank}")
        private String confirmPassword;

        @NotBlank(message = "{account.fullname.NotBlank}")
        @Size(max = 100, message = "{account.fullname.Size}")
        private String fullname;

        @NotBlank(message = "{account.email.NotBlank}")
        @Pattern(regexp = ValidationRules.EMAIL, message = "{account.email.Pattern}")
        @Size(max = 100, message = "{account.email.Size}")
        private String email;
    }

    /** /account/profile */
    @Data
    public static class ProfileForm {
        @NotBlank(message = "{account.fullname.NotBlank}")
        @Size(max = 100, message = "{account.fullname.Size}")
        private String fullname;

        @NotBlank(message = "{account.email.NotBlank}")
        @Pattern(regexp = ValidationRules.EMAIL, message = "{account.email.Pattern}")
        @Size(max = 100, message = "{account.email.Size}")
        private String email;
    }

    /** /account/change-password */
    @Data
    public static class ChangePasswordForm {
        @NotBlank(message = "{account.currentPassword.NotBlank}")
        private String currentPassword;

        @NotBlank(message = "{account.password.NotBlank}")
        @Size(min = 6, max = 50, message = "{account.password.Size}")
        private String newPassword;

        @NotBlank(message = "{account.confirmPassword.NotBlank}")
        private String confirmPassword;
    }

    /** /account/forgot-password */
    @Data
    public static class ForgotPasswordForm {
        @NotBlank(message = "{account.username.NotBlank}")
        private String username;

        @NotBlank(message = "{account.email.NotBlank}")
        @Pattern(regexp = ValidationRules.EMAIL, message = "{account.email.Pattern}")
        private String email;
    }
}
