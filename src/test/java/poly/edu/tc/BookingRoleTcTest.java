package poly.edu.tc;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MvcResult;
import poly.edu.TestSessions;
import poly.edu.entity.Booking;
import poly.edu.entity.BookingDetail;
import poly.edu.repository.BookingDetailRepository.MyPackageView;
import poly.edu.repository.BookingRepository;

import java.time.LocalDate;
import java.util.List;

import static org.hamcrest.Matchers.hasProperty;
import static org.hamcrest.Matchers.is;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Test case GĐ2: xem / hủy lịch theo vai trò, gói đã đặt, file minh chứng, lịch tư vấn của chuyên viên. */
@DisplayName("GĐ2 – Lịch đặt theo vai trò & lịch tư vấn")
class BookingRoleTcTest extends TcSupport {

    @Autowired BookingRepository bookingRepository;

    private List<Long> bookingIds(MockHttpSession s) throws Exception {
        List<Booking> list = modelOf(mvc.perform(get("/booking/list").session(s)).andReturn(), "bookings");
        return list.stream().map(Booking::getId).toList();
    }

    private List<BookingDetail> schedule(MockHttpSession s, String... params) throws Exception {
        var req = get("/consultant/schedule").session(s);
        for (int i = 0; i < params.length; i += 2) {
            req.param(params[i], params[i + 1]);
        }
        return modelOf(mvc.perform(req).andReturn(), "details");
    }

    // ============================ BKG ============================

    @Test
    @Tag("smoke")
    @DisplayName("TC-BKG-01: STUDENT chỉ thấy lịch của mình: #8, #3, #1")
    void bkg01() throws Exception {
        assertEquals(List.of(8L, 3L, 1L), bookingIds(TestSessions.student()));
    }

    @Test
    @DisplayName("TC-BKG-02: CONSULTANT thấy lịch có buổi của mình: #8, #5, #4, #1")
    void bkg02() throws Exception {
        assertEquals(List.of(8L, 5L, 4L, 1L), bookingIds(TestSessions.consultant()));
    }

    @Test
    @DisplayName("TC-BKG-03: ADMIN thấy tất cả 8 lịch")
    void bkg03() throws Exception {
        assertEquals(8, bookingIds(TestSessions.admin()).size());
    }

