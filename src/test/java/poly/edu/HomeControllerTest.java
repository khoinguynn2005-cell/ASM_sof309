package poly.edu;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

/**
 * Kiểm tra luồng Controller -> Model -> View của trang chủ bằng MockMvc
 * (giả lập request, không cần mở trình duyệt). Dữ liệu theo database/database.sql.
 */
@SpringBootTest
@AutoConfigureMockMvc
class HomeControllerTest {

    @Autowired
    MockMvc mvc;

    @Test
    void diaChiGoc_chuyenVeTrangChu() throws Exception {
        mvc.perform(get("/"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/home/index"));
    }

    @Test
    void trangChu_controllerDuaDuLieuVaoModel() throws Exception {
        mvc.perform(get("/home/index"))
                .andExpect(status().isOk())
                .andExpect(view().name("home/index"))
                .andExpect(model().attribute("featuredPackages", hasSize(4)))
                .andExpect(model().attribute("featuredConsultants", hasSize(4)))
                .andExpect(model().attribute("categories", hasSize(4)))
                .andExpect(model().attribute("packageCount", 11L))
                .andExpect(model().attribute("bookingCount", 8L))
                .andExpect(model().attribute("consultantCount", 6L))
                // View render đúng dữ liệu từ database
                .andExpect(content().string(containsString("La bàn sự nghiệp của bạn")))
                .andExpect(content().string(containsString("450.000 ₫")))
                .andExpect(content().string(containsString("/consultation/detail/1")))
                // Không còn sót key chưa dịch dạng ??key??
                .andExpect(content().string(not(containsString("??"))));
    }

    @Test
    void trangChu_tiengAnh() throws Exception {
        mvc.perform(get("/home/index").param("lang", "en"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("FEATURED PACKAGES")))
                .andExpect(content().string(not(containsString("??"))));
    }

    @Test
    void trangGioiThieuVaTroGiup() throws Exception {
        mvc.perform(get("/home/about")).andExpect(status().isOk()).andExpect(view().name("home/about"));
        mvc.perform(get("/home/help")).andExpect(status().isOk()).andExpect(view().name("home/help"));
    }
}
