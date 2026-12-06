package poly.edu.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import poly.edu.entity.Booking;
import poly.edu.service.BookingService;
import poly.edu.service.CategoryService;
import poly.edu.service.ConsultantService;
import poly.edu.service.ConsultationService;

import java.util.List;

/**
 * Trang tổng quan quản trị /admin/index - chỉ ADMIN (AuthInterceptor chặn /admin/**).
 * Số liệu lấy từ database + lối tắt tới 6 chức năng quản trị + lịch mới cần xử lý.
 * Các chức năng CRUD nằm trong package poly.edu.controller.admin.
 */
@Controller
@RequestMapping("/admin")
@RequiredArgsConstructor
public class AdminController {

    /** Tên chức năng -> URL /admin/{tên}/index, chữ hiển thị lấy từ key admin.module.{tên}.title */
    private static final List<String> MODULES =
            List.of("category", "package", "consultant", "account", "booking", "report");

    private final CategoryService categoryService;
    private final ConsultationService consultationService;
    private final ConsultantService consultantService;
    private final BookingService bookingService;

    @GetMapping({"", "/", "/index"})
    public String index(Model model) {
        model.addAttribute("categoryCount", categoryService.findAll().size());
        model.addAttribute("packageCount", consultationService.findAll().size());
        model.addAttribute("activePackageCount", consultationService.countActive());
        model.addAttribute("consultantCount", consultantService.countActive());
        model.addAttribute("bookingCount", bookingService.count());
        model.addAttribute("modules", MODULES);
        // Lịch mới (NEW) cần admin xác nhận, mới nhất trước
        model.addAttribute("newBookings", bookingService.searchForAdmin(Booking.STATUS_NEW, null, null, null, 0).getContent());
        return "admin/index";
    }
}
