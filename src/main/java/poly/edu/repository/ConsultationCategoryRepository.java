package poly.edu.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import poly.edu.entity.ConsultationCategory;

import java.util.List;
import java.util.Optional;

/**
 * JpaRepository<Entity, kiểu khóa chính>: có sẵn findAll, findById, save, deleteById, existsById...
 */
public interface ConsultationCategoryRepository extends JpaRepository<ConsultationCategory, String> {

    // Derived Query: Spring tự sinh SQL từ tên method -> ... ORDER BY Name ASC
    List<ConsultationCategory> findAllByOrderByNameAsc();

    Optional<ConsultationCategory> findByNameIgnoreCase(String name);

    /** Projection interface: mỗi dòng kết quả GROUP BY là một object có getId(), getTotal(). */
    interface CategoryCount {
        String getId();

        Long getTotal();
    }

    // LEFT JOIN: loại chưa có gói nào vẫn có mặt với total = 0
    @Query("select c.id as id, count(p) as total from ConsultationCategory c left join c.packages p group by c.id")
    List<CategoryCount> countPackagesByCategory();
}
