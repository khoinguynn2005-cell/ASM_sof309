package poly.edu.controller;

import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.MediaTypeFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import poly.edu.dto.AuthUser;
import poly.edu.dto.BookingForm;
import poly.edu.dto.CartItem;
import poly.edu.dto.CheckoutForm;
import poly.edu.entity.Account;
import poly.edu.entity.Booking;
import poly.edu.entity.ConsultationPackage;
import poly.edu.entity.Consultant;
import poly.edu.service.AccountService;
import poly.edu.service.BookingService;
import poly.edu.service.BookingService.CancelResult;
import poly.edu.service.CartService;
import poly.edu.service.ConsultantService;
import poly.edu.service.ConsultationService;
import poly.edu.service.FileStorageService;
import poly.edu.service.SessionService;

import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Đặt lịch và quản lý lịch đã đặt (MVC-05/06 + BOOKING-01).
 *
 * | URL                          | Ai (AuthInterceptor)     | Việc                                   |
 * |------------------------------|--------------------------|----------------------------------------|
 * | /booking/form, /booking/save | Student                  | Đặt nhanh 1 gói (form của GĐ1)         |
 * | /booking/checkout            | Student                  | Xác nhận giỏ -> 1 Booking + N Detail   |
 * | /booking/list                | Student/Consultant/Admin | Danh sách lịch (lọc theo vai trò)      |
 * | /booking/detail/{id}         | Student/Consultant/Admin | Chi tiết (chỉ lịch mình được xem)      |
 * | /booking/cancel/{id}         | Student                  | Hủy lịch của mình                      |
 * | /booking/my-packages         | Student                  | Gói đã từng đặt                        |
 * | /booking/attachment/{id}     | Student/Consultant/Admin | Tải file minh chứng (kiểm tra quyền)   |
 *
 * Luồng PRG (Post - Redirect - Get): POST lưu xong luôn redirect -> F5 không tạo lịch trùng.
 */
@Slf4j
@Controller
@RequestMapping("/booking")
@RequiredArgsConstructor
public class BookingController {

    private final BookingService bookingService;
    private final ConsultationService consultationService;
    private final ConsultantService consultantService;
    private final FileStorageService fileStorageService;
    private final SessionService sessionService;
    private final AccountService accountService;
    private final CartService cartService;

    // ===================== Đặt nhanh 1 gói =====================

    /**
     * packageId nhận dạng chuỗi rồi tự đổi sang số: ?packageId=abc không còn ra trang lỗi 400 (BUG-01),
     * chỉ đơn giản là không chọn sẵn gói nào.
     */
    @GetMapping("/form")
    public String form(@RequestParam(required = false) String packageId, Model model) {
        BookingForm form = new BookingForm();
        form.setPreferredDate(LocalDate.now().plusDays(1));   // gợi ý ngày mai
        // Điền sẵn họ tên, email từ tài khoản đang đăng nhập (người dùng vẫn sửa được)
        Account account = currentAccount();
        form.setFullName(account.getFullname());
        form.setEmail(account.getEmail());
        // Đến từ nút "Đặt lịch gói này": chọn sẵn gói + chuyên viên phụ trách gói đó
        parseId(packageId).flatMap(consultationService::findById)
                .filter(ConsultationPackage::getActive)
                .ifPresent(pkg -> {
                    form.setConsultationPackageId(pkg.getId());
                    if (pkg.getConsultant() != null && pkg.getConsultant().getActive()) {
                        form.setConsultantId(pkg.getConsultant().getId());
                    }
                });
        model.addAttribute("bookingForm", form);
        return showForm(model);
    }

    // F5 trang báo lỗi hoặc đổi ngôn ngữ sau khi POST sẽ gửi GET /booking/save -> đưa về form
    @GetMapping("/save")
    public String saveByGet() {
        return "redirect:/booking/form";
    }

