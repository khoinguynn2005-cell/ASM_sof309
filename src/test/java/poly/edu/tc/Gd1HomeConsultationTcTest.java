package poly.edu.tc;

import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.web.servlet.FlashMap;
import poly.edu.entity.ConsultationPackage;

import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasProperty;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.lessThanOrEqualTo;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

/** Test case GĐ1 (bản v2 đã cập nhật cho GĐ2): HomeController + ConsultationController. */
@DisplayName("GĐ1 – Trang chủ & gói tư vấn")
class Gd1HomeConsultationTcTest extends TcSupport {

    private static final String INVALID_FLASH = "consultation.invalidParam";

    // ============================ HomeController ============================

    @Test
    @DisplayName("TC-HOME-01: GET / chuyển về trang chủ")
    void home01() throws Exception {
        mvc.perform(get("/")).andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/home/index"));
    }

    @Test
    @Tag("smoke")
    @DisplayName("TC-HOME-02: Trang chủ có số liệu thống kê")
    void home02() throws Exception {
        mvc.perform(get("/home/index"))
                .andExpect(status().isOk())
                .andExpect(view().name("home/index"))
                .andExpect(model().attribute("packageCount", 11L))
                .andExpect(model().attribute("consultantCount", 6L))
                .andExpect(model().attribute("bookingCount", 8L))
                .andExpect(model().attribute("categories", hasSize(4)));
    }

    @Test
    @DisplayName("TC-HOME-03: Gói nổi bật tối đa 4, không có gói tạm ngừng, gói 1 đứng đầu")
    void home03() throws Exception {
        MvcResult r = mvc.perform(get("/home/index")).andReturn();
        List<ConsultationPackage> featured = modelOf(r, "featuredPackages");
        assertThat(featured.size(), lessThanOrEqualTo(4));
        assertTrue(featured.stream().noneMatch(p -> p.getId() == 9));
        assertEquals(1, featured.get(0).getId());
    }

    @Test
    @DisplayName("TC-HOME-04: Trang chủ tiếng Anh")
    void home04() throws Exception {
        mvc.perform(get("/home/index").param("lang", "en"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("<html lang=\"en\"")))
                .andExpect(content().string(containsString("FEATURED PACKAGES")));
    }

    @Test
    @DisplayName("TC-HOME-05: Trang giới thiệu")
    void home05() throws Exception {
        mvc.perform(get("/home/about")).andExpect(status().isOk()).andExpect(view().name("home/about"))
                .andExpect(content().string(containsString("class=\"site-header\"")));
    }

    @Test
    @DisplayName("TC-HOME-06: Trang trợ giúp")
    void home06() throws Exception {
        mvc.perform(get("/home/help")).andExpect(status().isOk()).andExpect(view().name("home/help"))
                .andExpect(content().string(containsString("class=\"site-footer\"")));
    }

    // ============================ list / detail ============================

    @Test
    @Tag("smoke")
    @DisplayName("TC-CONS-01: Danh sách tất cả gói (6 gói / trang, tổng 12)")
    void cons01() throws Exception {
        mvc.perform(get("/consultation/list"))
                .andExpect(status().isOk())
                .andExpect(view().name("consultation/list"))
                .andExpect(model().attribute("mode", "all"))
                .andExpect(model().attribute("packages", hasSize(6)))
                .andExpect(model().attribute("page", hasProperty("totalElements", is(12L))))
                .andExpect(model().attribute("categories", hasSize(4)));
    }

    @Test
    @DisplayName("TC-CONS-02: Gói mới nhất đầu tiên, gói tạm ngừng cuối cùng")
    void cons02() throws Exception {
        List<Integer> ids = allPackageIds("/consultation/list");
        assertEquals(12, ids.get(0));
        assertEquals(9, ids.get(ids.size() - 1));
    }

    @Test
    @DisplayName("TC-CONS-03: Thẻ gói 9 có nhãn Tạm ngừng, không có link đặt lịch")
    void cons03() throws Exception {
        mvc.perform(get("/consultation/list").param("page", "2"))
                .andExpect(content().string(containsString("Tạm ngừng")))
                .andExpect(content().string(not(containsString("/booking/form?packageId=9"))));
    }

