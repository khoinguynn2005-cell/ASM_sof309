package poly.edu.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import poly.edu.service.BookingService;
import poly.edu.service.CategoryService;
import poly.edu.service.ConsultantService;
import poly.edu.service.ConsultationService;

/**
 * Trang chủ, giới thiệu, trợ giúp (MVC-02).
 *
 * Luồng xử lý URL /home/index:
 *  1. Trình duyệt gửi GET /home/index
 *  2. DispatcherServlet tìm method có @GetMapping("/home/index") -> index()
 *  3. index() gọi các Service -> Repository -> SQL Server lấy dữ liệu
 *  4. Đưa dữ liệu vào Model bằng model.addAttribute(tên, giá trị)
 *  5. Trả về tên View "home/index" -> Thymeleaf mở templates/home/index.html
 *  6. Thymeleaf thay ${tên} bằng dữ liệu trong Model, sinh HTML gửi về trình duyệt
 */
@Controller
@RequiredArgsConstructor   // Spring tiêm 4 Service qua constructor (các field final)
public class HomeController {

    private static final int FEATURED_PACKAGES = 4;
    private static final int FEATURED_CONSULTANTS = 4;

    private final ConsultationService consultationService;
    private final ConsultantService consultantService;
    private final CategoryService categoryService;
    private final BookingService bookingService;

    // Vào địa chỉ gốc http://localhost:8080 thì chuyển sang trang chủ
    @GetMapping("/")
    public String root() {
        return "redirect:/home/index";
    }

    @GetMapping("/home/index")
    public String index(Model model) {
        model.addAttribute("featuredPackages", consultationService.findFeatured(FEATURED_PACKAGES));   // được đặt nhiều
        model.addAttribute("newPackages", consultationService.findNewest());                           // mới (GĐ2)
        model.addAttribute("featuredConsultants", consultantService.findFeatured(FEATURED_CONSULTANTS));
        model.addAttribute("categories", categoryService.findAll());
        model.addAttribute("packageCount", consultationService.countActive());
        model.addAttribute("bookingCount", bookingService.count());
        model.addAttribute("consultantCount", consultantService.countActive());
        return "home/index";   // -> templates/home/index.html
    }

    @GetMapping("/home/about")
    public String about() {
        return "home/about";
    }

    @GetMapping("/home/help")
    public String help() {
        return "home/help";
    }
}
