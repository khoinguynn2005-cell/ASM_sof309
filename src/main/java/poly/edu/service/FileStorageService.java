package poly.edu.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Lưu file upload vào thư mục app.upload.dir (mặc định: uploads/ cạnh pom.xml).
 * Dựa trên UploadController của lab1, bổ sung:
 *   - chỉ nhận một số đuôi file, giới hạn dung lượng
 *   - đặt tên mới (UUID) để 2 người cùng gửi "cv.pdf" không ghi đè file của nhau
 *   - chặn tên file kiểu "../../abc" ghi ra ngoài thư mục upload (path traversal)
 *
 * GĐ2 chia thư mục con:
 *   uploads/attachments/  file minh chứng của lịch đặt -> RIÊNG TƯ, chỉ tải qua /booking/attachment/{id}
 *   uploads/packages/     ảnh gói tư vấn do admin upload -> CÔNG KHAI qua /uploads/packages/...
 *   uploads/consultants/  ảnh chuyên viên -> CÔNG KHAI qua /uploads/consultants/...
 */
@Service
public class FileStorageService {

    public static final String ATTACHMENTS = "attachments";
    public static final String PACKAGES = "packages";
    public static final String CONSULTANTS = "consultants";

    public static final Set<String> ALLOWED_EXTENSIONS = Set.of("pdf", "jpg", "jpeg", "png", "doc", "docx");
    public static final Set<String> IMAGE_EXTENSIONS = Set.of("jpg", "jpeg", "png", "webp", "gif");
    public static final long MAX_SIZE = 5L * 1024 * 1024;   // 5MB

    private final Path uploadDirectory;

    public FileStorageService(@Value("${app.upload.dir:uploads}") String uploadDirectory) {
        this.uploadDirectory = Path.of(uploadDirectory).toAbsolutePath().normalize();
    }

    /** Đuôi file minh chứng có nằm trong danh sách cho phép không. */
    public boolean hasAllowedExtension(MultipartFile file) {
        return ALLOWED_EXTENSIONS.contains(extensionOf(file.getOriginalFilename()));
    }

    /** Đuôi file ảnh (dùng cho ảnh gói / chuyên viên). */
    public boolean isImage(MultipartFile file) {
        return IMAGE_EXTENSIONS.contains(extensionOf(file.getOriginalFilename()));
    }

    public boolean isTooLarge(MultipartFile file) {
        return file.getSize() > MAX_SIZE;
    }

    /** File minh chứng của lịch đặt. Trả về đường dẫn tương đối, vd "attachments/<uuid>_cv.pdf"; không có file -> null. */
    public String store(MultipartFile file) throws IOException {
        return store(file, ATTACHMENTS);
    }

    /**
     * Lưu file vào thư mục con, trả về đường dẫn tương đối "thư-mục/<uuid>_tên-file".
     * Không có file thì trả về null.
     */
    public String store(MultipartFile file, String folder) throws IOException {
        if (file == null || file.isEmpty()) {
            return null;
        }
        // "Minh chứng học bổng.pdf" -> "Minh_ch_ng_h_c_b_ng.pdf" -> "<uuid>_Minh_ch_ng_h_c_b_ng.pdf"
        String original = StringUtils.getFilename(StringUtils.cleanPath(String.valueOf(file.getOriginalFilename())));
        String safeName = original == null ? "file" : original.replaceAll("[^A-Za-z0-9._-]", "_");
        String relative = folder + "/" + UUID.randomUUID() + "_" + safeName;

        Path target = uploadDirectory.resolve(relative).normalize();
        if (!target.startsWith(uploadDirectory.resolve(folder))) {
            throw new IOException("Tên file không hợp lệ: " + original);
        }
        Files.createDirectories(target.getParent());
        try (InputStream in = file.getInputStream()) {
            Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
        }
        return relative;
    }

    /** Ảnh công khai: lưu rồi trả về URL "/uploads/packages/<uuid>_anh.png" để ghi vào cột Image/Avatar. */
    public String storePublicImage(MultipartFile file, String folder) throws IOException {
        String relative = store(file, folder);
        return relative == null ? null : "/uploads/" + relative;
    }

    /** Tìm file đã lưu (đường dẫn tương đối) trên đĩa; chặn đường dẫn ra ngoài thư mục upload. */
    public Optional<Path> resolve(String relative) {
        if (relative == null || relative.isBlank()) {
            return Optional.empty();
        }
        Path path = uploadDirectory.resolve(relative).normalize();
        return path.startsWith(uploadDirectory) && Files.isRegularFile(path) ? Optional.of(path) : Optional.empty();
    }

    public Path getUploadDirectory() {
        return uploadDirectory;
    }

    private static String extensionOf(String filename) {
        String ext = StringUtils.getFilenameExtension(filename);
        return ext == null ? "" : ext.toLowerCase(Locale.ROOT);
    }
}
