package poly.edu.tc;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MvcResult;
import poly.edu.dto.AuthUser;
import poly.edu.dto.CartItem;
import poly.edu.dto.CheckoutForm.CartUpdateForm;
import poly.edu.entity.Booking;
import poly.edu.repository.BookingRepository;
import poly.edu.service.SessionService;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasKey;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

/** Test case GĐ2: CartController + checkout của BookingController. */
@DisplayName("GĐ2 – Giỏ đặt lịch & checkout")
class CartCheckoutTcTest extends TcSupport {

    private static final String D20 = LocalDate.now().plusDays(20).toString();

    @Autowired BookingRepository bookingRepository;

    private void add(MockHttpSession s, int packageId) throws Exception {
        mvc.perform(get("/cart/add/" + packageId).session(s));
    }

    private void update(MockHttpSession s, int index, int packageId, int consultantId, String date, String time) throws Exception {
        mvc.perform(post("/cart/update").session(s)
                .param("items[" + index + "].packageId", String.valueOf(packageId))
                .param("items[" + index + "].consultantId", String.valueOf(consultantId))
                .param("items[" + index + "].preferredDate", date)
                .param("items[" + index + "].preferredTime", time));
    }

    private List<CartItem> items(MockHttpSession s) throws Exception {
        CartUpdateForm form = modelOf(mvc.perform(get("/cart/index").session(s)).andReturn(), "cartForm");
        return form.getItems();
    }

    private static void loginStudent(MockHttpSession s) {
        s.setAttribute(SessionService.USER_KEY, new AuthUser("minhlinh", "Nguyễn Minh Linh", "minhlinh@student.edu.vn", "STUDENT"));
    }

    private Map<Integer, List<String>> problems(MockHttpSession s) throws Exception {
        return modelOf(mvc.perform(get("/booking/checkout").session(s)).andReturn(), "problems");
    }

    // ============================ CART ============================

    @Test
    @Tag("smoke")
    @DisplayName("TC-CART-01: Khách thêm gói 1 vào giỏ (CV1, ngày mai, chưa chọn giờ)")
    void cart01() throws Exception {
        MockHttpSession s = guest();
        mvc.perform(get("/cart/add/1").session(s))
                .andExpect(redirectedUrl("/cart/index"))
                .andExpect(flash().attribute("successKey", "cart.add.success"));
        List<CartItem> items = items(s);
        assertEquals(1, items.size());
        assertEquals(1, items.get(0).getPackageId());
        assertEquals(1, items.get(0).getConsultantId());
        assertEquals(LocalDate.now().plusDays(1), items.get(0).getPreferredDate());
        assertTrue(items.get(0).getPreferredTime() == null || items.get(0).getPreferredTime().isBlank());
    }

    @Test
    @DisplayName("TC-CART-02: Thêm trùng gói -> báo đã có, giỏ vẫn 1 gói")
    void cart02() throws Exception {
        MockHttpSession s = guest();
        add(s, 1);
        mvc.perform(get("/cart/add/1").session(s)).andExpect(flash().attribute("errorKey", "cart.add.exists"));
        assertEquals(1, items(s).size());
    }

    @Test
    @DisplayName("TC-CART-03: Thêm gói tạm ngừng -> báo lỗi, giỏ không đổi")
    void cart03() throws Exception {
        MockHttpSession s = guest();
        mvc.perform(get("/cart/add/9").session(s)).andExpect(flash().attribute("errorKey", "cart.add.invalid"));
        assertEquals(0, items(s).size());
    }

    @Test
    @DisplayName("TC-CART-04: Thêm gói không tồn tại -> báo lỗi")
    void cart04() throws Exception {
        MockHttpSession s = guest();
        mvc.perform(get("/cart/add/999").session(s)).andExpect(flash().attribute("errorKey", "cart.add.invalid"));
        assertEquals(0, items(s).size());
    }

