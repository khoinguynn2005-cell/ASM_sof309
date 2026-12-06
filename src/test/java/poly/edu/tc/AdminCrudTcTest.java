package poly.edu.tc;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import poly.edu.TestSessions;
import poly.edu.entity.Booking;
import poly.edu.entity.BookingDetail;
import poly.edu.entity.ConsultationPackage;
import poly.edu.repository.AccountRepository;
import poly.edu.repository.BookingRepository;
import poly.edu.repository.ConsultantRepository;
import poly.edu.repository.ConsultationCategoryRepository;
import poly.edu.repository.ConsultationPackageRepository;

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

/** Test case GĐ2: 5 trang CRUD quản trị (loại, gói, chuyên viên, tài khoản, lịch đặt). */
@DisplayName("GĐ2 – Quản trị (CRUD)")
class AdminCrudTcTest extends TcSupport {

    @Autowired ConsultationCategoryRepository categoryRepository;
    @Autowired ConsultationPackageRepository packageRepository;
    @Autowired ConsultantRepository consultantRepository;
    @Autowired AccountRepository accountRepository;
    @Autowired BookingRepository bookingRepository;

    private final MockHttpSession admin = TestSessions.admin();

    private ResultActions createCategory(String id, String name) throws Exception {
        return mvc.perform(post("/admin/category/create").session(admin).param("id", id).param("name", name));
    }

    /** Tạo gói hợp lệ, trả về id (redirect /admin/package/edit/{id}). */
    private Integer createPackage(String duration, MockMultipartFile image) throws Exception {
        var req = multipart("/admin/package/create").session(admin)
                .param("name", "Gói thử nghiệm").param("categoryId", "CAREER").param("consultantId", "6")
                .param("price", "550000").param("duration", duration).param("active", "true");
        if (image != null) {
            req.file(image);
        }
        MvcResult r = mvc.perform(req).andExpect(status().is3xxRedirection()).andReturn();
        return Integer.valueOf(redirectId(r));
    }

    private ResultActions createPackageWithDuration(String duration) throws Exception {
        return mvc.perform(multipart("/admin/package/create").session(admin)
                .param("name", "Gói biên " + duration).param("categoryId", "CAREER")
                .param("price", "550000").param("duration", duration).param("active", "true"));
    }

    private Integer createConsultant() throws Exception {
        mvc.perform(multipart("/admin/consultant/create").session(admin)
                        .param("fullName", "Chuyên Viên Thử").param("email", "cv.thu@careerpath.vn")
                        .param("specialty", "Thử nghiệm").param("active", "true"))
                .andExpect(redirectedUrl("/admin/consultant/index"));
        return consultantRepository.findAllByOrderByFullNameAsc().stream()
                .filter(c -> "cv.thu@careerpath.vn".equals(c.getEmail())).findFirst().orElseThrow().getId();
    }

    private ResultActions createAccount(String username, String password, String email, String role) throws Exception {
        return mvc.perform(post("/admin/account/create").session(admin)
                .param("username", username).param("password", password).param("fullname", "Giảng viên mới")
                .param("email", email).param("role", role).param("active", "true"));
    }

    // ============================ Loại tư vấn ============================

    @Test
    @Tag("smoke")
    @DisplayName("TC-ADM-CAT-01: Thêm loại, mã chữ thường -> lưu mã in hoa")
    void cat01() throws Exception {
        createCategory("test_cat", "Loại thử").andExpect(redirectedUrl("/admin/category/index"));
        assertEquals("Loại thử", categoryRepository.findById("TEST_CAT").orElseThrow().getName());
    }

    @Test
    @DisplayName("TC-ADM-CAT-02: Mã loại trùng")
    void cat02() throws Exception {
        createCategory("TEST_CAT", "Loại thử");
        createCategory("TEST_CAT", "Khác").andExpect(model().attributeHasFieldErrorCode("categoryForm", "id", "admin.category.id.exists"));
    }

