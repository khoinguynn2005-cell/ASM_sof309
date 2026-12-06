package poly.edu;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import poly.edu.entity.Booking;
import poly.edu.entity.ConsultationPackage;
import poly.edu.entity.Consultant;
import poly.edu.service.BookingService;
import poly.edu.service.CategoryService;
import poly.edu.service.ConsultantService;
import poly.edu.service.ConsultationService;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Kiểm tra Service + Repository trả đúng dữ liệu mẫu trong database/database.sql.
 * Nếu đã sửa dữ liệu (thêm/xóa gói, đặt lịch...) thì chạy lại database.sql trước khi chạy test.
 */
@SpringBootTest
class ServiceQueryTest {

    @Autowired ConsultationService consultationService;
    @Autowired CategoryService categoryService;
    @Autowired ConsultantService consultantService;
    @Autowired BookingService bookingService;

    @Test
    void danhSachGoi_goiDangHoatDongLenTruoc() {
        List<ConsultationPackage> all = consultationService.findAll();
        assertEquals(12, all.size());
        assertTrue(all.get(0).getActive(), "Gói đầu danh sách phải đang hoạt động");
        assertFalse(all.get(all.size() - 1).getActive(), "Gói tạm ngừng phải nằm cuối");
        assertEquals(11, consultationService.countActive());
    }

    @Test
    void goiNoiBat_laGoiDuocDatNhieuNhat() {
        List<ConsultationPackage> featured = consultationService.findFeatured(4);
        assertEquals(4, featured.size());
        assertEquals("La bàn sự nghiệp của bạn", featured.get(0).getName()); // 3 lượt đặt
        assertEquals("Phỏng vấn tự tin, ghi điểm", featured.get(1).getName()); // 2 lượt đặt
        assertTrue(featured.stream().allMatch(ConsultationPackage::getActive));
    }

    @Test
    void locTheoLoai() {
        assertEquals(3, consultationService.findByCategory("SKILL").size());
        assertTrue(consultationService.findByCategory("KHONG_CO").isEmpty());
        assertEquals(4, categoryService.findAll().size());
    }

    @Test
    void timTheoTuKhoa_khongPhanBietHoaThuong() {
        List<ConsultationPackage> result = consultationService.search("phỏng vấn");
        assertEquals(1, result.size());
        assertEquals("Phỏng vấn tự tin, ghi điểm", result.get(0).getName());
        assertEquals(12, consultationService.search("  ").size(), "Từ khóa rỗng thì trả về tất cả");
    }

    @Test
    void timTheoKhoangGia() {
        assertEquals(5, consultationService.searchByPrice(Optional.of(300_000.0), Optional.of(400_000.0)).size());
        // Nhập ngược min/max vẫn ra cùng kết quả
        assertEquals(5, consultationService.searchByPrice(Optional.of(400_000.0), Optional.of(300_000.0)).size());
        // Bỏ trống cả 2 -> tất cả
        assertEquals(12, consultationService.searchByPrice(Optional.empty(), Optional.empty()).size());
    }

    @Test
    void goiCungLoai_khongGomChinhNo() {
        ConsultationPackage pkg = consultationService.findById(1).orElseThrow();
        List<ConsultationPackage> related = consultationService.findRelated(pkg);
        assertEquals(2, related.size());
        assertTrue(related.stream().noneMatch(p -> p.getId().equals(1)));
    }

    @Test
    void chuyenVienTieuBieu() {
        List<Consultant> featured = consultantService.findFeatured(4);
        assertEquals("Nguyễn Anh Tuấn", featured.get(0).getFullName()); // 4 lượt tư vấn
        assertEquals("AT", featured.get(0).getInitials());
        assertEquals(6, consultantService.findActive().size());
    }

    @Test
    void danhSachLichDat_moiNhatTruoc_coChiTiet() {
        List<Booking> bookings = bookingService.findAll();
        assertEquals(8, bookings.size());
        assertEquals(8, bookingService.count());
        Booking newest = bookings.get(0);
        assertEquals(2, newest.getDetails().size());
        assertEquals(700_000, newest.getTotal(), 0.001);
    }
}