    @Test
    @DisplayName("TC-CONS-04: Chi tiết gói 1 + gói cùng loại 2, 3")
    void cons04() throws Exception {
        MvcResult r = mvc.perform(get("/consultation/detail/1"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("pkg", hasProperty("id", is(1))))
                .andReturn();
        List<ConsultationPackage> related = modelOf(r, "related");
        assertEquals(List.of(2, 3), related.stream().map(ConsultationPackage::getId).sorted().toList());
    }

    @Test
    @DisplayName("TC-CONS-05: Chi tiết gói tạm ngừng không cho đặt lịch")
    void cons05() throws Exception {
        mvc.perform(get("/consultation/detail/9"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("tạm ngừng nhận lịch")))
                .andExpect(content().string(not(containsString("/booking/form?packageId=9"))));
    }

    @Test
    @DisplayName("TC-CONS-06: Gói 999 không tồn tại -> 404 + thông báo")
    void cons06() throws Exception {
        mvc.perform(get("/consultation/detail/999"))
                .andExpect(status().isNotFound())
                .andExpect(view().name("consultation/detail"))
                .andExpect(content().string(containsString("999")));
    }

    @Test
    @DisplayName("TC-CONS-07: Mã gói 0 -> 404")
    void cons07() throws Exception {
        mvc.perform(get("/consultation/detail/0")).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("TC-CONS-08: Mã gói âm -> 404")
    void cons08() throws Exception {
        mvc.perform(get("/consultation/detail/-1")).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("TC-CONS-09: Mã gói chữ (abc) -> về danh sách + thông báo")
    void cons09() throws Exception {
        mvc.perform(get("/consultation/detail/abc"))
                .andExpect(redirectedUrl("/consultation/list"))
                .andExpect(flash().attribute("errorKey", INVALID_FLASH));
    }

    @Test
    @DisplayName("TC-CONS-10: Mã gói vượt Integer -> về danh sách + thông báo")
    void cons10() throws Exception {
        mvc.perform(get("/consultation/detail/2147483648"))
                .andExpect(redirectedUrl("/consultation/list"))
                .andExpect(flash().attribute("errorKey", INVALID_FLASH));
    }

    // ============================ search ============================

    @Test
    @DisplayName("TC-CONS-11: Tìm 'cv' -> gói 8")
    void cons11() throws Exception {
        mvc.perform(get("/consultation/search").param("keyword", "cv")).andExpect(model().attribute("mode", "search"));
        assertEquals(List.of(8), allPackageIds("/consultation/search", "keyword", "cv"));
    }

    @Test
    @DisplayName("TC-CONS-12: Từ khóa có khoảng trắng hai đầu được cắt")
    void cons12() throws Exception {
        mvc.perform(get("/consultation/search").param("keyword", "  CV  ")).andExpect(model().attribute("keyword", "CV"));
        assertEquals(List.of(8), allPackageIds("/consultation/search", "keyword", "  CV  "));
    }

    @Test
    @DisplayName("TC-CONS-13: Tìm 'học' -> gói 4, 5, 6")
    void cons13() throws Exception {
        assertEquals(List.of(4, 5, 6), allPackageIds("/consultation/search", "keyword", "học").stream().sorted().toList());
    }

    @Test
    @DisplayName("TC-CONS-14: Từ khóa rỗng -> 12 gói")
    void cons14() throws Exception {
        assertEquals(12, allPackageIds("/consultation/search", "keyword", "").size());
    }

    @Test
    @DisplayName("TC-CONS-15: Không có tham số keyword -> 12 gói, ô từ khóa trống (keyword = null)")
    void cons15() throws Exception {
        // v3: GĐ2 chuẩn hóa từ khóa rỗng thành null (PackageSearch); v2 mong đợi "" -> sửa TC (xem 07_REVIEW_GD2.md)
        mvc.perform(get("/consultation/search")).andExpect(model().attribute("keyword", nullValue()));
        assertEquals(12, allPackageIds("/consultation/search").size());
    }

    @Test
    @DisplayName("TC-CONS-16: Từ khóa toàn khoảng trắng -> 12 gói")
    void cons16() throws Exception {
        assertEquals(12, allPackageIds("/consultation/search", "keyword", "   ").size());
    }

    @Test
    @DisplayName("TC-CONS-17: Không tìm thấy -> thông báo rỗng + link xem tất cả")
    void cons17() throws Exception {
        mvc.perform(get("/consultation/search").param("keyword", "xyzabc"))
                .andExpect(model().attribute("packages", hasSize(0)))
                .andExpect(content().string(containsString("Xem tất cả gói tư vấn")));
    }

    @Test
    @DisplayName("TC-CONS-18: Ký tự % hiểu theo nghĩa đen")
    void cons18() throws Exception {
        mvc.perform(get("/consultation/search").param("keyword", "%")).andExpect(model().attribute("packages", hasSize(0)));
    }

    @Test
    @DisplayName("TC-CONS-19: Từ khóa chứa script được escape")
    void cons19() throws Exception {
        mvc.perform(get("/consultation/search").param("keyword", "<script>alert(1)</script>"))
                .andExpect(content().string(not(containsString("<script>alert(1)</script>"))))
                .andExpect(content().string(containsString("&lt;script&gt;")));
    }

    // ============================ category ============================

    @Test
    @DisplayName("TC-CONS-20: Loại CAREER -> gói 1, 2, 3")
    void cons20() throws Exception {
        mvc.perform(get("/consultation/category/CAREER"))
                .andExpect(model().attribute("mode", "category"))
                .andExpect(model().attribute("selectedCategory", hasProperty("name", is("Định hướng nghề nghiệp"))));
        assertEquals(List.of(1, 2, 3), allPackageIds("/consultation/category/CAREER").stream().sorted().toList());
    }

    @Test
    @DisplayName("TC-CONS-21: Loại SKILL -> gói 7, 8, 9 (gói 9 tạm ngừng)")
    void cons21() throws Exception {
        assertEquals(List.of(7, 8, 9), allPackageIds("/consultation/category/SKILL").stream().sorted().toList());
        mvc.perform(get("/consultation/category/SKILL")).andExpect(content().string(containsString("Tạm ngừng")));
    }

    @Test
    @DisplayName("TC-CONS-22: Loại không tồn tại -> 0 gói + thông báo")
    void cons22() throws Exception {
        mvc.perform(get("/consultation/category/XYZ"))
                .andExpect(model().attribute("packages", hasSize(0)))
                .andExpect(model().attribute("selectedCategory", nullValue()))
                .andExpect(content().string(containsString("Không tìm thấy loại tư vấn “XYZ”")));
    }

    @Test
    @DisplayName("TC-CONS-23: Mã loại chữ thường vẫn tìm được")
    void cons23() throws Exception {
        assertEquals(List.of(1, 2, 3), allPackageIds("/consultation/category/career").stream().sorted().toList());
    }

    // ============================ search-price ============================

    @Test
    @DisplayName("TC-CONS-24: Khoảng giá 300.000–500.000 -> 7 gói")
    void cons24() throws Exception {
        mvc.perform(get("/consultation/search-price").param("min", "300000").param("max", "500000"))
                .andExpect(model().attribute("min", 300000L))
                .andExpect(model().attribute("max", 500000L))
                .andExpect(model().attribute("page", hasProperty("totalElements", is(7L))));
        assertEquals(List.of(1, 2, 3, 7, 8, 9, 10),
                allPackageIds("/consultation/search-price", "min", "300000", "max", "500000").stream().sorted().toList());
    }

    @Test
    @DisplayName("TC-CONS-25: Chỉ có min=600000 -> gói 4, 5, 12")
    void cons25() throws Exception {
        mvc.perform(get("/consultation/search-price").param("min", "600000")).andExpect(model().attribute("max", nullValue()));
        assertEquals(List.of(4, 5, 12), allPackageIds("/consultation/search-price", "min", "600000").stream().sorted().toList());
    }

    @Test
    @DisplayName("TC-CONS-26: Chỉ có max=280000 -> gói 6, 11")
    void cons26() throws Exception {
        mvc.perform(get("/consultation/search-price").param("max", "280000")).andExpect(model().attribute("min", nullValue()));
        assertEquals(List.of(6, 11), allPackageIds("/consultation/search-price", "max", "280000").stream().sorted().toList());
    }

    @Test
    @DisplayName("TC-CONS-27: Không nhập giá -> 12 gói")
    void cons27() throws Exception {
        assertEquals(12, allPackageIds("/consultation/search-price").size());
    }

    @Test
    @DisplayName("TC-CONS-28: min > max được đảo lại -> 7 gói")
    void cons28() throws Exception {
        assertEquals(7, allPackageIds("/consultation/search-price", "min", "500000", "max", "300000").size());
    }

    @Test
    @DisplayName("TC-CONS-29: min = max = 450000 -> gói 1 (biên bao gồm)")
    void cons29() throws Exception {
        assertEquals(List.of(1), allPackageIds("/consultation/search-price", "min", "450000", "max", "450000"));
    }

    @Test
    @DisplayName("TC-CONS-30: min lớn hơn mọi giá -> 0 gói")
    void cons30() throws Exception {
        mvc.perform(get("/consultation/search-price").param("min", "900001"))
                .andExpect(model().attribute("packages", hasSize(0)))
                .andExpect(content().string(containsString("Không tìm thấy gói tư vấn phù hợp")));
    }

    @Test
    @DisplayName("TC-CONS-31: min=abc -> về danh sách + thông báo")
    void cons31() throws Exception {
        mvc.perform(get("/consultation/search-price").param("min", "abc"))
                .andExpect(redirectedUrl("/consultation/list"))
                .andExpect(flash().attribute("errorKey", INVALID_FLASH));
    }

    @Test
    @DisplayName("TC-CONS-32: min âm -> về danh sách + thông báo (BR-08 GĐ2)")
    void cons32() throws Exception {
        // v3: GĐ2 coi giá âm là không hợp lệ (BR-08 mục E). v2 mong đợi "1 gói (gói 6)" -> sửa TC
        mvc.perform(get("/consultation/search-price").param("min", "-100").param("max", "260000"))
                .andExpect(redirectedUrl("/consultation/list"))
                .andExpect(flash().attribute("errorKey", INVALID_FLASH));
    }

    @Test
    @DisplayName("TC-CONS-33: min có phần lẻ -> 6 gói, ô min hiện 300000")
    void cons33() throws Exception {
        mvc.perform(get("/consultation/search-price").param("min", "300000.5").param("max", "500000"))
                .andExpect(model().attribute("min", 300000L));
        List<Integer> ids = allPackageIds("/consultation/search-price", "min", "300000.5", "max", "500000");
        assertEquals(6, ids.size());
        assertFalse(ids.contains(8));
    }

    @Test
    @DisplayName("TC-CONS-34: Thông báo tham số sai chỉ hiện 1 lần (F5 mất)")
    void cons34() throws Exception {
        MvcResult first = mvc.perform(get("/consultation/search-price").param("min", "abc")).andReturn();
        FlashMap flashMap = first.getFlashMap();
        mvc.perform(get("/consultation/list").flashAttrs(flashMap))
                .andExpect(content().string(containsString("Giá trị tìm kiếm không hợp lệ")));
        mvc.perform(get("/consultation/list"))   // F5: không còn flash
                .andExpect(content().string(not(containsString("Giá trị tìm kiếm không hợp lệ"))));
    }

    @Test
    @Tag("bug")
    @DisplayName("TC-CONS-35: min=NaN -> về danh sách + thông báo (BUG-02)")
    void cons35() throws Exception {
        mvc.perform(get("/consultation/search-price").param("min", "NaN"))
                .andExpect(redirectedUrl("/consultation/list"))
                .andExpect(flash().attribute("errorKey", INVALID_FLASH));
    }

    @Test
    @Tag("bug")
    @DisplayName("TC-CONS-36: min=Infinity -> về danh sách + thông báo (BUG-02)")
    void cons36() throws Exception {
        mvc.perform(get("/consultation/search-price").param("min", "Infinity"))
                .andExpect(redirectedUrl("/consultation/list"))
                .andExpect(flash().attribute("errorKey", INVALID_FLASH));
    }

    @Test
    @DisplayName("TC-CONS-37: Form gửi min, max rỗng -> 12 gói, không lỗi")
    void cons37() throws Exception {
        mvc.perform(get("/consultation/search-price").param("min", "").param("max", "")).andExpect(status().isOk());
        assertEquals(12, allPackageIds("/consultation/search-price", "min", "", "max", "").size());
    }

    @Test
    @DisplayName("TC-CONS-38: Ký tự _ hiểu theo nghĩa đen")
    void cons38() throws Exception {
        mvc.perform(get("/consultation/search").param("keyword", "_")).andExpect(model().attribute("packages", hasSize(0)));
    }

    /** Cookie ngôn ngữ dùng chung cho TC-ADV-03 (lớp Gd1SystemPagesTcTest). */
    static Cookie cookieOf(MvcResult result, String name) {
        return result.getResponse().getCookie(name);
    }
}
