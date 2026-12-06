package poly.edu.controller.admin;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import poly.edu.repository.ReportRepository.CategoryRevenue;
import poly.edu.repository.ReportRepository.ConsultantStat;
import poly.edu.service.ReportService;

import java.util.List;

/**
 * Báo cáo thống kê /admin/report/index (REPORT-01) - chỉ ADMIN.
 * 3 báo cáo: doanh thu theo loại tư vấn, top 10 khách hàng, chuyên viên được đặt nhiều nhất.
 */
@Controller
@RequestMapping("/admin/report")
@RequiredArgsConstructor
public class AdminReportController {

    private final ReportService reportService;

    @GetMapping({"", "/", "/index"})
    public String index(Model model) {
        List<CategoryRevenue> revenue = reportService.revenueByCategory();
        List<ConsultantStat> consultants = reportService.topConsultants();
        model.addAttribute("revenue", revenue);
        model.addAttribute("customers", reportService.topCustomers());
        model.addAttribute("consultants", consultants);
        // Tổng + giá trị lớn nhất để vẽ thanh ngang tỉ lệ (biểu đồ đơn giản bằng CSS)
        model.addAttribute("totalRevenue", revenue.stream().mapToDouble(CategoryRevenue::getRevenue).sum());
        model.addAttribute("totalSessions", revenue.stream().mapToLong(CategoryRevenue::getSessions).sum());
        model.addAttribute("maxRevenue", revenue.stream().mapToDouble(CategoryRevenue::getRevenue).max().orElse(1));
        model.addAttribute("maxSessions", consultants.stream().mapToLong(ConsultantStat::getSessions).max().orElse(1));
        return "admin/report/index";
    }
}
