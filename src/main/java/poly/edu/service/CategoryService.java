package poly.edu.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import poly.edu.dto.AdminForms.CategoryForm;
import poly.edu.entity.ConsultationCategory;
import poly.edu.repository.ConsultationCategoryRepository;
import poly.edu.repository.ConsultationCategoryRepository.CategoryCount;
import poly.edu.repository.ConsultationPackageRepository;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CategoryService {

    public enum DeleteResult { OK, NOT_FOUND, IN_USE }

    private final ConsultationCategoryRepository categoryRepository;
    private final ConsultationPackageRepository packageRepository;

    /** Danh sách loại tư vấn cho thanh lọc theo loại. */
    public List<ConsultationCategory> findAll() {
        return categoryRepository.findAllByOrderByNameAsc();
    }

    public Optional<ConsultationCategory> findById(String id) {
        return categoryRepository.findById(id);
    }

    /** Số gói của từng loại (id loại -> số gói), 1 câu GROUP BY thay vì đếm từng loại. */
    public Map<String, Long> countPackages() {
        return categoryRepository.countPackagesByCategory().stream()
                .collect(Collectors.toMap(CategoryCount::getId, CategoryCount::getTotal));
    }

    public boolean idExists(String id) {
        return categoryRepository.existsById(normalizeId(id));
    }

    /** Tên đã được loại KHÁC dùng chưa (id = null khi thêm mới). */
    public boolean nameUsedByOther(String name, String id) {
        return categoryRepository.findByNameIgnoreCase(name.trim())
                .filter(c -> id == null || !c.getId().equalsIgnoreCase(id))
                .isPresent();
    }

    /** Thêm mới hoặc cập nhật (mã loại không đổi được khi cập nhật). */
    @Transactional
    public ConsultationCategory save(CategoryForm form) {
        String id = normalizeId(form.getId());
        ConsultationCategory category = categoryRepository.findById(id).orElseGet(() -> {
            ConsultationCategory c = new ConsultationCategory();
            c.setId(id);
            return c;
        });
        category.setName(form.getName().trim());
        return categoryRepository.save(category);
    }

    /** Không xóa loại còn gói tư vấn (đề: "Không xóa loại tư vấn đang có gói tư vấn"). */
    @Transactional
    public DeleteResult delete(String id) {
        if (!categoryRepository.existsById(id)) {
            return DeleteResult.NOT_FOUND;
        }
        if (packageRepository.existsByCategory_Id(id)) {
            return DeleteResult.IN_USE;
        }
        categoryRepository.deleteById(id);
        return DeleteResult.OK;
    }

    /** Mã loại lưu chữ in hoa: "career" -> "CAREER". */
    public static String normalizeId(String id) {
        return id == null ? null : id.trim().toUpperCase(Locale.ROOT);
    }
}
