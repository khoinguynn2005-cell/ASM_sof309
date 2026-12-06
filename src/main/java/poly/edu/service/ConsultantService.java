package poly.edu.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import poly.edu.dto.AdminForms;
import poly.edu.entity.Consultant;
import poly.edu.repository.AccountRepository;
import poly.edu.repository.BookingDetailRepository;
import poly.edu.repository.ConsultantRepository;
import poly.edu.repository.ConsultationPackageRepository;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ConsultantService {

    private final ConsultantRepository consultantRepository;
    private final AccountRepository accountRepository;
    private final BookingDetailRepository bookingDetailRepository;
    private final ConsultationPackageRepository packageRepository;

    /** Chuyên viên đang hoạt động: dùng cho ô chọn trên form đặt lịch. */
    public List<Consultant> findActive() {
        return consultantRepository.findByActiveTrueOrderByFullNameAsc();
    }

    /** Chuyên viên tiêu biểu: nhiều lượt tư vấn nhất. */
    public List<Consultant> findFeatured(int limit) {
        return consultantRepository.findMostBooked(Limit.of(limit));
    }

    public long countActive() {
        return consultantRepository.countByActiveTrue();
    }

    public Optional<Consultant> findById(Integer id) {
        return consultantRepository.findById(id);
    }

    /** Tất cả chuyên viên (kể cả đang khóa), xếp theo tên. */
    public List<Consultant> findAll() {
        return consultantRepository.findAllByOrderByFullNameAsc();
    }

    /** Hồ sơ chuyên viên gắn với tài khoản đăng nhập. */
    public Optional<Consultant> findByUsername(String username) {
        return consultantRepository.findByAccount_Username(username);
    }

    // ===================== Quản trị chuyên viên (DATA-04) =====================

    public enum DeleteResult { OK, NOT_FOUND, IN_USE }

    /** Lọc theo chuyên môn (chứa từ khóa); bỏ trống = tất cả. */
    public List<Consultant> filterBySpecialty(String specialty) {
        return specialty == null || specialty.isBlank()
                ? consultantRepository.findAllByOrderByFullNameAsc()
                : consultantRepository.findBySpecialtyContainingIgnoreCaseOrderByFullNameAsc(specialty.trim());
    }

    public List<String> findSpecialties() {
        return consultantRepository.findDistinctSpecialties();
    }

    public boolean emailUsedByOther(String email, Integer id) {
        return id == null ? consultantRepository.existsByEmailIgnoreCase(email.trim())
                : consultantRepository.existsByEmailIgnoreCaseAndIdNot(email.trim(), id);
    }

    /** Tài khoản đã gắn với chuyên viên KHÁC chưa (1 tài khoản chỉ gắn 1 chuyên viên). */
    public boolean accountLinkedToOther(String username, Integer id) {
        return id == null ? consultantRepository.existsByAccount_Username(username)
                : consultantRepository.existsByAccount_UsernameAndIdNot(username, id);
    }

    @Transactional
    public Consultant save(AdminForms.ConsultantForm form, String avatar) {
        Consultant c = form.getId() == null ? new Consultant() : consultantRepository.findById(form.getId()).orElseThrow();
        c.setFullName(form.getFullName().trim());
        c.setEmail(form.getEmail().trim());
        c.setSpecialty(form.getSpecialty() == null || form.getSpecialty().isBlank() ? null : form.getSpecialty().trim());
        c.setActive(Boolean.TRUE.equals(form.getActive()));
        c.setAvatar(avatar == null || avatar.isBlank() ? null : avatar.trim());
        c.setAccount(form.getUsername() == null || form.getUsername().isBlank() ? null
                : accountRepository.findById(form.getUsername()).orElseThrow());
        return consultantRepository.save(c);
    }

    /** Khóa / mở chuyên viên. Trả về trạng thái mới (Optional rỗng nếu không có). */
    @Transactional
    public Optional<Boolean> toggleActive(Integer id) {
        return consultantRepository.findById(id).map(c -> {
            c.setActive(!Boolean.TRUE.equals(c.getActive()));
            return c.getActive();
        });
    }

    /** Không xóa chuyên viên đã có lịch tư vấn hoặc đang phụ trách gói -> gợi ý khóa. */
    @Transactional
    public DeleteResult delete(Integer id) {
        if (!consultantRepository.existsById(id)) {
            return DeleteResult.NOT_FOUND;
        }
        if (bookingDetailRepository.existsByConsultant_Id(id) || packageRepository.existsByConsultant_Id(id)) {
            return DeleteResult.IN_USE;
        }
        consultantRepository.deleteById(id);
        return DeleteResult.OK;
    }

    public static AdminForms.ConsultantForm toForm(Consultant c) {
        AdminForms.ConsultantForm form = new AdminForms.ConsultantForm();
        form.setId(c.getId());
        form.setFullName(c.getFullName());
        form.setEmail(c.getEmail());
        form.setSpecialty(c.getSpecialty());
        form.setActive(c.getActive());
        form.setAvatar(c.getAvatar());
        form.setUsername(c.getAccount() == null ? null : c.getAccount().getUsername());
        return form;
    }
}
