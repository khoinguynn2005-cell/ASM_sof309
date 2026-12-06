package poly.edu.config;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import poly.edu.service.FileStorageService;

/**
 * Cho trình duyệt mở ẢNH đã upload (giống UploadWebConfig của lab1).
 *
 * GĐ2: chỉ công khai 2 thư mục ảnh (packages, consultants).
 * File minh chứng (uploads/attachments) KHÔNG công khai nữa: phải tải qua
 * /booking/attachment/{id}, Controller kiểm tra người xem có quyền với lịch đặt đó không.
 */
@Configuration
@RequiredArgsConstructor
public class UploadConfig implements WebMvcConfigurer {

    private final FileStorageService fileStorageService;

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        // toUri() chỉ có "/" ở cuối khi thư mục đã tồn tại -> tự thêm cho chắc
        String root = fileStorageService.getUploadDirectory().toUri().toString();
        root = root.endsWith("/") ? root : root + "/";
        registry.addResourceHandler("/uploads/" + FileStorageService.PACKAGES + "/**")
                .addResourceLocations(root + FileStorageService.PACKAGES + "/");
        registry.addResourceHandler("/uploads/" + FileStorageService.CONSULTANTS + "/**")
                .addResourceLocations(root + FileStorageService.CONSULTANTS + "/");
    }
}
