package poly.edu.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import poly.edu.dto.AuthUser;
import poly.edu.dto.BookingForm;
import poly.edu.dto.CartItem;
import poly.edu.dto.CheckoutForm;
import poly.edu.entity.Account;
import poly.edu.entity.Booking;
import poly.edu.entity.BookingDetail;
import poly.edu.entity.ConsultationPackage;
import poly.edu.entity.Consultant;
import poly.edu.repository.AccountRepository;
import poly.edu.repository.BookingDetailRepository;
import poly.edu.repository.BookingDetailRepository.MyPackageView;
import poly.edu.repository.BookingRepository;
import poly.edu.repository.ConsultantRepository;
import poly.edu.repository.ConsultationPackageRepository;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Nghiệp vụ lịch đặt (BOOKING-01).
 *
 * Phân quyền DỮ LIỆU (khác phân quyền URL của AuthInterceptor):
 *   - STUDENT    chỉ thấy lịch của chính mình
 *   - CONSULTANT chỉ thấy lịch có buổi được phân công cho mình
 *   - ADMIN      thấy tất cả
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BookingService {

    /** Các khung giờ tư vấn. Controller đưa vào Model -> View không viết cứng trong HTML. */
    public static final List<String> TIME_SLOTS = List.of(
            "08:00-09:00", "09:00-10:00", "10:00-11:00",
            "14:00-15:00", "15:00-16:00", "16:00-17:00", "19:00-20:00");

    public static final List<String> STATUSES = List.of(
            Booking.STATUS_NEW, Booking.STATUS_CONFIRMED, Booking.STATUS_DONE, Booking.STATUS_CANCELLED);

    public enum CancelResult { OK, NOT_FOUND, NOT_ALLOWED }

    private final BookingRepository bookingRepository;
    private final BookingDetailRepository detailRepository;
    private final ConsultationPackageRepository packageRepository;
    private final ConsultantRepository consultantRepository;
    private final AccountRepository accountRepository;

    // ===================== Đọc =====================

    /** Tất cả lịch đặt, mới nhất trước. */
    public List<Booking> findAll() {
        return bookingRepository.findAllByOrderByBookingDateDescIdDesc();
    }

    /** Tổng số lượt đặt lịch (hiển thị ở trang chủ). */
    public long count() {
        return bookingRepository.count();
    }

    /** Danh sách lịch theo vai trò người đăng nhập. */
    public List<Booking> findForUser(AuthUser user) {
        if (user.isAdmin()) {
            return bookingRepository.findAllByOrderByBookingDateDescIdDesc();
        }
        if (user.isConsultant()) {
            return bookingRepository.findByConsultantUsername(user.getUsername());
        }
        return bookingRepository.findByAccount_UsernameOrderByBookingDateDescIdDesc(user.getUsername());
    }

    /** Chi tiết 1 lịch, chỉ trả về nếu người này được xem (không có quyền = coi như không tồn tại). */
    public Optional<Booking> findForUser(Long id, AuthUser user) {
        return bookingRepository.findWithDetailsById(id).filter(b -> canView(b, user));
    }

    public boolean canView(Booking booking, AuthUser user) {
        if (user.isAdmin()) {
            return true;
        }
        if (user.isConsultant()) {
            return booking.getDetails().stream().anyMatch(d -> d.getConsultant().getAccount() != null
                    && user.getUsername().equalsIgnoreCase(d.getConsultant().getAccount().getUsername()));
        }
        return booking.getAccount() != null && user.getUsername().equalsIgnoreCase(booking.getAccount().getUsername());
    }

    /** Gói sinh viên đã từng đặt. */
    public List<MyPackageView> findPackagesBookedBy(String username) {
        return detailRepository.findPackagesBookedBy(username);
    }

    /**
     * Lịch tư vấn (/consultant/schedule): Consultant xem buổi của mình;
     * Admin xem tất cả hoặc lọc theo 1 chuyên viên. upcomingOnly: chỉ từ hôm nay trở đi.
     */
    public List<BookingDetail> findSchedule(AuthUser user, Integer consultantId, boolean upcomingOnly) {
        List<BookingDetail> details;
        if (user.isConsultant()) {
            details = detailRepository.findByConsultant_Account_UsernameOrderByPreferredDateAscPreferredTimeAsc(user.getUsername());
        } else if (consultantId != null) {
            details = detailRepository.findByConsultant_IdOrderByPreferredDateAscPreferredTimeAsc(consultantId);
        } else {
            details = detailRepository.findAllByOrderByPreferredDateAscPreferredTimeAsc();
        }
        if (upcomingOnly) {
            LocalDate today = LocalDate.now();
            details = details.stream().filter(d -> !d.getPreferredDate().isBefore(today)).toList();
        }
        return details;
    }

    /** Admin lọc lịch đặt có phân trang (10 lịch / trang, mới nhất trước). */
    public Page<Booking> searchForAdmin(String status, LocalDate from, LocalDate to, Integer consultantId, int page) {
        PageRequest pageable = PageRequest.of(Math.max(page, 0), 10,
                Sort.by(Sort.Order.desc("bookingDate"), Sort.Order.desc("id")));
        return bookingRepository.searchForAdmin(status, from, to, consultantId, pageable);
    }

    public Optional<Booking> findWithDetails(Long id) {
        return bookingRepository.findWithDetailsById(id);
    }

    // ===================== Kiểm tra một buổi tư vấn =====================

    /**
     * Kiểm tra 1 buổi (dùng cho cả form đặt nhanh và từng gói trong giỏ).
     * Trả về danh sách KEY thông báo lỗi (rỗng = hợp lệ).
     */
    public List<String> validateSession(Integer packageId, Integer consultantId, LocalDate date, String time) {
        List<String> errors = new ArrayList<>();
        if (packageId == null || packageRepository.findById(packageId).filter(ConsultationPackage::getActive).isEmpty()) {
            errors.add("booking.package.invalid");
        }
        if (consultantId == null) {
            errors.add("booking.consultant.NotNull");
        } else if (consultantRepository.findById(consultantId).filter(Consultant::getActive).isEmpty()) {
            errors.add("booking.consultant.invalid");
        }
        if (date == null) {
            errors.add("booking.preferredDate.NotNull");
        } else if (date.isBefore(LocalDate.now())) {
            errors.add("booking.preferredDate.FutureOrPresent");
        }
        if (time == null || time.isBlank()) {
            errors.add("booking.preferredTime.NotBlank");
        } else if (!TIME_SLOTS.contains(time)) {
            errors.add("booking.preferredTime.invalid");
        }
        if (errors.isEmpty() && isSlotTaken(consultantId, date, time)) {
            errors.add("booking.slot.taken");
        }
        return errors;
    }

    /** Chuyên viên đã có buổi chưa hủy đúng ngày + khung giờ này chưa (chống đặt trùng). */
    public boolean isSlotTaken(Integer consultantId, LocalDate date, String time) {
        return detailRepository.existsByConsultant_IdAndPreferredDateAndPreferredTimeAndBooking_StatusNot(
                consultantId, date, time, Booking.STATUS_CANCELLED);
    }

    /**
     * Kiểm tra cả giỏ: lỗi từng gói (key = id gói) + 2 gói trong giỏ trùng chuyên viên/ngày/giờ.
     * Map rỗng = có thể checkout.
     */
    public Map<Integer, List<String>> validateCart(List<CartItem> items) {
        Map<Integer, List<String>> problems = new LinkedHashMap<>();
        Set<String> usedSlots = new HashSet<>();
        for (CartItem item : items) {
            List<String> errors = validateSession(item.getPackageId(), item.getConsultantId(),
                    item.getPreferredDate(), item.getPreferredTime());
            String slot = item.getConsultantId() + "|" + item.getPreferredDate() + "|" + item.getPreferredTime();
            if (errors.isEmpty() && !usedSlots.add(slot)) {
                errors.add("cart.slot.duplicate");
            }
            if (!errors.isEmpty()) {
                problems.put(item.getPackageId(), errors);
            }
        }
        return problems;
    }

    // ===================== Ghi =====================

    /**
     * Đặt nhanh 1 gói từ /booking/form: 1 Booking + 1 BookingDetail, gắn với tài khoản đang đăng nhập.
     * Gọi SAU KHI Controller đã kiểm tra hợp lệ.
     *
     * @param attachment đường dẫn file đã lưu (null nếu không upload)
     */
    @Transactional
    public Booking create(BookingForm form, String attachment, String username) {
        Booking booking = newBooking(username, form.getFullName(), form.getEmail(), form.getPhone(), form.getNote());
        booking.setAttachment(attachment);
        booking.addDetail(newDetail(form.getConsultationPackageId(), form.getConsultantId(),
                form.getPreferredDate(), form.getPreferredTime()));
        // cascade = ALL trên Booking.details -> lưu luôn BookingDetail
        return bookingRepository.save(booking);
    }

    /**
     * Checkout giỏ (/booking/checkout): 1 Booking + N BookingDetail (mỗi gói trong giỏ 1 dòng).
     * @Transactional: lỗi ở bất kỳ dòng nào thì KHÔNG lưu gì cả (không có lịch đặt dở dang).
     */
    @Transactional
    public Booking checkout(List<CartItem> items, CheckoutForm form, String username) {
        Booking booking = newBooking(username, form.getFullName(), form.getEmail(), form.getPhone(), form.getNote());
        for (CartItem item : items) {
            booking.addDetail(newDetail(item.getPackageId(), item.getConsultantId(),
                    item.getPreferredDate(), item.getPreferredTime()));
        }
        return bookingRepository.save(booking);
    }

    /** Sinh viên hủy lịch của chính mình (quy tắc: Booking.isCancellable()). */
    @Transactional
    public CancelResult cancel(Long bookingId, String username) {
        Optional<Booking> found = bookingRepository.findWithDetailsById(bookingId)
                .filter(b -> b.getAccount() != null && b.getAccount().getUsername().equalsIgnoreCase(username));
        if (found.isEmpty()) {
            return CancelResult.NOT_FOUND;
        }
        if (!found.get().isCancellable()) {
            return CancelResult.NOT_ALLOWED;
        }
        found.get().setStatus(Booking.STATUS_CANCELLED);
        return CancelResult.OK;
    }

    /** Admin cập nhật trạng thái lịch đặt. */
    @Transactional
    public boolean updateStatus(Long bookingId, String status) {
        if (!STATUSES.contains(status)) {
            return false;
        }
        return bookingRepository.findById(bookingId).map(b -> {
            b.setStatus(status);
            return true;
        }).orElse(false);
    }

    /** Admin đánh dấu đã / chưa thanh toán cho 1 buổi. Trả về id lịch đặt chứa buổi đó. */
    @Transactional
    public Optional<Long> togglePaid(Long detailId) {
        return detailRepository.findById(detailId).map(d -> {
            d.setPaid(!Boolean.TRUE.equals(d.getPaid()));
            return d.getBooking().getId();
        });
    }

    private Booking newBooking(String username, String fullName, String email, String phone, String note) {
        Account account = accountRepository.findById(username).orElseThrow();
        Booking booking = new Booking();
        booking.setAccount(account);
        booking.setFullName(fullName.trim());
        booking.setEmail(email.trim());
        booking.setPhone(phone.trim());
        booking.setBookingDate(LocalDate.now());
        booking.setStatus(Booking.STATUS_NEW);
        booking.setNote(note == null || note.isBlank() ? null : note.trim());
        return booking;
    }

    private BookingDetail newDetail(Integer packageId, Integer consultantId, LocalDate date, String time) {
        ConsultationPackage pkg = packageRepository.findById(packageId).orElseThrow();
        Consultant consultant = consultantRepository.findById(consultantId).orElseThrow();
        BookingDetail detail = new BookingDetail();
        detail.setConsultationPackage(pkg);
        detail.setConsultant(consultant);
        detail.setPrice(pkg.getPrice());   // giá tại thời điểm đặt (đọc lại từ DB, không tin giá trong giỏ)
        detail.setPreferredDate(date);
        detail.setPreferredTime(time);
        detail.setPaid(false);
        return detail;
    }
}
