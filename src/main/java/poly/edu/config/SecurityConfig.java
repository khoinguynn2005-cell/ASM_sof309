package poly.edu.config;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import poly.edu.interceptor.AuthInterceptor;
import poly.edu.interceptor.LogInterceptor;

/**
 * Bảo mật (SECURITY-01, SECURITY-02).
 *
 * Không dùng Spring Security (đề yêu cầu dùng Interceptor). Chỉ lấy BCryptPasswordEncoder
 * trong thư viện nhỏ spring-security-crypto để mã hóa mật khẩu.
 */
@Configuration
@RequiredArgsConstructor
public class SecurityConfig implements WebMvcConfigurer {

    /** File tĩnh không cần kiểm tra quyền, cũng không ghi log (đỡ rác console). */
    private static final String[] STATIC_PATHS = {
            "/css/**", "/js/**", "/images/**", "/uploads/**", "/favicon.ico", "/error"};

    private final LogInterceptor logInterceptor;
    private final AuthInterceptor authInterceptor;

    /**
     * @Bean: Spring tạo 1 object BCryptPasswordEncoder dùng chung (singleton),
     * class nào cần chỉ việc khai báo PasswordEncoder trong constructor.
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /**
     * Thứ tự: LogInterceptor (0) chạy trước để ghi log CẢ request bị chặn,
     * rồi mới tới AuthInterceptor (1) kiểm tra đăng nhập/quyền.
     */
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(logInterceptor).addPathPatterns("/**").excludePathPatterns(STATIC_PATHS).order(0);
        registry.addInterceptor(authInterceptor).addPathPatterns("/**").excludePathPatterns(STATIC_PATHS).order(1);
    }
}
