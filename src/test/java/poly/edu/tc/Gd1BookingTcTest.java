package poly.edu.tc;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockMultipartHttpServletRequestBuilder;
import poly.edu.TestSessions;
import poly.edu.entity.Booking;
import poly.edu.entity.ConsultationPackage;
import poly.edu.repository.BookingRepository;
import poly.edu.service.FileStorageService;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasProperty;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

/**
 * Test case GĐ1 của BookingController (form đặt nhanh 1 gói). Ở GĐ2 phải đăng nhập STUDENT (minhlinh).
 * TC-BOOK-40 (file 11MB vượt giới hạn của Tomcat) nằm ở {@link Gd1UploadLimitTcTest} vì MockMvc không giới hạn kích thước.
 */
@DisplayName("GĐ1 – Đặt lịch nhanh (/booking/form)")
class Gd1BookingTcTest extends TcSupport {

    private static final String FORM = "bookingForm";
    // v3: H+30 nằm ngoài khoảng ngày của lịch mẫu (tối đa ngày reset + 14) -> không bao giờ trùng lịch mẫu.
    // (Bản cũ dùng H+3: nếu DB reset trước 2 ngày thì H+3 trùng lịch mẫu #5 và các test "đặt hợp lệ" fail oan.)
    private static final String D30 = LocalDate.now().plusDays(30).toString();

    @Autowired BookingRepository bookingRepository;
    @Autowired FileStorageService fileStorageService;

    /** Request hợp lệ (gói 1, CV1, H+30, 09:00-10:00), ghi đè bằng các cặp (tên, giá trị). */
    private MockMultipartHttpServletRequestBuilder save(String... overrides) {
        Map<String, String> p = new LinkedHashMap<>();
        p.put("fullName", "Nguyễn Văn A");
        p.put("email", "a@gmail.com");
        p.put("phone", "0901234567");
        p.put("consultationPackageId", "1");
        p.put("consultantId", "1");
        p.put("preferredDate", D30);
        p.put("preferredTime", "09:00-10:00");
        for (int i = 0; i < overrides.length; i += 2) {
            p.put(overrides[i], overrides[i + 1]);
        }
        MockMultipartHttpServletRequestBuilder req = multipart("/booking/save");
        p.forEach(req::param);
        req.session(TestSessions.student());
        return req;
    }

    private ResultActions expectSaved(MockMultipartHttpServletRequestBuilder req) throws Exception {
        long before = bookingRepository.count();
        ResultActions actions = mvc.perform(req).andExpect(redirectedUrl("/booking/list"));
        assertEquals(before + 1, bookingRepository.count());
        return actions;
    }

    private ResultActions expectFieldError(MockMultipartHttpServletRequestBuilder req, String field, String code) throws Exception {
        long before = bookingRepository.count();
        ResultActions actions = mvc.perform(req)
                .andExpect(status().isOk())
                .andExpect(view().name("booking/form"))
                .andExpect(model().attributeHasFieldErrorCode(FORM, field, code));
        assertEquals(before, bookingRepository.count());
        return actions;
    }

    private Booking savedBooking(ResultActions actions) {
        Long id = (Long) actions.andReturn().getFlashMap().get("savedBookingId");
        return bookingRepository.findWithDetailsById(id).orElseThrow();
    }

    private static MockMultipartFile file(String name, int size) {
        return new MockMultipartFile("attachment", name, "application/pdf", new byte[size]);
    }

    // ============================ form ============================

    @Test
    @DisplayName("TC-BOOK-01: Mở form: ngày mai, 11 gói, 6 chuyên viên, 7 khung giờ, điền sẵn họ tên/email")
    void book01() throws Exception {
        MvcResult r = mvc.perform(get("/booking/form").session(TestSessions.student()))
                .andExpect(status().isOk())
                .andExpect(view().name("booking/form"))
                .andExpect(model().attribute(FORM, hasProperty("preferredDate", is(LocalDate.now().plusDays(1)))))
                .andExpect(model().attribute(FORM, hasProperty("fullName", is("Nguyễn Minh Linh"))))
                .andExpect(model().attribute(FORM, hasProperty("email", is("minhlinh@student.edu.vn"))))
                .andExpect(model().attribute("packages", hasSize(11)))
                .andExpect(model().attribute("consultants", hasSize(6)))
                .andExpect(model().attribute("timeSlots", hasSize(7)))
                .andReturn();
        List<ConsultationPackage> packages = modelOf(r, "packages");
        assertTrue(packages.stream().noneMatch(p -> p.getId() == 9));
    }

