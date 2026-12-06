package poly.edu.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Limit;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import poly.edu.dto.AdminForms;
import poly.edu.dto.PackageSearch;
import poly.edu.entity.ConsultationPackage;
import poly.edu.repository.BookingDetailRepository;
import poly.edu.repository.ConsultantRepository;
import poly.edu.repository.ConsultationCategoryRepository;
import poly.edu.repository.ConsultationPackageRepository;

import java.util.List;
import java.util.Optional;

/**
 * Nghiệp vụ gói tư vấn: Controller gọi Service, Service gọi Repository.
 * Controller không gọi thẳng Repository để logic (sắp xếp, giá trị mặc định...) nằm một chỗ.
 */
@Service
@RequiredArgsConstructor                 // Lombok sinh constructor -> Spring tiêm Repository qua constructor
@Transactional(readOnly = true)          // chỉ đọc: Hibernate bỏ qua bước dò thay đổi, nhanh hơn
public class ConsultationService {

    // Gói đang hoạt động lên trước, rồi gói mới nhất trước
    private static final Sort DEFAULT_SORT = Sort.by(
            Sort.Order.desc("active"), Sort.Order.desc("createdDate"), Sort.Order.asc("id"));

    private final ConsultationPackageRepository packageRepository;
    private final ConsultationCategoryRepository categoryRepository;
    private final ConsultantRepository consultantRepository;
    private final BookingDetailRepository bookingDetailRepository;

    /** Toàn bộ gói (kể cả gói tạm ngừng, giao diện hiện nhãn trạng thái). */
    public List<ConsultationPackage> findAll() {
        return packageRepository.findAll(DEFAULT_SORT);
    }

    /** Gói đang hoạt động, xếp theo tên: dùng cho ô chọn trên form đặt lịch. */
    public List<ConsultationPackage> findActive() {
        return packageRepository.findByActiveTrue(Sort.by("name"));
    }

    public Optional<ConsultationPackage> findById(Integer id) {
        return packageRepository.findById(id);
    }

    public List<ConsultationPackage> findByCategory(String categoryId) {
        return packageRepository.findByCategory_Id(categoryId, DEFAULT_SORT);
    }

