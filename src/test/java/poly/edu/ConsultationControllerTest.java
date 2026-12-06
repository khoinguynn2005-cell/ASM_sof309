package poly.edu;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import poly.edu.dto.PageLink;
import poly.edu.entity.ConsultationPackage;

import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasProperty;
import static org.hamcrest.Matchers.is;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

/**
 * Kiểm tra 5 luồng request của ConsultationController (MVC-03/04) theo dữ liệu database.sql.
 */
@SpringBootTest
@AutoConfigureMockMvc
class ConsultationControllerTest {

    @Autowired
    MockMvc mvc;

    @Test
    void danhSach_hienTatCaGoi() throws Exception {
        mvc.perform(get("/consultation/list"))
                .andExpect(status().isOk())
                .andExpect(view().name("consultation/list"))
                .andExpect(model().attribute("mode", "all"))
                .andExpect(model().attribute("packages", hasSize(6)))                               // GĐ2: 6 gói / trang
                .andExpect(model().attribute("page", hasProperty("totalElements", is(12L))))
                .andExpect(model().attribute("page", hasProperty("totalPages", is(2))))
                .andExpect(content().string(not(containsString("??"))));
        // Gói tạm ngừng xếp cuối -> nằm ở trang 2
        mvc.perform(get("/consultation/list").param("page", "2"))
                .andExpect(model().attribute("packages", hasSize(6)))
                .andExpect(content().string(containsString("Tạm ngừng")));
    }

    @Test
    void chiTiet_dungGoi_coGoiCungLoai() throws Exception {
        mvc.perform(get("/consultation/detail/1"))
                .andExpect(status().isOk())
                .andExpect(view().name("consultation/detail"))
                .andExpect(model().attribute("related", hasSize(2)))
                .andExpect(content().string(containsString("La bàn sự nghiệp của bạn")))
                .andExpect(content().string(containsString("/booking/form?packageId=1")));
    }

    @Test
    void chiTiet_goiTamNgung_khongChoDatLich() throws Exception {
        mvc.perform(get("/consultation/detail/9"))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("/booking/form?packageId=9"))));
    }

    @Test
    void chiTiet_khongTonTai_tra404CoThongBao() throws Exception {
        mvc.perform(get("/consultation/detail/999"))
                .andExpect(status().isNotFound())
                .andExpect(model().attribute("pkg", nullValue()))
                .andExpect(content().string(containsString("Không tìm thấy gói tư vấn")));
    }

    @Test
    void timTheoTuKhoa_requestParam() throws Exception {
        mvc.perform(get("/consultation/search").param("keyword", "cv"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("keyword", "cv"))
                .andExpect(model().attribute("packages", hasSize(1)))
                .andExpect(content().string(containsString("CV &amp; LinkedIn nổi bật")));
    }

    @Test
    void timTheoTuKhoa_khongCoKetQua_hienThongBao() throws Exception {
        mvc.perform(get("/consultation/search").param("keyword", "khong-ton-tai"))
                .andExpect(model().attribute("packages", hasSize(0)))
                .andExpect(content().string(containsString("Không tìm thấy gói tư vấn phù hợp")));
    }

    @Test
    void locTheoLoai_pathVariable() throws Exception {
        mvc.perform(get("/consultation/category/SKILL"))
                .andExpect(model().attribute("packages", hasSize(3)))
                .andExpect(model().attribute("selectedCategoryId", "SKILL"));
        mvc.perform(get("/consultation/category/ABC"))
                .andExpect(model().attribute("packages", hasSize(0)))
                .andExpect(content().string(containsString("Không tìm thấy loại tư vấn")));
    }

    @Test
    void timTheoKhoangGia_optional() throws Exception {
        mvc.perform(get("/consultation/search-price").param("min", "300000").param("max", "400000"))
                .andExpect(model().attribute("packages", hasSize(5)))
                .andExpect(model().attribute("min", 300000L));
        // Bỏ trống cả 2 tham số -> Optional.empty() -> tất cả gói
        mvc.perform(get("/consultation/search-price"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("page", hasProperty("totalElements", is(12L))));
    }

    @Test
    void nhapSaiKieu_quayVeDanhSachKemThongBao() throws Exception {
        mvc.perform(get("/consultation/search-price").param("min", "abc"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/consultation/list"))
                .andExpect(flash().attribute("errorKey", "consultation.invalidParam"));
    }

    // ===================== GĐ2: tìm kiếm nâng cao, sắp xếp, phân trang =====================

    @Test
    void giaNaNHoacVoCung_khongConLoi500() throws Exception {
        // BUG-02 (GĐ1 trả HTTP 500) -> GĐ2 quay về danh sách kèm thông báo
        mvc.perform(get("/consultation/search-price").param("min", "NaN"))
                .andExpect(redirectedUrl("/consultation/list"))
                .andExpect(flash().attribute("errorKey", "consultation.invalidParam"));
        mvc.perform(get("/consultation/list").param("max", "Infinity"))
                .andExpect(redirectedUrl("/consultation/list"));
    }

    @Test
    void locKetHop_tuKhoa_loai_khoangGia() throws Exception {
        // Loại SKILL (3 gói) + giá 300k-400k -> gói 7 (350k), 8 (300k), 9 (400k)
        mvc.perform(get("/consultation/list").param("category", "SKILL").param("min", "300000").param("max", "400000"))
                .andExpect(model().attribute("mode", "filter"))
                .andExpect(model().attribute("page", hasProperty("totalElements", is(3L))));
        // + từ khóa "phỏng vấn" -> chỉ còn gói 7
        mvc.perform(get("/consultation/list").param("keyword", "phỏng vấn").param("category", "SKILL")
                        .param("min", "300000").param("max", "400000"))
                .andExpect(model().attribute("packages", hasSize(1)));
    }

    @Test
    void sapXep_theoGia_vaDoPhoBien() throws Exception {
        mvc.perform(get("/consultation/list").param("sort", "price_asc"))
                .andExpect(model().attribute("packages", hasItem(hasProperty("price", is(250000.0)))))
                .andExpect(model().attribute("criteria", hasProperty("sort", is("price_asc"))));
        // Được đặt nhiều nhất: gói 1 (3 lượt) đứng đầu
        MvcResult result = mvc.perform(get("/consultation/list").param("sort", "popular")).andReturn();
        List<?> packages = (List<?>) result.getModelAndView().getModel().get("packages");
        assertEquals(1, ((ConsultationPackage) packages.get(0)).getId());
    }

    @Test
    void phanTrang_giuDieuKienTimKiem() throws Exception {
        MvcResult result = mvc.perform(get("/consultation/list").param("keyword", "a").param("sort", "name"))
                .andReturn();
        @SuppressWarnings("unchecked")
        List<PageLink> links = (List<PageLink>) result.getModelAndView().getModel().get("pageLinks");
        PageLink last = links.get(links.size() - 1);
        assertTrue(last.url().contains("keyword=a") && last.url().contains("sort=name") && last.url().contains("page="),
                "Link phân trang phải giữ keyword, sort: " + last.url());
    }

    @Test
    void tiengAnh_khongThieuKey() throws Exception {
        mvc.perform(get("/consultation/detail/1").param("lang", "en"))
                .andExpect(content().string(containsString("Book this package")))
                .andExpect(content().string(not(containsString("??"))));
    }
}