    @Test
    @DisplayName("TC-CART-05: Sửa chuyên viên / ngày / giờ trong giỏ")
    void cart05() throws Exception {
        MockHttpSession s = guest();
        add(s, 1);
        update(s, 0, 1, 2, D20, "10:00-11:00");
        CartItem item = items(s).get(0);
        assertEquals(2, item.getConsultantId());
        assertEquals(LocalDate.parse(D20), item.getPreferredDate());
        assertEquals("10:00-11:00", item.getPreferredTime());
    }

    @Test
    @DisplayName("TC-CART-06: Bỏ 1 gói khỏi giỏ")
    void cart06() throws Exception {
        MockHttpSession s = guest();
        add(s, 1);
        add(s, 2);
        mvc.perform(post("/cart/remove/1").session(s)).andExpect(redirectedUrl("/cart/index"));
        List<CartItem> items = items(s);
        assertEquals(1, items.size());
        assertEquals(2, items.get(0).getPackageId());
    }

    @Test
    @DisplayName("TC-CART-07: Xóa giỏ -> rỗng + thông báo giỏ trống")
    void cart07() throws Exception {
        MockHttpSession s = guest();
        add(s, 1);
        add(s, 2);
        mvc.perform(post("/cart/clear").session(s)).andExpect(redirectedUrl("/cart/index"));
        mvc.perform(get("/cart/index").session(s))
                .andExpect(model().attribute("cartCount", 0))
                .andExpect(content().string(containsString("Giỏ đặt lịch đang trống")));
    }

    @Test
    @DisplayName("TC-CART-08: Mỗi session một giỏ riêng")
    void cart08() throws Exception {
        MockHttpSession a = guest();
        add(a, 1);
        assertEquals(0, items(guest()).size());
        assertEquals(1, items(a).size());
    }

    @Test
    @DisplayName("TC-CART-09: Tổng tạm tính gói 2 + gói 6 = 600.000")
    void cart09() throws Exception {
        MockHttpSession s = guest();
        add(s, 2);
        add(s, 6);
        Number total = modelOf(mvc.perform(get("/cart/index").session(s)).andReturn(), "total");
        assertEquals(600_000, total.doubleValue(), 0.001);
    }

    // ============================ CHECKOUT ============================

    @Test
    @DisplayName("TC-CHK-01: Khách checkout phải đăng nhập, sau đó quay lại, giỏ còn nguyên")
    void chk01() throws Exception {
        MockHttpSession s = guest();
        add(s, 1);
        mvc.perform(get("/booking/checkout").session(s)).andExpect(redirectedUrl("/auth/login"));
        mvc.perform(post("/auth/login").session(s).param("username", "minhlinh").param("password", "123456"))
                .andExpect(redirectedUrl("/booking/checkout"));
        mvc.perform(get("/booking/checkout").session(s)).andExpect(status().isOk());
        assertEquals(1, items(s).size());
    }

    @Test
    @DisplayName("TC-CHK-02: Checkout giỏ rỗng -> về giỏ + thông báo")
    void chk02() throws Exception {
        MockHttpSession s = guest();
        loginStudent(s);
        mvc.perform(get("/booking/checkout").session(s))
                .andExpect(redirectedUrl("/cart/index"))
                .andExpect(flash().attribute("errorKey", "cart.empty"));
    }

