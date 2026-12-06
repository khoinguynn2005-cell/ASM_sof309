package poly.edu.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import poly.edu.repository.ReportRepository;
import poly.edu.repository.ReportRepository.CategoryRevenue;
import poly.edu.repository.ReportRepository.ConsultantStat;
import poly.edu.repository.ReportRepository.TopCustomer;

import java.util.List;

/**
 * Báo cáo thống kê (REPORT-01). Mọi con số đều tính bằng câu truy vấn GROUP BY ở database,
 * Java không tự cộng dồn -> nhanh khi dữ liệu lớn.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ReportService {

    private final ReportRepository reportRepository;

    public List<CategoryRevenue> revenueByCategory() {
        return reportRepository.revenueByCategory();
    }

    public List<TopCustomer> topCustomers() {
        return reportRepository.topCustomers();
    }

    public List<ConsultantStat> topConsultants() {
        return reportRepository.topConsultants();
    }
}