    /**
     * @Valid: chạy các annotation trong BookingForm (@NotBlank, @Pattern...).
     * BindingResult PHẢI đứng NGAY SAU object @Valid: nhờ vậy khi có lỗi Spring không ném
     * exception mà ghi lỗi vào result để Controller tự xử lý.
     */
    @PostMapping("/save")
    public String save(@Valid @ModelAttribute("bookingForm") BookingForm form, BindingResult result,
                       RedirectAttributes redirectAttributes, Model model) {
        validateBusinessRules(form, result);
        if (result.hasErrors()) {
            // bookingForm vẫn nằm trong Model -> th:field hiện lại đúng dữ liệu người dùng đã nhập
            return showForm(model);
        }

        String storedFile;
        try {
            storedFile = fileStorageService.store(form.getAttachment());
        } catch (IOException e) {
            log.error("Không lưu được file upload", e);
            result.rejectValue("attachment", "booking.attachment.saveError");
            return showForm(model);
        }

        Booking booking = bookingService.create(form, storedFile, currentUser().getUsername());
        // Flash attribute: chỉ sống qua 1 lần redirect, trang list đọc để hiện thông báo thành công
        redirectAttributes.addFlashAttribute("savedBookingId", booking.getId());
        return "redirect:/booking/list";
    }

    // ===================== Checkout giỏ =====================

    @GetMapping("/checkout")
    public String checkoutForm(Model model, RedirectAttributes redirectAttributes) {
        if (cartService.isEmpty()) {
            redirectAttributes.addFlashAttribute("errorKey", "cart.empty");
            return "redirect:/cart/index";
        }
        Account account = currentAccount();
        CheckoutForm form = new CheckoutForm();
        form.setFullName(account.getFullname());
        form.setEmail(account.getEmail());
        model.addAttribute("checkoutForm", form);
        return showCheckout(model);
    }

    @PostMapping("/checkout")
    public String checkout(@Valid @ModelAttribute("checkoutForm") CheckoutForm form, BindingResult result,
                           Model model, RedirectAttributes redirectAttributes) {
        if (cartService.isEmpty()) {
            redirectAttributes.addFlashAttribute("errorKey", "cart.empty");
            return "redirect:/cart/index";
        }
        List<CartItem> items = cartService.getItems();
        // Kiểm tra lại cả giỏ ngay lúc xác nhận: gói có thể vừa bị tạm ngừng, giờ có thể vừa bị người khác đặt
        if (result.hasErrors() || !bookingService.validateCart(items).isEmpty()) {
            return showCheckout(model);
        }
        Booking booking = bookingService.checkout(items, form, currentUser().getUsername());
        cartService.clear();   // đặt thành công -> xóa giỏ
        redirectAttributes.addFlashAttribute("successKey", "checkout.success");
        redirectAttributes.addFlashAttribute("messageArg", booking.getId());
        return "redirect:/booking/detail/" + booking.getId();
    }

    // ===================== Xem / hủy =====================

    @GetMapping("/list")
    public String list(Model model) {
        model.addAttribute("bookings", bookingService.findForUser(currentUser()));
        return "booking/list";
    }

    @GetMapping("/detail/{id}")
    public String detail(@PathVariable Long id, Model model, HttpServletResponse response) {
        Optional<Booking> booking = bookingService.findForUser(id, currentUser());
        model.addAttribute("bookingId", id);
        if (booking.isEmpty()) {
            // Không có, hoặc là lịch của người khác: trả 404 (không tiết lộ lịch đó có tồn tại hay không)
            response.setStatus(HttpServletResponse.SC_NOT_FOUND);
            return "booking/detail";
        }
        model.addAttribute("booking", booking.get());
        return "booking/detail";
    }

    @PostMapping("/cancel/{id}")
    public String cancel(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        CancelResult result = bookingService.cancel(id, currentUser().getUsername());
        switch (result) {
            case OK -> redirectAttributes.addFlashAttribute("successKey", "booking.cancel.success");
            case NOT_ALLOWED -> redirectAttributes.addFlashAttribute("errorKey", "booking.cancel.notAllowed");
            case NOT_FOUND -> {
                redirectAttributes.addFlashAttribute("errorKey", "booking.notFound");
                return "redirect:/booking/list";
            }
        }
        return "redirect:/booking/detail/" + id;
    }

    @GetMapping("/my-packages")
    public String myPackages(Model model) {
        model.addAttribute("packages", bookingService.findPackagesBookedBy(currentUser().getUsername()));
        return "booking/my-packages";
    }