    @Test
    @DisplayName("TC-BOOK-02: packageId=1 -> chọn sẵn gói 1 + chuyên viên 1")
    void book02() throws Exception {
        mvc.perform(get("/booking/form").session(TestSessions.student()).param("packageId", "1"))
                .andExpect(model().attribute(FORM, hasProperty("consultationPackageId", is(1))))
                .andExpect(model().attribute(FORM, hasProperty("consultantId", is(1))));
    }

    @Test
    @DisplayName("TC-BOOK-03: packageId=9 (tạm ngừng) -> không chọn sẵn")
    void book03() throws Exception {
        mvc.perform(get("/booking/form").session(TestSessions.student()).param("packageId", "9"))
                .andExpect(model().attribute(FORM, hasProperty("consultationPackageId", nullValue())));
    }

    @Test
    @DisplayName("TC-BOOK-04: packageId=999 -> form trống, không lỗi")
    void book04() throws Exception {
        mvc.perform(get("/booking/form").session(TestSessions.student()).param("packageId", "999"))
                .andExpect(status().isOk())
                .andExpect(model().attribute(FORM, hasProperty("consultationPackageId", nullValue())));
    }

    @Test
    @Tag("bug")
    @DisplayName("TC-BOOK-05: packageId=abc -> không lỗi 400, form trống (BUG-01)")
    void book05() throws Exception {
        mvc.perform(get("/booking/form").session(TestSessions.student()).param("packageId", "abc"))
                .andExpect(status().isOk())
                .andExpect(model().attribute(FORM, hasProperty("consultationPackageId", nullValue())));
    }

    @Test
    @DisplayName("TC-BOOK-06: GET /booking/save -> về form")
    void book06() throws Exception {
        mvc.perform(get("/booking/save").session(TestSessions.student())).andExpect(redirectedUrl("/booking/form"));
    }

    // ============================ save: luồng chính ============================

    @Test
    @Tag("smoke")
    @DisplayName("TC-BOOK-07: Đặt lịch hợp lệ -> lịch NEW, giá 450.000, gắn tài khoản")
    void book07() throws Exception {
        ResultActions actions = expectSaved(save()).andExpect(flash().attribute("savedBookingId", notNullValue()));
        assertEquals(9, bookingRepository.count());
        Booking b = savedBooking(actions);
        assertEquals("NEW", b.getStatus());
        assertEquals(450_000, b.getDetails().get(0).getPrice(), 0.001);
        assertFalse(b.getDetails().get(0).getPaid());
        assertNull(b.getAttachment());
        assertEquals("minhlinh", b.getAccount().getUsername());
    }

    @Test
    @DisplayName("TC-BOOK-08: Đặt lịch kèm cv.pdf -> file lưu với tên <uuid>_cv.pdf")
    void book08() throws Exception {
        Booking b = savedBooking(expectSaved(save().file(file("cv.pdf", 100 * 1024))));
        assertTrue(b.getAttachment().endsWith("_cv.pdf"));
        assertTrue(Files.exists(fileStorageService.getUploadDirectory().resolve(b.getAttachment())));
    }

    @Test
    @DisplayName("TC-BOOK-09: Gửi form trống -> lỗi 7 trường bắt buộc")
    void book09() throws Exception {
        long before = bookingRepository.count();
        mvc.perform(multipart("/booking/save").session(TestSessions.student()).param("preferredDate", ""))
                .andExpect(view().name("booking/form"))
                .andExpect(model().attributeHasFieldErrors(FORM, "fullName", "email", "phone",
                        "consultationPackageId", "consultantId", "preferredDate", "preferredTime"))
                .andExpect(content().string(containsString("Vui lòng kiểm tra lại 7 thông tin")));
        assertEquals(before, bookingRepository.count());
    }

    @Test
    @DisplayName("TC-BOOK-10: SĐT sai -> chỉ lỗi SĐT, giữ dữ liệu đã nhập")
    void book10() throws Exception {
        expectFieldError(save("phone", "123"), "phone", "Pattern")
                .andExpect(model().errorCount(1))
                .andExpect(content().string(containsString("value=\"Nguyễn Văn A\"")))
                .andExpect(content().string(containsString("value=\"a@gmail.com\"")));
    }

    // ============================ save: họ tên, email ============================

