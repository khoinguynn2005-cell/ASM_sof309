package poly.edu.tc;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.data.domain.Page;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;
import poly.edu.entity.ConsultationPackage;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

/**
 * Lớp nền cho các test gắn mã Test Case (Y3).
 * <ul>
 *   <li>Mỗi phương thức test = 1 test case, {@code @DisplayName} bắt đầu bằng mã TC (TC-XXX-NN) để
 *       tool {@code docs/testing/tools/fill_results.py} đọc báo cáo surefire và điền cột "Kết quả thực tế".</li>
 *   <li>{@code @Tag("smoke")}: case [SMOKE] chạy trước trên CI ({@code mvnw test -Dgroups=smoke}).</li>
 *   <li>{@code @Transactional}: mọi thay đổi DB tự rollback -> số liệu mẫu (database.sql) không đổi giữa các test.</li>
 * </ul>
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@TestPropertySource(properties = "app.upload.dir=target/test-uploads")
public abstract class TcSupport {

    @Autowired
    protected MockMvc mvc;

    protected static MockHttpSession guest() {
        return new MockHttpSession();
    }

    /** Lấy 1 attribute trong Model của kết quả. */
    @SuppressWarnings("unchecked")
    protected static <T> T modelOf(MvcResult result, String name) {
        Map<String, Object> model = result.getModelAndView().getModel();
        return (T) model.get(name);
    }

    /**
     * Danh sách gói ở GĐ2 có phân trang (6 gói / trang). Hàm này đi qua mọi trang và trả về
     * mã gói theo đúng thứ tự hiển thị -> so sánh được với kết quả mong đợi "N gói (a, b, c...)".
     */
    protected List<Integer> allPackageIds(String url, String... params) throws Exception {
        List<Integer> ids = new ArrayList<>();
        int page = 1;
        int totalPages;
        do {
            MockHttpServletRequestBuilder req = get(url).param("page", String.valueOf(page));
            for (int i = 0; i < params.length; i += 2) {
                req.param(params[i], params[i + 1]);
            }
            MvcResult result = mvc.perform(req).andReturn();
            Page<ConsultationPackage> p = modelOf(result, "page");
            p.getContent().forEach(pkg -> ids.add(pkg.getId()));
            totalPages = p.getTotalPages();
            page++;
        } while (page <= totalPages);
        return ids;
    }

    protected static String redirectId(MvcResult result) {
        String url = result.getResponse().getRedirectedUrl();
        return url.substring(url.lastIndexOf('/') + 1);
    }
}
