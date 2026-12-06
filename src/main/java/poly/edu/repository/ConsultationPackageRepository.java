package poly.edu.repository;

import org.springframework.data.domain.Limit;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import poly.edu.entity.ConsultationPackage;

import java.util.List;

public interface ConsultationPackageRepository extends JpaRepository<ConsultationPackage, Integer> {

    // ===== Derived Query Method: Spring đọc tên method để sinh câu SQL =====

    // WHERE Active = 1
    List<ConsultationPackage> findByActiveTrue(Sort sort);

    long countByActiveTrue();

    // category.id: dấu "_" chỉ rõ đi vào thuộc tính id của quan hệ category -> WHERE CategoryId = ?
    List<ConsultationPackage> findByCategory_Id(String categoryId, Sort sort);

    // WHERE UPPER(Name) LIKE UPPER('%keyword%')
    List<ConsultationPackage> findByNameContainingIgnoreCase(String keyword, Sort sort);

    // WHERE Price BETWEEN min AND max
    List<ConsultationPackage> findByPriceBetween(Double min, Double max, Sort sort);

    // Gói cùng loại, bỏ chính gói đang xem, chỉ gói đang hoạt động, lấy tối đa 4 gói mới nhất
    List<ConsultationPackage> findTop4ByCategory_IdAndIdNotAndActiveTrueOrderByCreatedDateDesc(
            String categoryId, Integer excludeId);

    // Gói mới: 4 gói đang hoạt động tạo gần đây nhất (WEB-01)
    List<ConsultationPackage> findTop4ByActiveTrueOrderByCreatedDateDescIdDesc();

    // Loại còn gói không (chặn xóa loại tư vấn) / chuyên viên còn phụ trách gói không
    boolean existsByCategory_Id(String categoryId);

    boolean existsByConsultant_Id(Integer consultantId);

    // ===== @Query (JPQL): viết theo tên Entity/field, không phải tên bảng/cột =====

    /**
     * Tìm kiếm NÂNG CAO (QUERY-01): gộp keyword + loại + giá thấp nhất + giá cao nhất + trạng thái.
     * Tham số nào null thì điều kiện đó bị bỏ qua (":x is null or ...").
     * keyword truyền vào ĐÃ là mẫu "%từ khóa%" chữ thường (ConsultationService.likePattern):
     * nếu viết concat('%', :keyword, '%') thì Hibernate sinh cast(? as varchar(max)) -> MẤT DẤU tiếng Việt,
     * tìm "phỏng vấn" không ra kết quả (lỗi phát hiện khi chạy test GĐ2).
     * Pageable: Spring tự thêm ORDER BY (theo Sort) + OFFSET/FETCH (phân trang) và câu COUNT tổng số dòng.
     */
    @Query("""
            select p from ConsultationPackage p
            where (:keyword is null or lower(p.name) like :keyword escape '!')
              and (:categoryId is null or p.category.id = :categoryId)
              and (:minPrice is null or p.price >= :minPrice)
              and (:maxPrice is null or p.price <= :maxPrice)
              and (:active is null or p.active = :active)
            """)
    Page<ConsultationPackage> search(@Param("keyword") String keyword,
                                     @Param("categoryId") String categoryId,
                                     @Param("minPrice") Double minPrice,
                                     @Param("maxPrice") Double maxPrice,
                                     @Param("active") Boolean active,
                                     Pageable pageable);

    /**
     * Cùng điều kiện như search() nhưng sắp xếp theo ĐỘ PHỔ BIẾN (số lượt đặt).
     * Số lượt đặt không phải cột của bảng nên không dùng Sort được -> viết ORDER BY bằng subquery,
     * và viết riêng countQuery (Spring không tự bỏ được ORDER BY có subquery khi đếm).
     */
    @Query(value = """
            select p from ConsultationPackage p
            where (:keyword is null or lower(p.name) like :keyword escape '!')
              and (:categoryId is null or p.category.id = :categoryId)
              and (:minPrice is null or p.price >= :minPrice)
              and (:maxPrice is null or p.price <= :maxPrice)
              and (:active is null or p.active = :active)
            order by p.active desc,
                     (select count(d) from BookingDetail d where d.consultationPackage = p) desc,
                     p.id asc
            """,
            countQuery = """
            select count(p) from ConsultationPackage p
            where (:keyword is null or lower(p.name) like :keyword escape '!')
              and (:categoryId is null or p.category.id = :categoryId)
              and (:minPrice is null or p.price >= :minPrice)
              and (:maxPrice is null or p.price <= :maxPrice)
              and (:active is null or p.active = :active)
            """)
    Page<ConsultationPackage> searchByPopularity(@Param("keyword") String keyword,
                                                 @Param("categoryId") String categoryId,
                                                 @Param("minPrice") Double minPrice,
                                                 @Param("maxPrice") Double maxPrice,
                                                 @Param("active") Boolean active,
                                                 Pageable pageable);

    // Gói nổi bật = gói đang hoạt động được đặt nhiều nhất (đếm số dòng BookingDetail),
    // bằng nhau thì gói mới hơn đứng trước. Limit: số gói cần lấy.
    @Query("""
            select p from ConsultationPackage p
            where p.active = true
            order by (select count(d) from BookingDetail d where d.consultationPackage = p) desc,
                     p.createdDate desc
            """)
    List<ConsultationPackage> findMostBooked(Limit limit);
}
