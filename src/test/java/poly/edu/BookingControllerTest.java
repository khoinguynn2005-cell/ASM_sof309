package poly.edu;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockMultipartHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;
import poly.edu.entity.Booking;
import poly.edu.repository.BookingRepository;
import poly.edu.service.FileStorageService;

import java.nio.file.Files;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasProperty;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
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
 * Kiểm tra form đặt lịch: data binding, validation phía server, upload, PRG (MVC-05, MVC-06).
 * File upload trong test được lưu vào target/test-uploads (không lẫn với uploads/ thật).
 */
@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = "app.upload.dir=target/test-uploads")
@Transactional   // mọi test tự rollback: lịch tạo trong test không ở lại database, test khác vẫn thấy 8 lịch
class BookingControllerTest {

    @Autowired MockMvc mvc;
    @Autowired BookingRepository bookingRepository;
    @Autowired FileStorageService fileStorageService;

    /**
     * Request POST multipart: dữ liệu HỢP LỆ, ghi đè bằng các cặp (tên, giá trị) truyền vào.
     * Lưu ý: gọi .param("email", ...) 2 lần trên MockMvc sẽ THÊM giá trị thứ 2 chứ không thay thế,
     * nên phải gộp vào Map trước rồi mới tạo request.
     */
    private MockMultipartHttpServletRequestBuilder validRequest(String... overrides) {
        Map<String, String> params = new LinkedHashMap<>();
        params.put("fullName", "Nguyễn Văn Test");
        params.put("email", "test@student.edu.vn");
        params.put("phone", "0901234567");
        params.put("consultationPackageId", "1");
        params.put("consultantId", "1");
        params.put("preferredDate", LocalDate.now().plusDays(30).toString());   // ngoài khoảng ngày lịch mẫu
        params.put("preferredTime", "09:00-10:00");
        params.put("note", "Ghi chú test");
        for (int i = 0; i < overrides.length; i += 2) {
            params.put(overrides[i], overrides[i + 1]);
        }
        MockMultipartHttpServletRequestBuilder req = multipart("/booking/save");
        params.forEach(req::param);
        req.session(TestSessions.student());   // GĐ2: phải đăng nhập Student mới được đặt lịch
        return req;
    }

    @Test
    void moForm_tuTrangChiTiet_chonSanGoiVaChuyenVien() throws Exception {
        mvc.perform(get("/booking/form").session(TestSessions.student()).param("packageId", "1"))
                .andExpect(status().isOk())
                .andExpect(view().name("booking/form"))
                .andExpect(model().attribute("bookingForm", hasProperty("consultationPackageId", is(1))))
                .andExpect(model().attribute("bookingForm", hasProperty("consultantId", is(1))))
                .andExpect(model().attribute("timeSlots", hasSize(7)));
    }

    @Test
    void moForm_goiTamNgung_khongChonSan() throws Exception {
        mvc.perform(get("/booking/form").session(TestSessions.student()).param("packageId", "9"))
                .andExpect(model().attribute("bookingForm", hasProperty("consultationPackageId", nullValue())));
    }

    @Test
    void guiFormTrong_baoLoiTatCaFieldBatBuoc() throws Exception {
        mvc.perform(multipart("/booking/save").session(TestSessions.student()).param("preferredDate", ""))
                .andExpect(status().isOk())
                .andExpect(view().name("booking/form"))
                .andExpect(model().attributeHasFieldErrors("bookingForm",
                        "fullName", "email", "phone", "consultationPackageId",
                        "consultantId", "preferredDate", "preferredTime"))
                .andExpect(content().string(containsString("Vui lòng kiểm tra lại")))   // lỗi tổng quát đầu form
                .andExpect(content().string(containsString("Vui lòng nhập họ tên")));
    }

