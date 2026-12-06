package poly.edu;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;
import poly.edu.entity.ConsultationPackage;
import poly.edu.repository.AccountRepository;
import poly.edu.repository.BookingRepository;
import poly.edu.repository.ConsultantRepository;
import poly.edu.repository.ConsultationCategoryRepository;
import poly.edu.repository.ConsultationPackageRepository;
import poly.edu.repository.ReportRepository;
import poly.edu.repository.ReportRepository.CategoryRevenue;
import poly.edu.repository.ReportRepository.ConsultantStat;
import poly.edu.repository.ReportRepository.TopCustomer;

import java.util.List;

import static org.hamcrest.Matchers.hasProperty;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

/**
 * GĐ2 - Quản trị (DATA-04) + báo cáo (REPORT-01). Đăng nhập ADMIN; mọi thay đổi tự rollback.
 * Số liệu báo cáo được tính tay từ database.sql (không tính lịch #4 đã hủy).
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@TestPropertySource(properties = "app.upload.dir=target/test-uploads")
class AdminTest {

    @Autowired MockMvc mvc;
    @Autowired ConsultationCategoryRepository categoryRepository;
    @Autowired ConsultationPackageRepository packageRepository;
    @Autowired ConsultantRepository consultantRepository;
    @Autowired AccountRepository accountRepository;
    @Autowired BookingRepository bookingRepository;
    @Autowired ReportRepository reportRepository;

    private final MockHttpSession admin = TestSessions.admin();

    // ===================== Loại tư vấn =====================

    @Test
    void loaiTuVan_themSuaXoa() throws Exception {
        mvc.perform(post("/admin/category/create").session(admin).param("id", "test_cat").param("name", "Loại thử"))
                .andExpect(redirectedUrl("/admin/category/index"));
        assertEquals("Loại thử", categoryRepository.findById("TEST_CAT").orElseThrow().getName());   // mã tự viết hoa

        mvc.perform(post("/admin/category/create").session(admin).param("id", "TEST_CAT").param("name", "Khác"))
                .andExpect(model().attributeHasFieldErrorCode("categoryForm", "id", "admin.category.id.exists"));
        mvc.perform(post("/admin/category/create").session(admin).param("id", "a b").param("name", "Định hướng nghề nghiệp"))
                .andExpect(model().attributeHasFieldErrorCode("categoryForm", "id", "Pattern"))
                .andExpect(model().attributeHasFieldErrorCode("categoryForm", "name", "admin.category.name.exists"));

        mvc.perform(post("/admin/category/update").session(admin).param("id", "TEST_CAT").param("name", "Loại đã sửa"))
                .andExpect(redirectedUrl("/admin/category/index"));
        assertEquals("Loại đã sửa", categoryRepository.findById("TEST_CAT").orElseThrow().getName());

        mvc.perform(post("/admin/category/delete/TEST_CAT").session(admin)).andExpect(flash().attribute("successKey", "admin.deleted"));
        assertFalse(categoryRepository.existsById("TEST_CAT"));
    }

    @Test
    void loaiTuVan_conGoi_khongXoaDuoc() throws Exception {
        mvc.perform(post("/admin/category/delete/SKILL").session(admin))
                .andExpect(flash().attribute("errorKey", "admin.category.inUse"));
        assertTrue(categoryRepository.existsById("SKILL"));
        mvc.perform(get("/admin/category/index").session(admin))
                .andExpect(model().attribute("categories", hasSize(4)));
    }

    // ===================== Gói tư vấn =====================

    @Test
    void goiTuVan_danhSach_locTrangThai_vaLoai() throws Exception {
        mvc.perform(get("/admin/package/index").session(admin).param("status", "inactive"))
                .andExpect(view().name("admin/package/index"))
                .andExpect(model().attribute("packages", hasSize(1)));
        mvc.perform(get("/admin/package/page").session(admin).param("category", "SKILL"))
                .andExpect(model().attribute("page", hasProperty("totalElements", is(3L))));
    }

    @Test
    void goiTuVan_themCoUploadAnh_suaXoa() throws Exception {
        MockMultipartFile png = new MockMultipartFile("imageFile", "anh goi.png", "image/png", new byte[]{1, 2, 3});
        MvcResult result = mvc.perform(multipart("/admin/package/create").file(png).session(admin)
                        .param("name", "Gói thử nghiệm").param("categoryId", "CAREER").param("consultantId", "6")
                        .param("price", "550000").param("duration", "60").param("active", "true"))
                .andExpect(status().is3xxRedirection())
                .andReturn();
        String url = result.getResponse().getRedirectedUrl();
        Integer id = Integer.valueOf(url.substring(url.lastIndexOf('/') + 1));
        ConsultationPackage created = packageRepository.findById(id).orElseThrow();
        assertEquals("Gói thử nghiệm", created.getName());
        assertTrue(created.getImage().startsWith("/uploads/packages/") && created.getImage().endsWith("_anh_goi.png"));

        mvc.perform(multipart("/admin/package/update").session(admin).param("id", String.valueOf(id))
                        .param("name", "Gói đã sửa").param("categoryId", "STUDY").param("price", "600000")
                        .param("duration", "90").param("image", created.getImage())
                        // Checkbox bỏ tick thì trình duyệt KHÔNG gửi "active"; th:field sinh thêm ô ẩn "_active"
                        // để Spring biết checkbox có trên form và đặt active = false
                        .param("_active", "on"))
                .andExpect(redirectedUrl("/admin/package/edit/" + id));
        ConsultationPackage updated = packageRepository.findById(id).orElseThrow();
        assertEquals("STUDY", updated.getCategory().getId());
        assertFalse(updated.getActive());   // bỏ tick "Đang mở" -> tạm ngừng

        mvc.perform(post("/admin/package/delete/" + id).session(admin)).andExpect(flash().attribute("successKey", "admin.deleted"));
        assertFalse(packageRepository.existsById(id));
    }

    @Test
    void goiTuVan_duLieuSai_vaGoiDaCoNguoiDat() throws Exception {
        MockMultipartFile exe = new MockMultipartFile("imageFile", "x.exe", "application/octet-stream", new byte[]{1});
        mvc.perform(multipart("/admin/package/create").file(exe).session(admin)
                        .param("name", "").param("categoryId", "KHONG_CO").param("price", "-1").param("duration", "5"))
                .andExpect(view().name("admin/package/form"))
                .andExpect(model().attributeHasFieldErrors("packageForm", "name", "categoryId", "price", "duration", "imageFile"));
        mvc.perform(post("/admin/package/delete/1").session(admin)).andExpect(flash().attribute("errorKey", "admin.package.inUse"));
        assertTrue(packageRepository.existsById(1));
    }

    // ===================== Chuyên viên =====================

    @Test
    void chuyenVien_locChuyenMon_them_khoa_xoa() throws Exception {
        mvc.perform(get("/admin/consultant/index").session(admin).param("specialty", "kỹ năng"))
                .andExpect(model().attribute("consultants", hasSize(2)));

        mvc.perform(multipart("/admin/consultant/create").session(admin)
                        .param("fullName", "Chuyên Viên Thử").param("email", "cv.thu@careerpath.vn")
                        .param("specialty", "Thử nghiệm").param("active", "true"))
                .andExpect(redirectedUrl("/admin/consultant/index"));
        Integer id = consultantRepository.findAllByOrderByFullNameAsc().stream()
                .filter(c -> c.getEmail().equals("cv.thu@careerpath.vn")).findFirst().orElseThrow().getId();

        mvc.perform(post("/admin/consultant/toggle/" + id).session(admin)).andExpect(flash().attribute("successKey", "admin.locked"));
        assertFalse(consultantRepository.findById(id).orElseThrow().getActive());
        mvc.perform(post("/admin/consultant/delete/" + id).session(admin)).andExpect(flash().attribute("successKey", "admin.deleted"));
        mvc.perform(post("/admin/consultant/delete/1").session(admin)).andExpect(flash().attribute("errorKey", "admin.consultant.inUse"));
    }

    @Test
    void chuyenVien_trungEmail_taiKhoanDaGan() throws Exception {
        mvc.perform(multipart("/admin/consultant/create").session(admin)
                        .param("fullName", "X").param("email", "tuan.nguyen@careerpath.vn").param("username", "nguyen"))
                .andExpect(model().attributeHasFieldErrorCode("consultantForm", "email", "account.email.exists"))
                .andExpect(model().attributeHasFieldErrorCode("consultantForm", "username", "admin.consultant.account.linked"));
        mvc.perform(multipart("/admin/consultant/create").session(admin)
                        .param("fullName", "X").param("email", "x.y@careerpath.vn").param("username", "minhlinh"))
                .andExpect(model().attributeHasFieldErrorCode("consultantForm", "username", "admin.consultant.account.invalid"));
    }

    // ===================== Tài khoản =====================

    @Test
    void taiKhoan_timKiem_theoTuKhoaVaRole() throws Exception {
        mvc.perform(get("/admin/account/index").session(admin).param("keyword", "student"))
                .andExpect(model().attribute("accounts", hasSize(4)));
        mvc.perform(get("/admin/account/index").session(admin).param("role", "CONSULTANT"))
                .andExpect(model().attribute("accounts", hasSize(2)));
    }

    @Test
    void taiKhoan_them_sua_khoa_xoa() throws Exception {
        mvc.perform(post("/admin/account/create").session(admin)
                        .param("username", "gv_moi").param("password", "123456").param("fullname", "Giảng viên mới")
                        .param("email", "gv.moi@careerpath.vn").param("role", "CONSULTANT").param("active", "true"))
                .andExpect(redirectedUrl("/admin/account/index"));
        String hash = accountRepository.findById("gv_moi").orElseThrow().getPassword();
        assertTrue(hash.startsWith("$2a$"));

        // Sửa, để trống mật khẩu -> giữ mật khẩu cũ
        mvc.perform(post("/admin/account/update").session(admin)
                        .param("username", "gv_moi").param("password", "").param("fullname", "Đã sửa")
                        .param("email", "gv.moi@careerpath.vn").param("role", "STUDENT").param("active", "true"))
                .andExpect(redirectedUrl("/admin/account/index"));
        assertEquals(hash, accountRepository.findById("gv_moi").orElseThrow().getPassword());
        assertEquals("STUDENT", accountRepository.findById("gv_moi").orElseThrow().getRole());

        mvc.perform(post("/admin/account/toggle/gv_moi").session(admin)).andExpect(flash().attribute("successKey", "admin.account.toggled"));
        assertFalse(accountRepository.findById("gv_moi").orElseThrow().getActive());
        mvc.perform(post("/admin/account/delete/gv_moi").session(admin)).andExpect(flash().attribute("successKey", "admin.deleted"));
    }

    @Test
    void taiKhoan_khongTuKhoa_khongXoaTaiKhoanDaDatLich() throws Exception {
        mvc.perform(post("/admin/account/toggle/admin").session(admin)).andExpect(flash().attribute("errorKey", "admin.account.self"));
        mvc.perform(post("/admin/account/delete/minhlinh").session(admin)).andExpect(flash().attribute("errorKey", "admin.account.inUse"));
        mvc.perform(post("/admin/account/create").session(admin)
                        .param("username", "minhlinh").param("password", "").param("fullname", "X")
                        .param("email", "khoa.le@student.edu.vn").param("role", "STUDENT"))
                .andExpect(model().attributeHasFieldErrorCode("accountForm", "username", "account.username.exists"))
                .andExpect(model().attributeHasFieldErrorCode("accountForm", "password", "account.password.NotBlank"))
                .andExpect(model().attributeHasFieldErrorCode("accountForm", "email", "account.email.exists"));
    }

    // ===================== Lịch đặt =====================

    @Test
    void lichDat_locVaCapNhat() throws Exception {
        mvc.perform(get("/admin/booking/index").session(admin).param("status", "NEW"))
                .andExpect(model().attribute("page", hasProperty("totalElements", is(3L))));
        mvc.perform(get("/admin/booking/index").session(admin).param("consultantId", "1"))
                .andExpect(model().attribute("page", hasProperty("totalElements", is(4L))));

        mvc.perform(post("/admin/booking/status/6").session(admin).param("status", "CONFIRMED"))
                .andExpect(redirectedUrl("/admin/booking/detail/6"));
        assertEquals("CONFIRMED", bookingRepository.findById(6L).orElseThrow().getStatus());
        mvc.perform(post("/admin/booking/status/6").session(admin).param("status", "XYZ"))
                .andExpect(flash().attribute("errorKey", "admin.booking.statusInvalid"));

        mvc.perform(post("/admin/booking/paid/8").session(admin)).andExpect(redirectedUrl("/admin/booking/detail/6"));
        mvc.perform(get("/admin/booking/detail/6").session(admin)).andExpect(view().name("admin/booking/detail"));
    }

    // ===================== Báo cáo =====================

    @Test
    void baoCao_doanhThuTheoLoai() {
        List<CategoryRevenue> rows = reportRepository.revenueByCategory();
        assertEquals(4, rows.size());
        CategoryRevenue study = rows.get(0);   // doanh thu cao nhất
        assertEquals("STUDY", study.getCategoryId());
        assertEquals(1_600_000, study.getRevenue(), 0.01);
        assertEquals(3, study.getSessions());
        assertEquals(750_000, study.getMaxPrice(), 0.01);
        assertEquals(250_000, study.getMinPrice(), 0.01);
        assertEquals(533_333.33, study.getAvgPrice(), 0.01);
        assertEquals(4_630_000, rows.stream().mapToDouble(CategoryRevenue::getRevenue).sum(), 0.01);
    }

    @Test
    void baoCao_topKhachHang_nativeSql() {
        List<TopCustomer> rows = reportRepository.topCustomers();
        assertEquals(3, rows.size());   // lịch #7 của khách chưa có tài khoản không tính
        assertEquals("minhlinh", rows.get(0).getUsername());
        assertEquals(3, rows.get(0).getBookingCount());
        assertEquals(2_200_000, rows.get(0).getTotalSpent(), 0.01);
        assertTrue(rows.get(0).getFirstBooking().isBefore(rows.get(0).getLastBooking()));
        assertEquals("mai", rows.get(2).getUsername());   // lịch #4 đã hủy không tính
        assertEquals(1, rows.get(2).getBookingCount());
    }

    @Test
    void baoCao_chuyenVienDuocDatNhieu_vaTrangBaoCao() throws Exception {
        List<ConsultantStat> rows = reportRepository.topConsultants();
        assertEquals(1, rows.get(0).getConsultantId());
        assertEquals(3, rows.get(0).getSessions());
        assertEquals(1_350_000, rows.get(0).getRevenue(), 0.01);
        assertEquals(2, rows.get(1).getConsultantId());   // cùng 2 lượt, doanh thu cao hơn đứng trước

        mvc.perform(get("/admin/report/index").session(admin))
                .andExpect(view().name("admin/report/index"))
                .andExpect(model().attribute("totalSessions", 11L));
        mvc.perform(get("/admin/report/index").session(TestSessions.student()))
                .andExpect(redirectedUrl("/auth/access-denied"));
    }
}