    /** File minh chứng: chỉ người được xem lịch đặt mới tải được (không còn mở công khai như GĐ1). */
    @GetMapping("/attachment/{id}")
    public ResponseEntity<Resource> attachment(@PathVariable Long id) {
        Optional<Path> file = bookingService.findForUser(id, currentUser())
                .map(Booking::getAttachment)
                .flatMap(fileStorageService::resolve);
        if (file.isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        Resource resource = new FileSystemResource(file.get());
        MediaType type = MediaTypeFactory.getMediaType(resource).orElse(MediaType.APPLICATION_OCTET_STREAM);
        return ResponseEntity.ok()
                .contentType(type)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.inline().filename(file.get().getFileName().toString()).build().toString())
                .body(resource);
    }

    // ===================== Hỗ trợ =====================

    /** Dữ liệu cho các ô chọn trên form (lấy từ database, không viết cứng trong HTML). */
    private String showForm(Model model) {
        model.addAttribute("packages", consultationService.findActive());
        model.addAttribute("consultants", consultantService.findActive());
        model.addAttribute("timeSlots", BookingService.TIME_SLOTS);
        model.addAttribute("today", LocalDate.now());
        model.addAttribute("allowedExtensions", String.join(", ", FileStorageService.ALLOWED_EXTENSIONS));
        return "booking/form";
    }

    /** Trang xác nhận: giá đọc lại từ database (giá trong giỏ có thể đã cũ) + lỗi từng gói. */
    private String showCheckout(Model model) {
        List<CartItem> items = cartService.getItems();
        Map<Integer, ConsultationPackage> packages = items.stream()
                .map(i -> consultationService.findById(i.getPackageId()))
                .flatMap(Optional::stream)
                .collect(Collectors.toMap(ConsultationPackage::getId, Function.identity()));
        Map<Integer, Consultant> consultants = consultantService.findActive().stream()
                .collect(Collectors.toMap(Consultant::getId, Function.identity()));
        double total = items.stream()
                .mapToDouble(i -> packages.containsKey(i.getPackageId()) ? packages.get(i.getPackageId()).getPrice() : 0)
                .sum();
        model.addAttribute("items", items);
        model.addAttribute("packageMap", packages);
        model.addAttribute("consultantMap", consultants);
        model.addAttribute("problems", bookingService.validateCart(items));
        model.addAttribute("total", total);
        return "booking/checkout";
    }

    /**
     * Kiểm tra thêm những điều annotation không làm được (cần dữ liệu từ database):
     * gói / chuyên viên đang hoạt động, khung giờ hợp lệ, chuyên viên chưa bận giờ đó, file đính kèm.
     * rejectValue(field, key): gắn lỗi vào đúng ô, key nằm trong messages_*.properties.
     */
    private void validateBusinessRules(BookingForm form, BindingResult result) {
        if (form.getConsultationPackageId() != null && form.getConsultantId() != null
                && form.getPreferredDate() != null && form.getPreferredTime() != null) {
            for (String key : bookingService.validateSession(form.getConsultationPackageId(), form.getConsultantId(),
                    form.getPreferredDate(), form.getPreferredTime())) {
                String field = fieldOf(key);
                if (!result.hasFieldErrors(field)) {
                    result.rejectValue(field, key);
                }
            }
        }
        MultipartFile file = form.getAttachment();
        if (file != null && !file.isEmpty()) {
            if (!fileStorageService.hasAllowedExtension(file)) {
                result.rejectValue("attachment", "booking.attachment.type");
            } else if (fileStorageService.isTooLarge(file)) {
                result.rejectValue("attachment", "booking.attachment.size");
            }
        }
    }

    /** Key lỗi -> tên ô trên form. */
    private static String fieldOf(String key) {
        if (key.startsWith("booking.package")) {
            return "consultationPackageId";
        }
        if (key.startsWith("booking.consultant")) {
            return "consultantId";
        }
        if (key.startsWith("booking.preferredDate")) {
            return "preferredDate";
        }
        return "preferredTime";   // booking.preferredTime.*, booking.slot.taken
    }

    private static Optional<Integer> parseId(String value) {
        try {
            return value == null ? Optional.empty() : Optional.of(Integer.parseInt(value.trim()));
        } catch (NumberFormatException e) {
            return Optional.empty();
        }
    }

    /** AuthInterceptor đã đảm bảo có người đăng nhập trước khi vào các method của Controller này. */
    private AuthUser currentUser() {
        return sessionService.getUser().orElseThrow();
    }

    private Account currentAccount() {
        return accountService.findById(currentUser().getUsername()).orElseThrow();
    }
}