    @Test
    @DisplayName("TC-BKG-04: STUDENT xem lịch của mình được, của người khác -> 404")
    void bkg04() throws Exception {
        mvc.perform(get("/booking/detail/1").session(TestSessions.student())).andExpect(status().isOk());
        mvc.perform(get("/booking/detail/2").session(TestSessions.student())).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("TC-BKG-05: CONSULTANT xem lịch không liên quan -> 404")
    void bkg05() throws Exception {
        mvc.perform(get("/booking/detail/2").session(TestSessions.consultant())).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("TC-BKG-06: Hủy lịch CONFIRMED của mình -> CANCELLED")
    void bkg06() throws Exception {
        mvc.perform(post("/booking/cancel/3").session(TestSessions.student()))
                .andExpect(flash().attribute("successKey", "booking.cancel.success"));
        assertEquals("CANCELLED", bookingRepository.findById(3L).orElseThrow().getStatus());
    }

    @Test
    @DisplayName("TC-BKG-07: Hủy lịch đã DONE -> không cho hủy")
    void bkg07() throws Exception {
        mvc.perform(post("/booking/cancel/1").session(TestSessions.student()))
                .andExpect(flash().attribute("errorKey", "booking.cancel.notAllowed"));
        assertEquals("DONE", bookingRepository.findById(1L).orElseThrow().getStatus());
    }

    @Test
    @DisplayName("TC-BKG-08: Hủy lịch của người khác -> không tìm thấy, lịch không đổi")
    void bkg08() throws Exception {
        mvc.perform(post("/booking/cancel/5").session(TestSessions.student()))
                .andExpect(flash().attribute("errorKey", "booking.notFound"));
        assertEquals("CONFIRMED", bookingRepository.findById(5L).orElseThrow().getStatus());
    }

    @Test
    @DisplayName("TC-BKG-09: Gói đã từng đặt của minhlinh: 1, 10, 7, 8, 6")
    void bkg09() throws Exception {
        List<MyPackageView> packages = modelOf(mvc.perform(get("/booking/my-packages").session(TestSessions.student())).andReturn(), "packages");
        assertEquals(List.of(1, 6, 7, 8, 10), packages.stream().map(MyPackageView::getPackageId).sorted().toList());
    }

    @Test
    @DisplayName("TC-BKG-10: Tải file minh chứng: chủ lịch được, người khác -> 404")
    void bkg10() throws Exception {
        MockMultipartFile pdf = new MockMultipartFile("attachment", "minhchung.pdf", "application/pdf", "PDF".getBytes());
        MvcResult saved = mvc.perform(multipart("/booking/save").file(pdf).session(TestSessions.student())
                        .param("fullName", "Nguyễn Minh Linh").param("email", "minhlinh@student.edu.vn").param("phone", "0901234567")
                        .param("consultationPackageId", "2").param("consultantId", "1")
                        .param("preferredDate", LocalDate.now().plusDays(25).toString()).param("preferredTime", "10:00-11:00"))
                .andReturn();
        Long id = (Long) saved.getFlashMap().get("savedBookingId");
        mvc.perform(get("/booking/attachment/" + id).session(TestSessions.student())).andExpect(status().isOk());
        mvc.perform(get("/booking/attachment/" + id).session(TestSessions.otherStudent())).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("TC-BKG-11: Form đặt nhanh điền sẵn thông tin tài khoản")
    void bkg11() throws Exception {
        mvc.perform(get("/booking/form").session(TestSessions.student()))
                .andExpect(model().attribute("bookingForm", hasProperty("fullName", is("Nguyễn Minh Linh"))))
                .andExpect(model().attribute("bookingForm", hasProperty("email", is("minhlinh@student.edu.vn"))));
    }

    // ============================ SCH ============================

    @Test
    @DisplayName("TC-SCH-01: Consultant xem buổi sắp tới: buổi của lịch #5, #8 chưa qua")
    void sch01() throws Exception {
        // v3: đọc ngày thật của buổi CV1 trong lịch mẫu #5, #8 từ DB (không tự tính H+5, H+14 theo hôm nay)
        // rồi chỉ giữ buổi từ hôm nay trở đi -> đúng dù DB reset ngày nào
        LocalDate today = LocalDate.now();
        List<LocalDate> expected = List.of(5L, 8L).stream()
                .map(id -> bookingRepository.findWithDetailsById(id).orElseThrow().getFirstSessionDate())
                .filter(d -> !d.isBefore(today))
                .sorted().toList();
        List<BookingDetail> details = schedule(TestSessions.consultant());
        assertEquals(expected, details.stream().map(BookingDetail::getPreferredDate).sorted().toList());
    }

    @Test
    @DisplayName("TC-SCH-02: Consultant xem cả buổi đã qua: 4 buổi")
    void sch02() throws Exception {
        assertEquals(4, schedule(TestSessions.consultant(), "scope", "all").size());
    }

    @Test
    @DisplayName("TC-SCH-03: Admin xem tất cả 12 buổi, lọc chuyên viên 2 còn 2 buổi")
    void sch03() throws Exception {
        assertEquals(12, schedule(TestSessions.admin(), "scope", "all").size());
        assertEquals(2, schedule(TestSessions.admin(), "scope", "all", "consultantId", "2").size());
    }

    @Test
    @DisplayName("TC-SCH-04: Consultant cố lọc chuyên viên khác -> vẫn chỉ thấy buổi của mình")
    void sch04() throws Exception {
        List<BookingDetail> details = schedule(TestSessions.consultant(), "scope", "all", "consultantId", "2");
        assertEquals(4, details.size());
        assertEquals(List.of(1), details.stream().map(d -> d.getConsultant().getId()).distinct().toList());
    }
}