    @Test
    @DisplayName("TC-ADM-CAT-03: Mã 1 ký tự lỗi, 2 ký tự lưu, 21 ký tự lỗi")
    void cat03() throws Exception {
        createCategory("A", "Biên 1").andExpect(model().attributeHasFieldErrorCode("categoryForm", "id", "Pattern"));
        createCategory("AB", "Biên 2").andExpect(redirectedUrl("/admin/category/index"));
        createCategory("A".repeat(21), "Biên 21").andExpect(model().attributeHasFieldErrorCode("categoryForm", "id", "Pattern"));
        assertTrue(categoryRepository.existsById("AB"));
    }

    @Test
    @DisplayName("TC-ADM-CAT-04: Tên loại trùng")
    void cat04() throws Exception {
        createCategory("NEW_CAT", "Định hướng nghề nghiệp")
                .andExpect(model().attributeHasFieldErrorCode("categoryForm", "name", "admin.category.name.exists"));
    }

    @Test
    @DisplayName("TC-ADM-CAT-05: Sửa tên loại, mã giữ nguyên")
    void cat05() throws Exception {
        createCategory("TEST_CAT", "Loại thử");
        mvc.perform(post("/admin/category/update").session(admin).param("id", "TEST_CAT").param("name", "Loại đã sửa"))
                .andExpect(redirectedUrl("/admin/category/index"));
        assertEquals("Loại đã sửa", categoryRepository.findById("TEST_CAT").orElseThrow().getName());
    }

    @Test
    @DisplayName("TC-ADM-CAT-06: Xóa loại chưa có gói")
    void cat06() throws Exception {
        createCategory("TEST_CAT", "Loại thử");
        mvc.perform(post("/admin/category/delete/TEST_CAT").session(admin)).andExpect(flash().attribute("successKey", "admin.deleted"));
        assertFalse(categoryRepository.existsById("TEST_CAT"));
    }

    @Test
    @DisplayName("TC-ADM-CAT-07: Xóa loại còn gói -> không xóa được")
    void cat07() throws Exception {
        mvc.perform(post("/admin/category/delete/SKILL").session(admin)).andExpect(flash().attribute("errorKey", "admin.category.inUse"));
        assertTrue(categoryRepository.existsById("SKILL"));
    }

    // ============================ Gói tư vấn ============================

    @Test
    @DisplayName("TC-ADM-PKG-01: Lọc gói tạm ngừng -> gói 9")
    void pkg01() throws Exception {
        List<ConsultationPackage> list = modelOf(mvc.perform(get("/admin/package/index").session(admin).param("status", "inactive"))
                .andReturn(), "packages");
        assertEquals(List.of(9), list.stream().map(ConsultationPackage::getId).toList());
    }

    @Test
    @DisplayName("TC-ADM-PKG-02: Lọc theo loại SKILL -> 3 gói; không lọc 6 gói/trang, 2 trang")
    void pkg02() throws Exception {
        mvc.perform(get("/admin/package/index").session(admin).param("category", "SKILL"))
                .andExpect(model().attribute("page", hasProperty("totalElements", is(3L))));
        mvc.perform(get("/admin/package/index").session(admin))
                .andExpect(model().attribute("packages", hasSize(6)))
                .andExpect(model().attribute("page", hasProperty("totalPages", is(2))));
    }

    @Test
    @DisplayName("TC-ADM-PKG-03: Thêm gói có upload ảnh")
    void pkg03() throws Exception {
        Integer id = createPackage("60", new MockMultipartFile("imageFile", "anh goi.png", "image/png", new byte[]{1, 2, 3}));
        ConsultationPackage p = packageRepository.findById(id).orElseThrow();
        assertEquals("Gói thử nghiệm", p.getName());
        assertTrue(p.getImage().startsWith("/uploads/packages/") && p.getImage().endsWith("_anh_goi.png"), p.getImage());
    }

    @Test
    @DisplayName("TC-ADM-PKG-04: Thời lượng 14 lỗi, 15 lưu, 480 lưu, 481 lỗi")
    void pkg04() throws Exception {
        createPackageWithDuration("14").andExpect(model().attributeHasFieldErrors("packageForm", "duration"));
        createPackageWithDuration("15").andExpect(status().is3xxRedirection());
        createPackageWithDuration("480").andExpect(status().is3xxRedirection());
        createPackageWithDuration("481").andExpect(model().attributeHasFieldErrors("packageForm", "duration"));
    }

