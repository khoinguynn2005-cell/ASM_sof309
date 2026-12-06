package poly.edu.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.support.RequestContextUtils;
import poly.edu.dto.PackageSearch;
import poly.edu.dto.PageLink;
import poly.edu.entity.ConsultationPackage;
import poly.edu.service.CategoryService;
import poly.edu.service.ConsultationService;

import java.util.Optional;

/**
 * Trưng bày gói tư vấn (MVC-03, MVC-04) + tìm kiếm nâng cao, sắp xếp, phân trang (GĐ2: QUERY-01, QUERY-02).
 *
 * | URL                                         | Kỹ thuật                         |
 * |---------------------------------------------|----------------------------------|
 * | /consultation/list?keyword&category&min&max | @RequestParam, lọc kết hợp (GĐ2) |
 * | /consultation/detail/{id}                   | @PathVariable                    |
 * | /consultation/search?keyword=...            | @RequestParam                    |
 * | /consultation/category/{id}                 | @PathVariable                    |
 * | /consultation/search-price?min=...&max=...  | @RequestParam + Optional         |
 * Mọi URL danh sách đều nhận thêm ?sort=...&page=... và dùng chung View consultation/list.html.
 */
@Controller
@RequestMapping("/consultation")
@RequiredArgsConstructor
public class ConsultationController {

    private final ConsultationService consultationService;
    private final CategoryService categoryService;

    /** Lọc kết hợp nhiều điều kiện cùng lúc (form lọc trên trang danh sách gửi về đây). */
    @GetMapping("/list")
    public String list(@RequestParam(required = false) String keyword,
                       @RequestParam(required = false) String category,
                       @RequestParam Optional<Double> min,
                       @RequestParam Optional<Double> max,
                       @RequestParam(defaultValue = "newest") String sort,
                       @RequestParam(defaultValue = "1") int page,
                       Model model, HttpServletRequest request) {
        if (!isValidPrice(min) || !isValidPrice(max)) {
            return invalidParam(request);
        }
        PackageSearch criteria = criteria(keyword, category, min.orElse(null), max.orElse(null), sort, page);
        return showList(model, request, criteria.hasFilter() ? "filter" : "all", criteria);
    }

    // {id} trên URL được gán vào tham số id; Spring tự đổi chuỗi "1" -> Integer 1
    @GetMapping("/detail/{id}")
    public String detail(@PathVariable Integer id, Model model, HttpServletResponse response) {
        Optional<ConsultationPackage> found = consultationService.findById(id);
        model.addAttribute("packageId", id);
        if (found.isEmpty()) {
            // Không tìm thấy: vẫn hiện trang (có thông báo) nhưng trả mã HTTP 404 cho đúng chuẩn
            response.setStatus(HttpServletResponse.SC_NOT_FOUND);
            return "consultation/detail";
        }
        ConsultationPackage pkg = found.get();
        model.addAttribute("pkg", pkg);
        model.addAttribute("related", consultationService.findRelated(pkg));   // gói cùng loại
        return "consultation/detail";
    }

    // ?keyword=cv -> keyword = "cv"; không có ?keyword thì dùng giá trị mặc định ""
    @GetMapping("/search")
    public String search(@RequestParam(defaultValue = "") String keyword,
                         @RequestParam(defaultValue = "newest") String sort,
                         @RequestParam(defaultValue = "1") int page,
                         Model model, HttpServletRequest request) {
        return showList(model, request, "search", criteria(keyword, null, null, null, sort, page));
    }

    @GetMapping("/category/{id}")
    public String category(@PathVariable String id,
                           @RequestParam(defaultValue = "newest") String sort,
                           @RequestParam(defaultValue = "1") int page,
                           Model model, HttpServletRequest request) {
        // Loại không tồn tại -> null, View hiện thông báo "không tìm thấy loại"
        model.addAttribute("selectedCategory", categoryService.findById(id).orElse(null));
        return showList(model, request, "category", criteria(null, id, null, null, sort, page));
    }

    // Optional: người dùng được bỏ trống min hoặc max (hoặc cả hai)
    @GetMapping("/search-price")
    public String searchPrice(@RequestParam Optional<Double> min,
                              @RequestParam Optional<Double> max,
                              @RequestParam(defaultValue = "newest") String sort,
                              @RequestParam(defaultValue = "1") int page,
                              Model model, HttpServletRequest request) {
        if (!isValidPrice(min) || !isValidPrice(max)) {
            return invalidParam(request);
        }
        return showList(model, request, "price", criteria(null, null, min.orElse(null), max.orElse(null), sort, page));
    }

    private static PackageSearch criteria(String keyword, String category, Double min, Double max, String sort, int page) {
        PackageSearch criteria = new PackageSearch();
        criteria.setKeyword(keyword == null || keyword.isBlank() ? null : keyword.trim());
        criteria.setCategoryId(category == null || category.isBlank() ? null : category);
        criteria.setMinPrice(min);
        criteria.setMaxPrice(max);
        criteria.setSort(PackageSearch.SORTS.contains(sort) ? sort : "newest");
        criteria.setPage(page);
        return criteria;
    }

    /** Phần chung của các URL danh sách: tìm + phân trang, rồi đưa dữ liệu vào Model. */
    private String showList(Model model, HttpServletRequest request, String mode, PackageSearch criteria) {
        Page<ConsultationPackage> result = consultationService.search(criteria);
        model.addAttribute("mode", mode);
        model.addAttribute("criteria", criteria);
        model.addAttribute("page", result);
        model.addAttribute("packages", result.getContent());
        model.addAttribute("pageLinks", PageLink.build(result, request));
        model.addAttribute("categories", categoryService.findAll());
        model.addAttribute("sorts", PackageSearch.SORTS);
        // Giữ lại các giá trị trong ô lọc (giá hiện dạng số nguyên: 300000 thay vì 300000.0)
        model.addAttribute("keyword", criteria.getKeyword());
        model.addAttribute("selectedCategoryId", criteria.getCategoryId());
        model.addAttribute("min", criteria.getMinPrice() == null ? null : criteria.getMinPrice().longValue());
        model.addAttribute("max", criteria.getMaxPrice() == null ? null : criteria.getMaxPrice().longValue());
        return "consultation/list";
    }

    /**
     * Giá phải là số hữu hạn, không âm. Java chấp nhận "NaN", "Infinity" là Double hợp lệ
     * -> GĐ1 bị lỗi 500 khi gõ ?min=NaN (BUG-02, phát hiện khi kiểm thử), GĐ2 chặn tại đây.
     */
    private static boolean isValidPrice(Optional<Double> price) {
        return price.map(p -> !p.isNaN() && !p.isInfinite() && p >= 0).orElse(true);
    }

    private static String invalidParam(HttpServletRequest request) {
        RequestContextUtils.getOutputFlashMap(request).put("errorKey", "consultation.invalidParam");
        return "redirect:/consultation/list";
    }

    /**
     * Nhập sai kiểu trên URL (vd: ?min=abc, ?page=x, /detail/abc): Spring không đổi được sang số
     * -> ném MethodArgumentTypeMismatchException. Thay vì trang lỗi 400, quay về danh sách
     * kèm thông báo. FlashMap: dữ liệu sống qua 1 lần redirect (giống RedirectAttributes).
     */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public String handleInvalidParam(HttpServletRequest request) {
        return invalidParam(request);
    }
}
