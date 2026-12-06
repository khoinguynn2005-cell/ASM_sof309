package poly.edu.tc;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.TestPropertySource;
import poly.edu.repository.BookingRepository;

import java.io.ByteArrayOutputStream;
import java.net.CookieManager;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * TC-BOOK-40: file 11MB vượt spring.servlet.multipart.max-request-size (10MB).
 * MockMvc không áp dụng giới hạn của Tomcat nên phải chạy server thật (RANDOM_PORT) và gửi HTTP thật.
 * Không ghi gì vào DB (request bị chặn trước khi vào Controller) nên không cần rollback.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestPropertySource(properties = "app.upload.dir=target/test-uploads")
@DisplayName("GĐ1 – Giới hạn upload trên server thật")
class Gd1UploadLimitTcTest {

    @LocalServerPort int port;
    @Autowired BookingRepository bookingRepository;

    private final HttpClient client = HttpClient.newBuilder()
            .cookieHandler(new CookieManager())                 // giữ JSESSIONID giữa các request
            .followRedirects(HttpClient.Redirect.NEVER)
            .build();

    private String url(String path) {
        return "http://localhost:" + port + path;
    }

    @Test
    @DisplayName("TC-BOOK-40: File 11MB > 10MB -> về form + thông báo file quá lớn, DB không đổi")
    void book40() throws Exception {
        // 1. Đăng nhập minhlinh (GĐ2: phải là STUDENT mới đặt lịch)
        HttpResponse<String> login = client.send(HttpRequest.newBuilder(URI.create(url("/auth/login")))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString("username=minhlinh&password=123456"))
                .build(), HttpResponse.BodyHandlers.ofString());
        assertEquals(302, login.statusCode());

        // 2. Gửi form hợp lệ + file 11MB
        long before = bookingRepository.count();
        String boundary = "----TC" + UUID.randomUUID();
        Map<String, String> fields = Map.of(
                "fullName", "Nguyễn Văn A", "email", "a@gmail.com", "phone", "0901234567",
                "consultationPackageId", "1", "consultantId", "1",
                "preferredDate", LocalDate.now().plusDays(30).toString(), "preferredTime", "09:00-10:00");
        ByteArrayOutputStream body = new ByteArrayOutputStream();
        for (Map.Entry<String, String> f : fields.entrySet()) {
            body.write(("--" + boundary + "\r\nContent-Disposition: form-data; name=\"" + f.getKey() + "\"\r\n\r\n"
                    + f.getValue() + "\r\n").getBytes(StandardCharsets.UTF_8));
        }
        body.write(("--" + boundary + "\r\nContent-Disposition: form-data; name=\"attachment\"; filename=\"big.pdf\"\r\n"
                + "Content-Type: application/pdf\r\n\r\n").getBytes(StandardCharsets.UTF_8));
        body.write(new byte[11 * 1024 * 1024]);
        body.write(("\r\n--" + boundary + "--\r\n").getBytes(StandardCharsets.UTF_8));

        HttpResponse<String> save = client.send(HttpRequest.newBuilder(URI.create(url("/booking/save")))
                .header("Content-Type", "multipart/form-data; boundary=" + boundary)
                .POST(HttpRequest.BodyPublishers.ofByteArray(body.toByteArray()))
                .build(), HttpResponse.BodyHandlers.ofString());

        assertEquals(302, save.statusCode());
        assertTrue(save.headers().firstValue("Location").orElse("").endsWith("/booking/form"));

        // 3. Trang form hiện thông báo (flash) và DB không có lịch mới
        HttpResponse<String> form = client.send(HttpRequest.newBuilder(URI.create(url("/booking/form"))).GET().build(),
                HttpResponse.BodyHandlers.ofString());
        assertTrue(form.body().contains("File quá lớn, tối đa 5MB"));
        assertEquals(before, bookingRepository.count());
    }
}
