package poly.edu;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasProperty;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Kiểm thử hồi quy 4 lỗi GĐ1 (BUG-01..04) – CHẠY TRÊN MÃ GĐ1 (commit 707408f).
 * Cùng kết quả mong đợi với các test @Tag("bug") của bản GĐ2 (poly.edu.tc.*):
 *   GĐ1 -> Fail/Error (chứng minh lỗi tồn tại), GĐ2 -> Pass (chứng minh đã sửa).
 * GĐ1 chưa có đăng nhập nên không cần session. Cách chạy: docs/testing/tools/run_gd1_bugs.sh
 */
@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = "app.upload.dir=target/test-uploads")
@Transactional
class BugRegressionGd1Test {

    @Autowired MockMvc mvc;

    @Test
    @DisplayName("TC-BOOK-05: packageId=abc -> không lỗi 400, form trống (BUG-01)")
    void TC_BOOK_05() throws Exception {
        mvc.perform(get("/booking/form").param("packageId", "abc"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("bookingForm", hasProperty("consultationPackageId", nullValue())));
    }

    @Test
    @DisplayName("TC-CONS-35: min=NaN -> về danh sách + thông báo (BUG-02)")
    void TC_CONS_35() throws Exception {
        mvc.perform(get("/consultation/search-price").param("min", "NaN"))
                .andExpect(redirectedUrl("/consultation/list"))
                .andExpect(flash().attribute("errorKey", "consultation.invalidParam"));
    }

    @Test
    @DisplayName("TC-CONS-36: min=Infinity -> về danh sách + thông báo (BUG-02)")
    void TC_CONS_36() throws Exception {
        mvc.perform(get("/consultation/search-price").param("min", "Infinity"))
                .andExpect(redirectedUrl("/consultation/list"))
                .andExpect(flash().attribute("errorKey", "consultation.invalidParam"));
    }

    @Test
    @DisplayName("TC-BOOK-15: Email 'a@b' (thiếu tên miền) -> sai định dạng (BUG-03)")
    void TC_BOOK_15() throws Exception {
        mvc.perform(multipart("/booking/save")
                        .param("fullName", "Nguyễn Văn A").param("email", "a@b").param("phone", "0901234567")
                        .param("consultationPackageId", "1").param("consultantId", "1")
                        .param("preferredDate", LocalDate.now().plusDays(3).toString()).param("preferredTime", "09:00-10:00"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("bookingForm", "email"));
    }

    @Test
    @DisplayName("TC-ADV-05: lang=fr -> thẻ html lang=vi (BUG-04)")
    void TC_ADV_05() throws Exception {
        mvc.perform(get("/home/index").param("lang", "fr"))
                .andExpect(content().string(containsString("<html lang=\"vi\"")));
    }
}
