package poly.edu.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

/**
 * Bảng ConsultationCategories: loại tư vấn.
 * Một loại có nhiều gói tư vấn (1 - n).
 *
 * Không dùng @Data của Lombok cho Entity: @Data sinh toString/hashCode duyệt cả
 * danh sách packages -> package lại trỏ về category -> lặp vô hạn (StackOverflowError).
 */
@Entity
@Table(name = "ConsultationCategories")
@Getter
@Setter
@NoArgsConstructor
public class ConsultationCategory {

    // Khóa chính dạng chuỗi do người dùng tự đặt (CAREER, STUDY...) -> không có @GeneratedValue
    @Id
    @Column(name = "Id", length = 20)
    private String id;

    @Column(name = "Name", nullable = false, length = 100)
    private String name;

    // mappedBy = "category": phía ConsultationPackage.category giữ khóa ngoại CategoryId
    @OneToMany(mappedBy = "category")
    private List<ConsultationPackage> packages = new ArrayList<>();
}