    @Test
    @DisplayName("TC-ADM-PKG-05: Dữ liệu sai -> lỗi ở tên, loại, giá, file; không lưu")
    void pkg05() throws Exception {
        long before = packageRepository.count();
        MockMultipartFile exe = new MockMultipartFile("imageFile", "x.exe", "application/octet-stream", new byte[]{1});
        mvc.perform(multipart("/admin/package/create").file(exe).session(admin)
                        .param("name", "").param("categoryId", "KHONG_CO").param("price", "-1").param("duration", "60"))
                .andExpect(model().attributeHasFieldErrors("packageForm", "name", "categoryId", "price", "imageFile"));
        assertEquals(before, packageRepository.count());
    }

    @Test
    @DisplayName("TC-ADM-PKG-06: Sửa gói, đổi loại, bỏ tick Đang mở")
    void pkg06() throws Exception {
        Integer id = createPackage("60", null);
        mvc.perform(multipart("/admin/package/update").session(admin).param("id", String.valueOf(id))
                        .param("name", "Gói đã sửa").param("categoryId", "STUDY").param("price", "600000")
                        .param("duration", "90").param("_active", "on"))
                .andExpect(redirectedUrl("/admin/package/edit/" + id));
        ConsultationPackage p = packageRepository.findById(id).orElseThrow();
        assertEquals("STUDY", p.getCategory().getId());
        assertFalse(p.getActive());
    }

    @Test
    @DisplayName("TC-ADM-PKG-07: Xóa gói đã có người đặt -> không xóa được")
    void pkg07() throws Exception {
        mvc.perform(post("/admin/package/delete/1").session(admin)).andExpect(flash().attribute("errorKey", "admin.package.inUse"));
        assertTrue(packageRepository.existsById(1));
    }

    @Test
    @DisplayName("TC-ADM-PKG-08: Xóa gói chưa ai đặt")
    void pkg08() throws Exception {
        Integer id = createPackage("60", null);
        mvc.perform(post("/admin/package/delete/" + id).session(admin)).andExpect(flash().attribute("successKey", "admin.deleted"));
        assertFalse(packageRepository.existsById(id));
    }

    // ============================ Chuyên viên ============================

    @Test
    @DisplayName("TC-ADM-CON-01: Lọc chuyên môn 'kỹ năng' -> CV4, CV5")
    void con01() throws Exception {
        List<poly.edu.entity.Consultant> list = modelOf(mvc.perform(get("/admin/consultant/index").session(admin)
                .param("specialty", "kỹ năng")).andReturn(), "consultants");
        assertEquals(List.of(4, 5), list.stream().map(poly.edu.entity.Consultant::getId).sorted().toList());
    }

    @Test
    @DisplayName("TC-ADM-CON-02: Thêm chuyên viên")
    void con02() throws Exception {
        Integer id = createConsultant();
        assertEquals("Chuyên Viên Thử", consultantRepository.findById(id).orElseThrow().getFullName());
    }

    @Test
    @DisplayName("TC-ADM-CON-03: Email chuyên viên trùng")
    void con03() throws Exception {
        mvc.perform(multipart("/admin/consultant/create").session(admin)
                        .param("fullName", "X").param("email", "tuan.nguyen@careerpath.vn"))
                .andExpect(model().attributeHasFieldErrorCode("consultantForm", "email", "account.email.exists"));
    }

    @Test
    @DisplayName("TC-ADM-CON-04: Gắn tài khoản đã gắn / không phải CONSULTANT")
    void con04() throws Exception {
        mvc.perform(multipart("/admin/consultant/create").session(admin)
                        .param("fullName", "X").param("email", "x.1@careerpath.vn").param("username", "nguyen"))
                .andExpect(model().attributeHasFieldErrorCode("consultantForm", "username", "admin.consultant.account.linked"));
        mvc.perform(multipart("/admin/consultant/create").session(admin)
                        .param("fullName", "X").param("email", "x.2@careerpath.vn").param("username", "minhlinh"))
                .andExpect(model().attributeHasFieldErrorCode("consultantForm", "username", "admin.consultant.account.invalid"));
    }

