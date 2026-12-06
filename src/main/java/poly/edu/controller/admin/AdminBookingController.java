package poly.edu.controller.admin;

import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import poly.edu.dto.PageLink;
import poly.edu.entity.Booking;
import poly.edu.service.BookingService;
import poly.edu.service.ConsultantService;

import java.time.LocalDate;

/**
 * Quản lý lịch đặt (DATA-04) - chỉ ADMIN.
 *
 * | URL                                 | Method | Việc                                                 |
 * |-------------------------------------|--------|------------------------------------------------------|
 * | /admin/booking/index                | GET    | Danh sách, lọc theo ngày đặt / trạng thái / chuyên viên, phân trang |
 * | /admin/booking/detail/{id}          | GET    | Chi tiết + đổi trạng thái + đánh dấu thanh toán      |
 * | /admin/booking/status/{id}          | POST   | Cập nhật trạng thái                                  |
 * | /admin/booking/paid/{detailId}      | POST   | Đổi đã / chưa thanh toán của 1 buổi                 |
 */
@Controller
@RequestMapping("/admin/booking")
@RequiredArgsConstructor
public class AdminBookingController {

    private final BookingService bookingService;
    private final ConsultantService consultantService;

    /** "Lọc theo ngày" = theo NGÀY ĐẶT (BookingDate) trong khoảng from - to. */
    @GetMapping({"", "/", "/index"})
    public String index(@RequestParam(required = false) String status,
                        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                        @RequestParam(required = false) Integer consultantId,
                        @RequestParam(defaultValue = "1") int page,
                        Model model, HttpServletRequest request) {
        String s = status == null || status.isBlank() ? null : status;
        Page<Booking> result = bookingService.searchForAdmin(s, from, to, consultantId, page - 1);
        model.addAttribute("page", result);
        model.addAttribute("bookings", result.getContent());
        model.addAttribute("pageLinks", PageLink.build(result, request));
        model.addAttribute("status", s);
        model.addAttribute("from", from);
        model.addAttribute("to", to);
        model.addAttribute("consultantId", consultantId);
        model.addAttribute("statuses", BookingService.STATUSES);
        model.addAttribute("consultants", consultantService.findAll());
        return "admin/booking/index";
    }

    @GetMapping("/detail/{id}")
    public String detail(@PathVariable Long id, Model model, RedirectAttributes redirectAttributes) {
        return bookingService.findWithDetails(id).map(b -> {
            model.addAttribute("booking", b);
            model.addAttribute("statuses", BookingService.STATUSES);
            return "admin/booking/detail";
        }).orElseGet(() -> {
            redirectAttributes.addFlashAttribute("errorKey", "booking.notFound");
            return "redirect:/admin/booking/index";
        });
    }

    @PostMapping("/status/{id}")
    public String updateStatus(@PathVariable Long id, @RequestParam String status, RedirectAttributes redirectAttributes) {
        if (bookingService.updateStatus(id, status)) {
            redirectAttributes.addFlashAttribute("successKey", "admin.booking.statusUpdated");
        } else {
            redirectAttributes.addFlashAttribute("errorKey", "admin.booking.statusInvalid");
        }
        return "redirect:/admin/booking/detail/" + id;
    }

    @PostMapping("/paid/{detailId}")
    public String togglePaid(@PathVariable Long detailId, RedirectAttributes redirectAttributes) {
        return bookingService.togglePaid(detailId).map(bookingId -> {
            redirectAttributes.addFlashAttribute("successKey", "admin.booking.paidUpdated");
            return "redirect:/admin/booking/detail/" + bookingId;
        }).orElseGet(() -> {
            redirectAttributes.addFlashAttribute("errorKey", "booking.notFound");
            return "redirect:/admin/booking/index";
        });
    }
}