    @Test
    @DisplayName("TC-BOOK-11: Họ tên toàn khoảng trắng -> lỗi bắt buộc")
    void book11() throws Exception {
        expectFieldError(save("fullName", "   "), "fullName", "NotBlank")
                .andExpect(content().string(containsString("Vui lòng nhập họ tên")));
    }

    @Test
    @DisplayName("TC-BOOK-12: Họ tên 100 ký tự -> lưu")
    void book12() throws Exception {
        expectSaved(save("fullName", "A".repeat(100)));
    }

    @Test
    @DisplayName("TC-BOOK-13: Họ tên 101 ký tự -> lỗi tối đa 100")
    void book13() throws Exception {
        expectFieldError(save("fullName", "A".repeat(101)), "fullName", "Size")
                .andExpect(content().string(containsString("Họ tên tối đa 100 ký tự")));
    }

    @Test
    @DisplayName("TC-BOOK-14: Email 'abc' -> sai định dạng")
    void book14() throws Exception {
        expectFieldError(save("email", "abc"), "email", "Pattern")
                .andExpect(content().string(containsString("Email không đúng định dạng")));
    }

    @Test
    @Tag("bug")
    @DisplayName("TC-BOOK-15: Email 'a@b' (thiếu tên miền) -> sai định dạng (BUG-03)")
    void book15() throws Exception {
        expectFieldError(save("email", "a@b"), "email", "Pattern");
    }

    @Test
    @DisplayName("TC-BOOK-16: Email 101 ký tự đúng định dạng -> lỗi tối đa 100")
    void book16() throws Exception {
        expectFieldError(save("email", "a".repeat(91) + "@gmail.com"), "email", "Size");
    }

    // ============================ save: SĐT ============================

    @Test
    @DisplayName("TC-BOOK-17: SĐT 9 số -> lỗi")
    void book17() throws Exception {
        expectFieldError(save("phone", "090123456"), "phone", "Pattern")
                .andExpect(content().string(containsString("Số điện thoại phải gồm 10-11 chữ số")));
    }

    @Test
    @DisplayName("TC-BOOK-18: SĐT 10 số -> lưu")
    void book18() throws Exception {
        expectSaved(save("phone", "0901234567"));
    }

    @Test
    @DisplayName("TC-BOOK-19: SĐT 11 số -> lưu")
    void book19() throws Exception {
        expectSaved(save("phone", "09012345678"));
    }

    @Test
    @DisplayName("TC-BOOK-20: SĐT 12 số -> lỗi")
    void book20() throws Exception {
        expectFieldError(save("phone", "090123456789"), "phone", "Pattern");
    }

    @Test
    @DisplayName("TC-BOOK-21a: SĐT có chữ -> lỗi")
    void book21a() throws Exception {
        expectFieldError(save("phone", "09012a4567"), "phone", "Pattern");
    }

    @Test
    @DisplayName("TC-BOOK-21b: SĐT có khoảng trắng -> lỗi")
    void book21b() throws Exception {
        expectFieldError(save("phone", "090 123 4567"), "phone", "Pattern");
    }

    @Test
    @DisplayName("TC-BOOK-21c: SĐT có +84 -> lỗi")
    void book21c() throws Exception {
        expectFieldError(save("phone", "+84901234567"), "phone", "Pattern");
    }

    // ============================ save: gói, chuyên viên ============================

    @Test
    @DisplayName("TC-BOOK-22: Gói tạm ngừng (sửa HTML) -> lỗi gói")
    void book22() throws Exception {
        expectFieldError(save("consultationPackageId", "9"), "consultationPackageId", "booking.package.invalid")
                .andExpect(content().string(containsString("Gói tư vấn không tồn tại hoặc đang tạm ngừng")));
    }

    @Test
    @DisplayName("TC-BOOK-23: Gói 999 -> lỗi gói")
    void book23() throws Exception {
        expectFieldError(save("consultationPackageId", "999"), "consultationPackageId", "booking.package.invalid");
    }

    @Test
    @DisplayName("TC-BOOK-24: Chuyên viên 999 -> lỗi chuyên viên")
    void book24() throws Exception {
        expectFieldError(save("consultantId", "999"), "consultantId", "booking.consultant.invalid")
                .andExpect(content().string(containsString("Chuyên viên không tồn tại hoặc đang tạm ngừng")));
    }

    @Test
    @DisplayName("TC-BOOK-25: Gói 1 + chuyên viên 3 (khác chuyên viên phụ trách) -> lưu (Cần làm rõ Q3)")
    void book25() throws Exception {
        expectSaved(save("consultantId", "3"));
    }