    @Test
    @DisplayName("TC-ADM-CON-05: Khóa rồi mở lại chuyên viên")
    void con05() throws Exception {
        Integer id = createConsultant();
        mvc.perform(post("/admin/consultant/toggle/" + id).session(admin));
        assertFalse(consultantRepository.findById(id).orElseThrow().getActive());
        mvc.perform(post("/admin/consultant/toggle/" + id).session(admin));
        assertTrue(consultantRepository.findById(id).orElseThrow().getActive());
    }

    @Test
    @DisplayName("TC-ADM-CON-06: Xóa chuyên viên đã có lịch -> không xóa được")
    void con06() throws Exception {
        mvc.perform(post("/admin/consultant/delete/1").session(admin)).andExpect(flash().attribute("errorKey", "admin.consultant.inUse"));
        assertTrue(consultantRepository.existsById(1));
    }

    // ============================ Tài khoản ============================

    @Test
    @DisplayName("TC-ADM-ACC-01: Tìm theo từ khóa 'student' -> 4 tài khoản")
    void acc01() throws Exception {
        mvc.perform(get("/admin/account/index").session(admin).param("keyword", "student"))
                .andExpect(model().attribute("accounts", hasSize(4)));
    }

    @Test
    @DisplayName("TC-ADM-ACC-02: Lọc vai trò CONSULTANT -> nguyen, tuan")
    void acc02() throws Exception {
        List<poly.edu.entity.Account> list = modelOf(mvc.perform(get("/admin/account/index").session(admin)
                .param("role", "CONSULTANT")).andReturn(), "accounts");
        assertEquals(List.of("nguyen", "tuan"), list.stream().map(poly.edu.entity.Account::getUsername).sorted().toList());
    }

    @Test
    @DisplayName("TC-ADM-ACC-03: Thêm tài khoản, mật khẩu BCrypt")
    void acc03() throws Exception {
        createAccount("gv_moi", "123456", "gv.moi@careerpath.vn", "CONSULTANT").andExpect(redirectedUrl("/admin/account/index"));
        assertTrue(accountRepository.findById("gv_moi").orElseThrow().getPassword().startsWith("$2"));
    }

    @Test
    @DisplayName("TC-ADM-ACC-04: Thêm thiếu mật khẩu, trùng username, trùng email")
    void acc04() throws Exception {
        createAccount("minhlinh", "", "khoa.le@student.edu.vn", "STUDENT")
                .andExpect(model().attributeHasFieldErrorCode("accountForm", "username", "account.username.exists"))
                .andExpect(model().attributeHasFieldErrorCode("accountForm", "password", "account.password.NotBlank"))
                .andExpect(model().attributeHasFieldErrorCode("accountForm", "email", "account.email.exists"));
    }

    @Test
    @DisplayName("TC-ADM-ACC-05: Sửa, để trống mật khẩu -> giữ mật khẩu cũ, đổi vai trò")
    void acc05() throws Exception {
        createAccount("gv_moi", "123456", "gv.moi@careerpath.vn", "CONSULTANT");
        String hash = accountRepository.findById("gv_moi").orElseThrow().getPassword();
        mvc.perform(post("/admin/account/update").session(admin)
                        .param("username", "gv_moi").param("password", "").param("fullname", "Đã sửa")
                        .param("email", "gv.moi@careerpath.vn").param("role", "STUDENT").param("active", "true"))
                .andExpect(redirectedUrl("/admin/account/index"));
        assertEquals(hash, accountRepository.findById("gv_moi").orElseThrow().getPassword());
        assertEquals("STUDENT", accountRepository.findById("gv_moi").orElseThrow().getRole());
    }

    @Test
    @DisplayName("TC-ADM-ACC-06: Admin tự khóa chính mình -> bị chặn")
    void acc06() throws Exception {
        mvc.perform(post("/admin/account/toggle/admin").session(admin)).andExpect(flash().attribute("errorKey", "admin.account.self"));
        assertTrue(accountRepository.findById("admin").orElseThrow().getActive());
    }