    @Test
    void nhapSaiDinhDang_baoLoiDungField_vaGiuDuLieuDaNhap() throws Exception {
        mvc.perform(validRequest(
                        "email", "abc",
                        "phone", "12345",
                        "preferredDate", LocalDate.now().minusDays(1).toString(),
                        "note", "x".repeat(256)))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrorCode("bookingForm", "email", "Pattern"))
                .andExpect(model().attributeHasFieldErrorCode("bookingForm", "phone", "Pattern"))
                .andExpect(model().attributeHasFieldErrorCode("bookingForm", "preferredDate", "FutureOrPresent"))
                .andExpect(model().attributeHasFieldErrorCode("bookingForm", "note", "Size"))
                // Dữ liệu đã nhập không bị mất
                .andExpect(model().attribute("bookingForm", hasProperty("fullName", is("Nguyễn Văn Test"))))
                .andExpect(content().string(containsString("value=\"Nguyễn Văn Test\"")))
                .andExpect(content().string(containsString("Email không đúng định dạng")));
    }

    @Test
    void nhapSaiKieuNgay_baoLoiTypeMismatch() throws Exception {
        mvc.perform(validRequest("preferredDate", "abc"))
                .andExpect(model().attributeHasFieldErrorCode("bookingForm", "preferredDate", "typeMismatch"))
                .andExpect(content().string(containsString("Ngày mong muốn không hợp lệ")));
    }

    @Test
    void goiTamNgung_hoacKhungGioLa_biTuChoi() throws Exception {
        mvc.perform(validRequest("consultationPackageId", "9", "preferredTime", "23:00-24:00"))
                .andExpect(model().attributeHasFieldErrorCode("bookingForm", "consultationPackageId", "booking.package.invalid"))
                .andExpect(model().attributeHasFieldErrorCode("bookingForm", "preferredTime", "booking.preferredTime.invalid"));
    }

    @Test
    void fileSaiDinhDang_biTuChoi() throws Exception {
        MockMultipartFile exe = new MockMultipartFile("attachment", "virus.exe", "application/octet-stream", new byte[]{1, 2});
        mvc.perform(validRequest().file(exe))
                .andExpect(view().name("booking/form"))
                .andExpect(model().attributeHasFieldErrorCode("bookingForm", "attachment", "booking.attachment.type"))
                // nhắc người dùng chọn lại file
                .andExpect(content().string(containsString("virus.exe")));
    }

    @Test
    void duLieuHopLe_luuDatabase_redirectVeDanhSach() throws Exception {
        long before = bookingRepository.count();
        MockMultipartFile pdf = new MockMultipartFile("attachment", "minh chung.pdf", "application/pdf", "PDF".getBytes());

        MvcResult result = mvc.perform(validRequest().file(pdf))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/booking/list"))                       // PRG: không trả view trực tiếp
                .andExpect(flash().attribute("savedBookingId", notNullValue()))
                .andReturn();

        assertEquals(before + 1, bookingRepository.count());
        Long id = (Long) result.getFlashMap().get("savedBookingId");
        Booking saved = bookingRepository.findById(id).orElseThrow();
        assertEquals("NEW", saved.getStatus());
        assertEquals(1, saved.getDetails().size());
        assertEquals(450_000, saved.getDetails().get(0).getPrice(), 0.001);   // giá tại thời điểm đặt
        assertNotNull(saved.getAttachment());
        assertTrue(saved.getAttachment().endsWith("_minh_chung.pdf"));
        assertTrue(Files.exists(fileStorageService.getUploadDirectory().resolve(saved.getAttachment())));
    }

    @Test
    void danhSachLichDat() throws Exception {
        mvc.perform(get("/booking/list").session(TestSessions.student()))
                .andExpect(status().isOk())
                .andExpect(view().name("booking/list"))
                .andExpect(model().attribute("bookings", hasSize(3)))   // minhlinh chỉ thấy 3 lịch của mình
                .andExpect(content().string(containsString("Đã xác nhận")));
    }

    @Test
    void getSave_chuyenVeForm() throws Exception {
        mvc.perform(get("/booking/save").session(TestSessions.student()))
                .andExpect(redirectedUrl("/booking/form"));
    }
}
