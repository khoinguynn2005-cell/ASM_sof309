package poly.edu.dto;

import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.domain.Sort;

import java.util.List;

/**
 * Điều kiện tìm gói tư vấn + sắp xếp + trang (QUERY-01, QUERY-02).
 * Dùng chung cho trang người dùng (/consultation/...) và trang quản trị (/admin/package/...).
 * Field nào null = không lọc theo điều kiện đó.
 */
@Data
@NoArgsConstructor
public class PackageSearch {

    public static final int PAGE_SIZE = 6;   // đề yêu cầu 6 gói / trang

    /** Các kiểu sắp xếp; "popular" (độ phổ biến) xử lý bằng câu query riêng. */
    public static final List<String> SORTS = List.of("newest", "price_asc", "price_desc", "name", "popular");

    private String keyword;
    private String categoryId;
    private Double minPrice;
    private Double maxPrice;
    private Boolean active;
    private String sort = "newest";
    /** Trang hiển thị cho người dùng, bắt đầu từ 1. */
    private int page = 1;

    public boolean isPopularSort() {
        return "popular".equals(sort);
    }

    /** Sort của Spring Data theo lựa chọn; gói đang hoạt động luôn lên trước, cuối cùng xếp theo id cho ổn định. */
    public Sort toSort() {
        Sort chosen = switch (sort == null ? "newest" : sort) {
            case "price_asc" -> Sort.by("price").ascending();
            case "price_desc" -> Sort.by("price").descending();
            case "name" -> Sort.by("name").ascending();
            default -> Sort.by("createdDate").descending();
        };
        return Sort.by(Sort.Order.desc("active")).and(chosen).and(Sort.by("id"));
    }

    /** Có điều kiện lọc nào không (để đổi tiêu đề trang). */
    public boolean hasFilter() {
        return keyword != null || categoryId != null || minPrice != null || maxPrice != null;
    }
}
