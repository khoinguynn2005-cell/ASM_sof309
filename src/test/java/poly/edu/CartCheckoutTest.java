package poly.edu;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;
import poly.edu.dto.AuthUser;
import poly.edu.entity.Booking;
import poly.edu.repository.BookingRepository;
import poly.edu.service.SessionService;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.hamcrest.Matchers.anEmptyMap;
import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

/**
 * GĐ2 - Giỏ đặt lịch + checkout + lịch đặt theo vai trò (CART-01, BOOKING-01).
 * Dữ liệu theo database.sql; @Transactional: lịch tạo trong test tự rollback.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class CartCheckoutTest {

    @Autowired MockMvc mvc;
    @Autowired BookingRepository bookingRepository;

    private static final String FUTURE = LocalDate.now().plusDays(20).toString();

    /** Cập nhật gói thứ index trong giỏ: chuyên viên, ngày, giờ. */
    private void updateItem(MockHttpSession session, int index, int packageId, int consultantId, String date, String time)
            throws Exception {
        mvc.perform(post("/cart/update").session(session)
                .param("items[" + index + "].packageId", String.valueOf(packageId))
                .param("items[" + index + "].consultantId", String.valueOf(consultantId))
                .param("items[" + index + "].preferredDate", date)
                .param("items[" + index + "].preferredTime", time));
    }

    private static void loginAsStudent(MockHttpSession session) {
        session.setAttribute(SessionService.USER_KEY,
                new AuthUser("minhlinh", "Nguyễn Minh Linh", "minhlinh@student.edu.vn", "STUDENT"));
    }

    @Test
    void khach_themGoiVaoGio_khongTrung_khongNhanGoiTamNgung() throws Exception {
        MockHttpSession session = new MockHttpSession();
        mvc.perform(get("/cart/add/1").session(session))
                .andExpect(redirectedUrl("/cart/index"))
                .andExpect(flash().attribute("successKey", "cart.add.success"));
        mvc.perform(get("/cart/add/1").session(session)).andExpect(flash().attribute("errorKey", "cart.add.exists"));
        mvc.perform(get("/cart/add/9").session(session)).andExpect(flash().attribute("errorKey", "cart.add.invalid"));
        mvc.perform(get("/cart/index").session(session))
                .andExpect(view().name("cart/index"))
                .andExpect(model().attribute("cartCount", 1));
        // Mỗi session một giỏ riêng (CartService @SessionScope)
        mvc.perform(get("/cart/index").session(new MockHttpSession())).andExpect(model().attribute("cartCount", 0));
    }

    @Test
    void khach_bamCheckout_phaiDangNhap() throws Exception {
        MockHttpSession session = new MockHttpSession();
        mvc.perform(get("/cart/add/1").session(session));
        mvc.perform(get("/booking/checkout").session(session)).andExpect(redirectedUrl("/auth/login"));
    }

    @Test
    void checkout_taoMotBookingNhieuDetail_vaXoaGio() throws Exception {
        MockHttpSession session = new MockHttpSession();
        mvc.perform(get("/cart/add/2").session(session));
        mvc.perform(get("/cart/add/6").session(session));
        updateItem(session, 0, 2, 1, FUTURE, "08:00-09:00");
        updateItem(session, 1, 6, 5, FUTURE, "10:00-11:00");
        loginAsStudent(session);

        mvc.perform(get("/booking/checkout").session(session))
                .andExpect(status().isOk())
                .andExpect(model().attribute("problems", anEmptyMap()))
                .andExpect(model().attribute("total", 600_000.0));   // 350.000 + 250.000

        long before = bookingRepository.count();
        MvcResult result = mvc.perform(post("/booking/checkout").session(session)
                        .param("fullName", "Nguyễn Minh Linh").param("email", "minhlinh@student.edu.vn")
                        .param("phone", "0901234567").param("note", "Test checkout"))
                .andExpect(status().is3xxRedirection())
                .andReturn();

        assertEquals(before + 1, bookingRepository.count());
        String url = result.getResponse().getRedirectedUrl();
        Long id = Long.valueOf(url.substring(url.lastIndexOf('/') + 1));
        Booking booking = bookingRepository.findWithDetailsById(id).orElseThrow();
        assertEquals("minhlinh", booking.getAccount().getUsername());
        assertEquals(2, booking.getDetails().size());
        assertEquals(600_000, booking.getTotal(), 0.001);
        mvc.perform(get("/cart/index").session(session)).andExpect(model().attribute("cartCount", 0));
    }

    @Test
    void checkout_chuyenVienDaBanGioDo_bichan() throws Exception {
        // Tạo trước 1 lịch: chuyên viên #1, FUTURE, 09:00-10:00 (không đoán ngày lịch mẫu #5 -> không phụ thuộc ngày reset DB)
        MockHttpSession first = new MockHttpSession();
        mvc.perform(get("/cart/add/1").session(first));
        updateItem(first, 0, 1, 1, FUTURE, "09:00-10:00");
        loginAsStudent(first);
        mvc.perform(post("/booking/checkout").session(first)
                        .param("fullName", "B").param("email", "b@gmail.com").param("phone", "0901234567"))
                .andExpect(flash().attribute("successKey", "checkout.success"));

        MockHttpSession session = new MockHttpSession();
        mvc.perform(get("/cart/add/2").session(session));
        updateItem(session, 0, 2, 1, FUTURE, "09:00-10:00");
        loginAsStudent(session);
        mvc.perform(get("/booking/checkout").session(session)).andExpect(model().attribute("problems", hasKey(2)));

        long before = bookingRepository.count();
        mvc.perform(post("/booking/checkout").session(session)
                        .param("fullName", "A").param("email", "a@gmail.com").param("phone", "0901234567"))
                .andExpect(status().isOk())
                .andExpect(view().name("booking/checkout"));
        assertEquals(before, bookingRepository.count());
    }

    @Test
    void checkout_haiGoiTrungGioTrongGio_bichan() throws Exception {
        MockHttpSession session = new MockHttpSession();
        mvc.perform(get("/cart/add/2").session(session));
        mvc.perform(get("/cart/add/3").session(session));
        updateItem(session, 0, 2, 6, FUTURE, "14:00-15:00");
        updateItem(session, 1, 3, 6, FUTURE, "14:00-15:00");
        loginAsStudent(session);
        MvcResult result = mvc.perform(get("/booking/checkout").session(session)).andReturn();
        @SuppressWarnings("unchecked")
        Map<Integer, List<String>> problems = (Map<Integer, List<String>>) result.getModelAndView().getModel().get("problems");
        assertTrue(problems.get(3).contains("cart.slot.duplicate"));
    }

    @Test
    void xemLich_theoVaiTro() throws Exception {
        mvc.perform(get("/booking/list").session(TestSessions.otherStudent())).andExpect(model().attribute("bookings", hasSize(2)));
        mvc.perform(get("/booking/list").session(TestSessions.consultant())).andExpect(model().attribute("bookings", hasSize(4)));
        mvc.perform(get("/booking/list").session(TestSessions.admin())).andExpect(model().attribute("bookings", hasSize(8)));

        mvc.perform(get("/booking/detail/1").session(TestSessions.student())).andExpect(status().isOk());
        mvc.perform(get("/booking/detail/2").session(TestSessions.student())).andExpect(status().isNotFound());    // lịch của khoa
        mvc.perform(get("/booking/detail/1").session(TestSessions.consultant())).andExpect(status().isOk());      // có buổi của tuan
        mvc.perform(get("/booking/detail/2").session(TestSessions.consultant())).andExpect(status().isNotFound());
        mvc.perform(get("/booking/detail/2").session(TestSessions.admin())).andExpect(status().isOk());
    }

    @Test
    void huyLich_theoQuyTac() throws Exception {
        // #3 của minhlinh: CONFIRMED, buổi ở hôm nay+3 -> hủy được
        mvc.perform(post("/booking/cancel/3").session(TestSessions.student()))
                .andExpect(flash().attribute("successKey", "booking.cancel.success"));
        assertEquals("CANCELLED", bookingRepository.findById(3L).orElseThrow().getStatus());
        // #1 đã DONE -> không hủy được
        mvc.perform(post("/booking/cancel/1").session(TestSessions.student()))
                .andExpect(flash().attribute("errorKey", "booking.cancel.notAllowed"));
        // khoa không hủy được lịch của minhlinh
        mvc.perform(post("/booking/cancel/8").session(TestSessions.otherStudent()))
                .andExpect(flash().attribute("errorKey", "booking.notFound"));
        assertEquals("NEW", bookingRepository.findById(8L).orElseThrow().getStatus());
    }

    @Test
    void goiDaTungDat() throws Exception {
        // minhlinh: lịch #1 (gói 1, 10), #3 (7, 8), #8 (1, 6) -> 5 gói khác nhau
        mvc.perform(get("/booking/my-packages").session(TestSessions.student()))
                .andExpect(model().attribute("packages", hasSize(5)));
    }
}