    @Test
    @DisplayName("TC-ADM-ACC-07: Xóa tài khoản đã đặt lịch -> không xóa được")
    void acc07() throws Exception {
        mvc.perform(post("/admin/account/delete/minhlinh").session(admin)).andExpect(flash().attribute("errorKey", "admin.account.inUse"));
        assertTrue(accountRepository.existsById("minhlinh"));
    }

    @Test
    @DisplayName("TC-ADM-ACC-08: Admin tự hạ quyền -> vẫn là ADMIN")
    void acc08() throws Exception {
        mvc.perform(post("/admin/account/update").session(admin)
                .param("username", "admin").param("password", "").param("fullname", "Quản trị viên")
                .param("email", "admin@careerpath.vn").param("role", "STUDENT").param("active", "true"));
        assertEquals("ADMIN", accountRepository.findById("admin").orElseThrow().getRole());
    }

    // ============================ Lịch đặt ============================

    @Test
    @DisplayName("TC-ADM-BKG-01: Lọc trạng thái NEW -> #6, #7, #8")
    void bkg01() throws Exception {
        List<Booking> list = modelOf(mvc.perform(get("/admin/booking/index").session(admin).param("status", "NEW")).andReturn(), "bookings");
        assertEquals(List.of(6L, 7L, 8L), list.stream().map(Booking::getId).sorted().toList());
    }

    @Test
    @DisplayName("TC-ADM-BKG-02: Lọc chuyên viên 1 -> 4 lịch")
    void bkg02() throws Exception {
        mvc.perform(get("/admin/booking/index").session(admin).param("consultantId", "1"))
                .andExpect(model().attribute("page", hasProperty("totalElements", is(4L))));
    }

    @Test
    @DisplayName("TC-ADM-BKG-03: Lọc ngày đặt = ngày đặt của lịch #8 (ngày reset DB) -> chỉ lịch #8")
    void bkg03() throws Exception {
        // v3: lọc theo ngày đặt THẬT của lịch #8 (= ngày reset DB), không giả định là hôm nay
        String bookedOn = bookingRepository.findById(8L).orElseThrow().getBookingDate().toString();
        List<Booking> list = modelOf(mvc.perform(get("/admin/booking/index").session(admin).param("from", bookedOn).param("to", bookedOn))
                .andReturn(), "bookings");
        assertEquals(List.of(8L), list.stream().map(Booking::getId).toList());
    }

    @Test
    @DisplayName("TC-ADM-BKG-04: Xác nhận lịch mới #6 -> CONFIRMED")
    void bkg04() throws Exception {
        mvc.perform(post("/admin/booking/status/6").session(admin).param("status", "CONFIRMED"))
                .andExpect(redirectedUrl("/admin/booking/detail/6"));
        assertEquals("CONFIRMED", bookingRepository.findById(6L).orElseThrow().getStatus());
    }

    @Test
    @DisplayName("TC-ADM-BKG-05: Trạng thái lạ -> báo lỗi, lịch không đổi")
    void bkg05() throws Exception {
        mvc.perform(post("/admin/booking/status/6").session(admin).param("status", "XYZ"))
                .andExpect(flash().attribute("errorKey", "admin.booking.statusInvalid"));
        assertEquals("NEW", bookingRepository.findById(6L).orElseThrow().getStatus());
    }

    @Test
    @DisplayName("TC-ADM-BKG-06: Đánh dấu đã thanh toán buổi gói 5 của lịch #6")
    void bkg06() throws Exception {
        Booking b6 = bookingRepository.findWithDetailsById(6L).orElseThrow();
        BookingDetail d = b6.getDetails().stream().filter(x -> x.getConsultationPackage().getId() == 5).findFirst().orElseThrow();
        mvc.perform(post("/admin/booking/paid/" + d.getId()).session(admin))
                .andExpect(redirectedUrl("/admin/booking/detail/6"))
                .andExpect(flash().attribute("successKey", "admin.booking.paidUpdated"));
        Booking after = bookingRepository.findWithDetailsById(6L).orElseThrow();
        assertTrue(after.getDetails().stream().filter(x -> x.getId().equals(d.getId())).findFirst().orElseThrow().getPaid());
    }
}
