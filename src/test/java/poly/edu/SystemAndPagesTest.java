package poly.edu;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

/**
 * B7: /system/status trả JSON (@ResponseBody).
 * B8: các trang giỏ, đăng nhập, tài khoản, quản trị đều dùng layout chung (header/menu/footer).
 */
@SpringBootTest
@AutoConfigureMockMvc
class SystemAndPagesTest {

    @Autowired
    MockMvc mvc;

    @Test
    void systemStatus_traVeJson() throws Exception {
        mvc.perform(get("/system/status"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.application").value("CareerPathBooking"))
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.database").value("UP"))
                .andExpect(jsonPath("$.data.activePackages").value(11))
                .andExpect(jsonPath("$.data.bookings").value(8));
    }

    /** GĐ2: trang tài khoản / quản trị cần đăng nhập đúng vai trò (cột thứ 3). */
    @ParameterizedTest(name = "{0} ({2}) -> {1}")
    @CsvSource({
            "/cart/index,              cart/index,              GUEST",
            "/auth/login,              auth/login,              GUEST",
            "/account/sign-up,         account/sign-up,         GUEST",
            "/account/forgot-password, account/forgot-password, GUEST",
            "/account/profile,         account/profile,         STUDENT",
            "/account/change-password, account/change-password, STUDENT",
            "/booking/my-packages,     booking/my-packages,     STUDENT",
            "/consultant/schedule,     consultant/schedule,     CONSULTANT",
            "/admin/index,             admin/index,             ADMIN"
    })
    void trangDungLayoutChung(String url, String viewName, String role) throws Exception {
        MockHttpSession session = switch (role) {
            case "STUDENT" -> TestSessions.student();
            case "CONSULTANT" -> TestSessions.consultant();
            case "ADMIN" -> TestSessions.admin();
            default -> new MockHttpSession();
        };
        for (String lang : new String[]{"vi", "en"}) {
            mvc.perform(get(url).param("lang", lang).session(session))
                    .andExpect(status().isOk())
                    .andExpect(view().name(viewName))
                    .andExpect(content().string(containsString("class=\"site-header\"")))   // header từ layout
                    .andExpect(content().string(containsString("class=\"site-footer\"")))   // footer từ layout
                    .andExpect(content().string(not(containsString("??"))));                // không thiếu key
        }
    }

    @Test
    void quanTri_soLieuTuDatabase() throws Exception {
        mvc.perform(get("/admin/index").session(TestSessions.admin()))
                .andExpect(model().attribute("categoryCount", 4))
                .andExpect(model().attribute("packageCount", 12))
                .andExpect(model().attribute("bookingCount", 8L))
                .andExpect(model().attribute("modules", hasSize(6)));
    }
}