    @Test
    @Tag("smoke")
    @DisplayName("TC-CHK-03: Checkout 2 gói -> 1 lịch NEW, 2 buổi, 600.000, giỏ rỗng")
    void chk03() throws Exception {
        MockHttpSession s = guest();
        add(s, 2);
        add(s, 6);
        update(s, 0, 2, 1, D20, "08:00-09:00");
        update(s, 1, 6, 5, D20, "10:00-11:00");
        loginStudent(s);
        long before = bookingRepository.count();
        MvcResult r = mvc.perform(post("/booking/checkout").session(s)
                        .param("fullName", "Nguyễn Minh Linh").param("email", "minhlinh@student.edu.vn").param("phone", "0901234567"))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attribute("successKey", "checkout.success"))
                .andReturn();
        assertEquals(before + 1, bookingRepository.count());
        Long id = Long.valueOf(redirectId(r));
        assertEquals("/booking/detail/" + id, r.getResponse().getRedirectedUrl());
        Booking b = bookingRepository.findWithDetailsById(id).orElseThrow();
        assertEquals("NEW", b.getStatus());
        assertEquals("minhlinh", b.getAccount().getUsername());
        assertEquals(2, b.getDetails().size());
        assertEquals(600_000, b.getTotal(), 0.001);
        assertEquals(0, items(s).size());
    }

    @Test
    @DisplayName("TC-CHK-04: Gói chưa chọn khung giờ -> báo lỗi, không xác nhận được")
    void chk04() throws Exception {
        MockHttpSession s = guest();
        add(s, 1);
        loginStudent(s);
        mvc.perform(get("/booking/checkout").session(s))
                .andExpect(model().attribute("problems", hasKey(1)))
                .andExpect(content().string(containsString("Một số buổi tư vấn chưa hợp lệ")));
    }

    @Test
    @DisplayName("TC-CHK-05: Chuyên viên đã bận giờ đó -> không tạo lịch")
    void chk05() throws Exception {
        // v3: tự tạo lịch có sẵn (CV1, H+20, 09:00-10:00) thay vì đoán ngày lịch mẫu #5
        MockHttpSession first = guest();
        add(first, 1);
        update(first, 0, 1, 1, D20, "09:00-10:00");
        loginStudent(first);
        mvc.perform(post("/booking/checkout").session(first)
                        .param("fullName", "B").param("email", "b@gmail.com").param("phone", "0901234567"))
                .andExpect(flash().attribute("successKey", "checkout.success"));

        MockHttpSession s = guest();
        add(s, 2);
        update(s, 0, 2, 1, D20, "09:00-10:00");   // trùng lịch vừa tạo
        loginStudent(s);
        assertTrue(problems(s).getOrDefault(2, List.of()).contains("booking.slot.taken"),
                "Gói 2 phải bị báo trùng lịch (booking.slot.taken)");
        long before = bookingRepository.count();
        mvc.perform(post("/booking/checkout").session(s)
                        .param("fullName", "A").param("email", "a@gmail.com").param("phone", "0901234567"))
                .andExpect(status().isOk()).andExpect(view().name("booking/checkout"))
                .andExpect(content().string(containsString("Chuyên viên đã có lịch")));
        assertEquals(before, bookingRepository.count());
    }

    @Test
    @DisplayName("TC-CHK-06: 2 gói trong giỏ trùng chuyên viên + giờ -> gói sau báo trùng")
    void chk06() throws Exception {
        MockHttpSession s = guest();
        add(s, 2);
        add(s, 3);
        update(s, 0, 2, 6, D20, "14:00-15:00");
        update(s, 1, 3, 6, D20, "14:00-15:00");
        loginStudent(s);
        Map<Integer, List<String>> problems = problems(s);
        assertNull(problems.get(2));
        assertTrue(problems.get(3).contains("cart.slot.duplicate"));
    }

    @Test
    @DisplayName("TC-CHK-07: SĐT liên hệ sai -> trả lại trang xác nhận, không tạo lịch")
    void chk07() throws Exception {
        MockHttpSession s = guest();
        add(s, 2);
        update(s, 0, 2, 1, D20, "08:00-09:00");
        loginStudent(s);
        long before = bookingRepository.count();
        mvc.perform(post("/booking/checkout").session(s)
                        .param("fullName", "A").param("email", "a@gmail.com").param("phone", "123"))
                .andExpect(view().name("booking/checkout"))
                .andExpect(model().attributeHasFieldErrorCode("checkoutForm", "phone", "Pattern"));
        assertEquals(before, bookingRepository.count());
    }

    @Test
    @DisplayName("TC-CHK-08: Ngày trong giỏ là hôm qua -> lỗi ngày quá khứ")
    void chk08() throws Exception {
        MockHttpSession s = guest();
        add(s, 2);
        update(s, 0, 2, 1, LocalDate.now().minusDays(1).toString(), "08:00-09:00");
        loginStudent(s);
        assertTrue(problems(s).get(2).contains("booking.preferredDate.FutureOrPresent"));
        mvc.perform(get("/booking/checkout").session(s))
                .andExpect(content().string(containsString("Không được chọn ngày trong quá khứ")));
    }
}
