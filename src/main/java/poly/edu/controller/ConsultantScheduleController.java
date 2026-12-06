package poly.edu.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import poly.edu.dto.AuthUser;
import poly.edu.service.BookingService;
import poly.edu.service.ConsultantService;
import poly.edu.service.SessionService;

/**
 * Lịch tư vấn được phân công: /consultant/schedule (Consultant + Admin, AuthInterceptor kiểm tra).
 *   - Consultant: chỉ thấy các buổi của chính mình (chuyên viên gắn với tài khoản đăng nhập)
 *   - Admin: thấy tất cả, lọc được theo chuyên viên (?consultantId=)
 *   - scope=upcoming (mặc định): từ hôm nay trở đi; scope=all: cả các buổi đã qua
 */
@Controller
@RequestMapping("/consultant/schedule")
@RequiredArgsConstructor
public class ConsultantScheduleController {

    private final BookingService bookingService;
    private final ConsultantService consultantService;
    private final SessionService sessionService;

    @GetMapping({"", "/", "/index"})
    public String schedule(@RequestParam(defaultValue = "upcoming") String scope,
                           @RequestParam(required = false) Integer consultantId,
                           Model model) {
        AuthUser user = sessionService.getUser().orElseThrow();
        boolean upcomingOnly = !"all".equals(scope);
        model.addAttribute("details", bookingService.findSchedule(user, user.isAdmin() ? consultantId : null, upcomingOnly));
        model.addAttribute("scope", upcomingOnly ? "upcoming" : "all");
        model.addAttribute("selectedConsultantId", consultantId);
        if (user.isAdmin()) {
            model.addAttribute("consultants", consultantService.findAll());
        } else {
            // Tài khoản consultant chưa được admin gắn với hồ sơ chuyên viên nào -> nhắc trên giao diện
            model.addAttribute("linked", consultantService.findByUsername(user.getUsername()).isPresent());
        }
        return "consultant/schedule";
    }
}