    // ============================ save: ngày, giờ ============================

    @Test
    @DisplayName("TC-BOOK-26: Ngày hôm qua -> lỗi ngày quá khứ")
    void book26() throws Exception {
        expectFieldError(save("preferredDate", LocalDate.now().minusDays(1).toString()), "preferredDate", "FutureOrPresent")
                .andExpect(content().string(containsString("Không được chọn ngày trong quá khứ")));
    }

    @Test
    @DisplayName("TC-BOOK-27: Ngày hôm nay -> lưu")
    void book27() throws Exception {
        expectSaved(save("preferredDate", LocalDate.now().toString()));
    }

    @Test
    @DisplayName("TC-BOOK-28: Ngày sai định dạng dd/MM/yyyy -> lỗi ngày không hợp lệ")
    void book28() throws Exception {
        expectFieldError(save("preferredDate", "25/11/2026"), "preferredDate", "typeMismatch")
                .andExpect(content().string(containsString("Ngày mong muốn không hợp lệ")));
    }

    @Test
    @DisplayName("TC-BOOK-29: Khung giờ 12:00-13:00 (không có trong danh sách) -> lỗi")
    void book29() throws Exception {
        expectFieldError(save("preferredTime", "12:00-13:00"), "preferredTime", "booking.preferredTime.invalid")
                .andExpect(content().string(containsString("Khung giờ không hợp lệ")));
    }

    @Test
    @DisplayName("TC-BOOK-30a: Khung giờ đầu 08:00-09:00 -> lưu")
    void book30a() throws Exception {
        expectSaved(save("preferredTime", "08:00-09:00"));
    }

    @Test
    @DisplayName("TC-BOOK-30b: Khung giờ cuối 19:00-20:00 -> lưu")
    void book30b() throws Exception {
        expectSaved(save("preferredTime", "19:00-20:00"));
    }

    // ============================ save: ghi chú, trim ============================

    @Test
    @DisplayName("TC-BOOK-31a: Ghi chú 255 ký tự -> lưu")
    void book31a() throws Exception {
        expectSaved(save("note", "n".repeat(255)));
    }

    @Test
    @DisplayName("TC-BOOK-31b: Ghi chú 256 ký tự -> lỗi")
    void book31b() throws Exception {
        expectFieldError(save("note", "n".repeat(256)), "note", "Size")
                .andExpect(content().string(containsString("Ghi chú tối đa 255 ký tự")));
    }

    @Test
    @DisplayName("TC-BOOK-32: Ghi chú toàn khoảng trắng -> NULL; họ tên được trim")
    void book32() throws Exception {
        Booking b = savedBooking(expectSaved(save("note", "   ", "fullName", "  Nguyễn Văn A  ")));
        assertNull(b.getNote());
        assertEquals("Nguyễn Văn A", b.getFullName());
    }

    // ============================ save: file ============================

    @Test
    @DisplayName("TC-BOOK-33: File .exe -> lỗi định dạng")
    void book33() throws Exception {
        expectFieldError(save().file(file("virus.exe", 10)), "attachment", "booking.attachment.type")
                .andExpect(content().string(containsString("Chỉ nhận file PDF, JPG, PNG, DOC, DOCX")));
    }

    @Test
    @DisplayName("TC-BOOK-34: Đuôi viết hoa CV.PDF -> lưu")
    void book34() throws Exception {
        expectSaved(save().file(file("CV.PDF", 10)));
    }

    @Test
    @DisplayName("TC-BOOK-35: File không có đuôi -> lỗi định dạng")
    void book35() throws Exception {
        expectFieldError(save().file(file("readme", 10)), "attachment", "booking.attachment.type");
    }

    @Test
    @DisplayName("TC-BOOK-36a: File đúng 5MB -> lưu")
    void book36a() throws Exception {
        expectSaved(save().file(file("cv.pdf", 5 * 1024 * 1024)));
    }

    @Test
    @DisplayName("TC-BOOK-36b: File 5MB + 1 byte -> lỗi quá lớn")
    void book36b() throws Exception {
        expectFieldError(save().file(file("cv.pdf", 5 * 1024 * 1024 + 1)), "attachment", "booking.attachment.size")
                .andExpect(content().string(containsString("File quá lớn, tối đa 5MB")));
    }

