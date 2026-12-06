package poly.edu.config;

import org.springframework.context.MessageSource;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.support.ReloadableResourceBundleMessageSource;
import org.springframework.web.servlet.LocaleResolver;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.i18n.CookieLocaleResolver;
import org.springframework.web.servlet.i18n.LocaleChangeInterceptor;

import java.time.Duration;
import java.util.Locale;

/**
 * Đa ngôn ngữ Việt - Anh (MVC-07), dựa trên MessageConfig của Lab4.
 *
 * Luồng: người dùng bấm VI/EN -> URL có ?lang=en -> LocaleChangeInterceptor đổi locale
 * -> CookieLocaleResolver lưu vào cookie -> các request sau đọc cookie
 * -> Thymeleaf #{key} tra key trong messages_en.properties.
 */
@Configuration
public class I18nConfig implements WebMvcConfigurer {

    public static final Locale VIETNAMESE = Locale.forLanguageTag("vi");

    // 1. Nạp messages_vi.properties, messages_en.properties
    //    Basename KHÔNG gồm mã ngôn ngữ (_vi, _en) và đuôi .properties.
    //    Bean tên "messageSource" cũng được Bean Validation dùng để dịch thông báo lỗi {key}.
    @Bean
    public MessageSource messageSource() {
        ReloadableResourceBundleMessageSource ms = new ReloadableResourceBundleMessageSource();
        ms.setBasename("classpath:messages");
        ms.setDefaultEncoding("UTF-8");          // đọc đúng tiếng Việt có dấu
        ms.setFallbackToSystemLocale(false);     // không lấy theo ngôn ngữ của máy chủ
        ms.setDefaultLocale(VIETNAMESE);         // ?lang=fr (không hỗ trợ) -> dùng tiếng Việt
        return ms;
    }

    // 2. Ghi nhớ ngôn ngữ đã chọn bằng cookie "lang" (30 ngày)
    //    Tên method phải là localeResolver: Spring tìm bean theo đúng tên này.
    @Bean
    public LocaleResolver localeResolver() {
        CookieLocaleResolver resolver = new CookieLocaleResolver("lang");
        resolver.setDefaultLocale(VIETNAMESE);   // lần đầu vào: tiếng Việt
        resolver.setCookieMaxAge(Duration.ofDays(30));
        resolver.setCookiePath("/");
        return resolver;
    }

    // 3. Bắt tham số ?lang=vi / ?lang=en trên mọi URL để đổi ngôn ngữ
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        LocaleChangeInterceptor interceptor = new LocaleChangeInterceptor();
        interceptor.setParamName("lang");
        registry.addInterceptor(interceptor);
    }
}