    /** Tìm theo tên chứa từ khóa; từ khóa rỗng thì trả về tất cả. */
    public List<ConsultationPackage> search(String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return findAll();
        }
        return packageRepository.findByNameContainingIgnoreCase(keyword.trim(), DEFAULT_SORT);
    }

    /**
     * Tìm theo khoảng giá. Không nhập min thì từ 0, không nhập max thì không giới hạn.
     * Nhập ngược (min > max) thì tự đổi chỗ cho người dùng.
     */
    public List<ConsultationPackage> searchByPrice(Optional<Double> min, Optional<Double> max) {
        double from = min.orElse(0.0);
        double to = max.orElse(Double.MAX_VALUE);
        if (from > to) {
            double tmp = from;
            from = to;
            to = tmp;
        }
        return packageRepository.findByPriceBetween(from, to, DEFAULT_SORT);
    }

    /** Tối đa 4 gói cùng loại với gói đang xem (không gồm chính nó). */
    public List<ConsultationPackage> findRelated(ConsultationPackage pkg) {
        return packageRepository.findTop4ByCategory_IdAndIdNotAndActiveTrueOrderByCreatedDateDesc(
                pkg.getCategory().getId(), pkg.getId());
    }

    /** Gói nổi bật: đang hoạt động và được đặt nhiều nhất. */
    public List<ConsultationPackage> findFeatured(int limit) {
        return packageRepository.findMostBooked(Limit.of(limit));
    }

    public long countActive() {
        return packageRepository.countByActiveTrue();
    }

    // ===================== Quản trị gói tư vấn (DATA-04) =====================

    public enum DeleteResult { OK, NOT_FOUND, IN_USE }

    /**
     * Thêm mới (form.id null) hoặc cập nhật gói.
     * @param image ảnh cuối cùng (URL ảnh vừa upload, hoặc giá trị ô "image" trên form)
     */
    @Transactional
    public ConsultationPackage save(AdminForms.PackageForm form, String image) {
        ConsultationPackage pkg = form.getId() == null
                ? new ConsultationPackage()
                : packageRepository.findById(form.getId()).orElseThrow();
        pkg.setName(form.getName().trim());
        pkg.setCategory(categoryRepository.findById(form.getCategoryId()).orElseThrow());
        pkg.setConsultant(form.getConsultantId() == null ? null
                : consultantRepository.findById(form.getConsultantId()).orElseThrow());
        pkg.setPrice(form.getPrice());
        pkg.setDuration(form.getDuration());
        pkg.setDescription(form.getDescription() == null || form.getDescription().isBlank() ? null : form.getDescription().trim());
        pkg.setActive(Boolean.TRUE.equals(form.getActive()));
        pkg.setImage(image == null || image.isBlank() ? null : image.trim());
        return packageRepository.save(pkg);
    }

    /**
     * Không xóa gói đã có người đặt: BookingDetail đang trỏ tới (khóa ngoại) và lịch sử doanh thu cần giữ.
     * Gợi ý admin chuyển sang "tạm ngừng" thay vì xóa.
     */
    @Transactional
    public DeleteResult delete(Integer id) {
        if (!packageRepository.existsById(id)) {
            return DeleteResult.NOT_FOUND;
        }
        if (bookingDetailRepository.existsByConsultationPackage_Id(id)) {
            return DeleteResult.IN_USE;
        }
        packageRepository.deleteById(id);
        return DeleteResult.OK;
    }

    /** Entity -> form để điền sẵn khi sửa. */
    public static AdminForms.PackageForm toForm(ConsultationPackage pkg) {
        AdminForms.PackageForm form = new AdminForms.PackageForm();
        form.setId(pkg.getId());
        form.setName(pkg.getName());
        form.setCategoryId(pkg.getCategory().getId());
        form.setConsultantId(pkg.getConsultant() == null ? null : pkg.getConsultant().getId());
        form.setPrice(pkg.getPrice());
        form.setDuration(pkg.getDuration());
        form.setDescription(pkg.getDescription());
        form.setActive(pkg.getActive());
        form.setImage(pkg.getImage());
        return form;
    }

    /** Gói mới (trang chủ). */
    public List<ConsultationPackage> findNewest() {
        return packageRepository.findTop4ByActiveTrueOrderByCreatedDateDescIdDesc();
    }

    /**
     * Tìm kiếm nâng cao + sắp xếp + phân trang (QUERY-01, QUERY-02).
     * Từ khóa rỗng / chỉ có dấu cách coi như không lọc; min > max thì tự đổi chỗ.
     */
    public Page<ConsultationPackage> search(PackageSearch criteria) {
        String keyword = QueryUtils.likePattern(criteria.getKeyword());   // "%từ khóa%" hoặc null
        String categoryId = criteria.getCategoryId() == null || criteria.getCategoryId().isBlank()
                ? null : criteria.getCategoryId();
        Double min = criteria.getMinPrice();
        Double max = criteria.getMaxPrice();
        if (min != null && max != null && min > max) {
            Double tmp = min;
            min = max;
            max = tmp;
        }
        int pageIndex = Math.max(criteria.getPage(), 1) - 1;
        if (criteria.isPopularSort()) {
            return packageRepository.searchByPopularity(keyword, categoryId, min, max, criteria.getActive(),
                    PageRequest.of(pageIndex, PackageSearch.PAGE_SIZE));
        }
        return packageRepository.search(keyword, categoryId, min, max, criteria.getActive(),
                PageRequest.of(pageIndex, PackageSearch.PAGE_SIZE, criteria.toSort()));
    }
}