    @Test
    @DisplayName("TC-BOOK-37a: Tên file ../../evil.pdf không thoát khỏi thư mục upload")
    void book37a() throws Exception {
        Booking b = savedBooking(expectSaved(save().file(file("../../evil.pdf", 10))));
        assertTrue(b.getAttachment().endsWith("_evil.pdf"));
        Path dir = fileStorageService.getUploadDirectory().toAbsolutePath().normalize();
        Path stored = dir.resolve(b.getAttachment()).toAbsolutePath().normalize();
        assertTrue(stored.startsWith(dir));
        assertTrue(Files.exists(stored));
    }

    @Test
    @DisplayName("TC-BOOK-37b: Tên file tiếng Việt có dấu cách -> <uuid>_Minh_ch_ng.pdf")
    void book37b() throws Exception {
        Booking b = savedBooking(expectSaved(save().file(file("Minh chứng.pdf", 10))));
        assertTrue(b.getAttachment().endsWith("_Minh_ch_ng.pdf"));
    }

    @Test
    @DisplayName("TC-BOOK-42: File 8MB -> trả lại form, lỗi quá lớn, giữ dữ liệu")
    void book42() throws Exception {
        expectFieldError(save().file(file("cv.pdf", 8 * 1024 * 1024)), "attachment", "booking.attachment.size")
                .andExpect(content().string(containsString("value=\"Nguyễn Văn A\"")));
    }

    // ============================ PRG, list, khác ============================

    @Test
    @DisplayName("TC-BOOK-38: F5 trang danh sách không tạo thêm lịch, thông báo mất")
    void book38() throws Exception {
        MvcResult saved = expectSaved(save()).andReturn();
        long count = bookingRepository.count();
        mvc.perform(get("/booking/list").session(TestSessions.student()).flashAttrs(saved.getFlashMap()))
                .andExpect(model().attributeExists("savedBookingId"));
        mvc.perform(get("/booking/list").session(TestSessions.student()))   // F5
                .andExpect(model().attributeDoesNotExist("savedBookingId"));
        assertEquals(count, bookingRepository.count());
    }

    @Test
    @DisplayName("TC-BOOK-39: Danh sách lịch của minhlinh: #8, #3, #1")
    void book39() throws Exception {
        MvcResult r = mvc.perform(get("/booking/list").session(TestSessions.student()))
                .andExpect(status().isOk()).andExpect(view().name("booking/list")).andReturn();
        List<Booking> bookings = modelOf(r, "bookings");
        assertEquals(List.of(8L, 3L, 1L), bookings.stream().map(Booking::getId).toList());
    }

    @Test
    @DisplayName("TC-BOOK-41: Mã gói 'abc' -> lỗi gói không hợp lệ")
    void book41() throws Exception {
        expectFieldError(save("consultationPackageId", "abc"), "consultationPackageId", "typeMismatch")
                .andExpect(content().string(containsString("Gói tư vấn không hợp lệ")));
    }

    @Test
    @DisplayName("TC-BOOK-43: Họ tên 100 ký tự + khoảng trắng 2 đầu (Cần làm rõ Q2)")
    void book43() throws Exception {
        // Hành vi hiện tại: @Size kiểm tra chuỗi CHƯA trim (102 ký tự) -> báo lỗi. Chờ chủ sản phẩm trả lời Q2.
        expectFieldError(save("fullName", " " + "A".repeat(100) + " "), "fullName", "Size");
    }

    @Test
    @DisplayName("TC-BOOK-44: Chuyên viên đã có lịch cùng ngày giờ -> lỗi trùng lịch")
    void book44() throws Exception {
        // v3: tự tạo lịch có sẵn thay vì đoán ngày lịch mẫu #5 (H+5 tính theo ngày reset DB -> lệch ngày là fail oan)
        String day = LocalDate.now().plusDays(20).toString();
        expectSaved(save("preferredDate", day));                       // lần 1: CV1, H+20, 09:00-10:00 -> lưu được
        expectFieldError(save("preferredDate", day), "preferredTime", "booking.slot.taken")   // lần 2: y hệt -> trùng
                .andExpect(content().string(containsString("Chuyên viên đã có lịch vào ngày và khung giờ này")));
    }

    @Test
    @DisplayName("TC-BOOK-45: Ô ngày có min = hôm nay")
    void book45() throws Exception {
        mvc.perform(get("/booking/form").session(TestSessions.student()))
                .andExpect(content().string(containsString("min=\"" + LocalDate.now() + "\"")));
    }
}
