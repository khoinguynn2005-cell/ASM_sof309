package poly.edu.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import poly.edu.dto.CartItem;
import poly.edu.dto.CheckoutForm.CartUpdateForm;
import poly.edu.entity.ConsultationPackage;
import poly.edu.service.BookingService;
import poly.edu.service.CartService;
import poly.edu.service.ConsultantService;
import poly.edu.service.ConsultationService;

import java.util.Optional;

/**
 * Giỏ đặt lịch (CART-01). Ai vào được: Khách + Student (AuthInterceptor chặn Consultant/Admin).
 *
 * | URL                 | Method | Việc                                            |
 * |---------------------|--------|-------------------------------------------------|
 * | /cart/add/{id}      | GET    | Thêm gói vào giỏ rồi về trang giỏ               |
 * | /cart/index         | GET    | Xem giỏ                                         |
 * | /cart/update        | POST   | Sửa chuyên viên / ngày / giờ (next=checkout: sửa xong sang bước xác nhận) |
 * | /cart/remove/{id}   | POST   | Bỏ 1 gói                                        |
 * | /cart/clear         | POST   | Xóa cả giỏ                                      |
 * Thao tác làm THAY ĐỔI giỏ dùng POST (nút trong form) để không bị chạy lại khi tải lại trang.
 */
@Controller
@RequestMapping("/cart")
@RequiredArgsConstructor
public class CartController {

    private final CartService cartService;
    private final ConsultationService consultationService;
    private final ConsultantService consultantService;

    @GetMapping("/index")
    public String index(Model model) {
        CartUpdateForm form = new CartUpdateForm();
        form.setItems(cartService.getItems());
        model.addAttribute("cartForm", form);
        model.addAttribute("total", cartService.getTotal());
        model.addAttribute("consultants", consultantService.findActive());
        model.addAttribute("timeSlots", BookingService.TIME_SLOTS);
        return "cart/index";
    }

    @GetMapping("/add/{id}")
    public String add(@PathVariable Integer id, RedirectAttributes redirectAttributes) {
        Optional<ConsultationPackage> pkg = consultationService.findById(id).filter(ConsultationPackage::getActive);
        if (pkg.isEmpty()) {
            redirectAttributes.addFlashAttribute("errorKey", "cart.add.invalid");
        } else if (cartService.add(pkg.get())) {
            redirectAttributes.addFlashAttribute("successKey", "cart.add.success");
            redirectAttributes.addFlashAttribute("messageArg", pkg.get().getName());
        } else {
            redirectAttributes.addFlashAttribute("errorKey", "cart.add.exists");
            redirectAttributes.addFlashAttribute("messageArg", pkg.get().getName());
        }
        return "redirect:/cart/index";
    }

    /**
     * Form gửi items[0].packageId, items[0].consultantId, items[0].preferredDate, items[0].preferredTime...
     * Ngày gõ sai kiểu (typeMismatch) thì bỏ qua ô đó, giữ giá trị cũ.
     */
    @PostMapping("/update")
    public String update(@ModelAttribute("cartForm") CartUpdateForm form, BindingResult result,
                         @RequestParam(defaultValue = "") String next, RedirectAttributes redirectAttributes) {
        for (int i = 0; i < form.getItems().size(); i++) {
            CartItem item = form.getItems().get(i);
            if (item.getPackageId() == null || result.hasFieldErrors("items[" + i + "].preferredDate")) {
                continue;
            }
            cartService.update(item.getPackageId(), item.getConsultantId(), item.getPreferredDate(), item.getPreferredTime());
        }
        if ("checkout".equals(next)) {
            return "redirect:/booking/checkout";
        }
        redirectAttributes.addFlashAttribute("successKey", "cart.update.success");
        return "redirect:/cart/index";
    }

    @PostMapping("/remove/{id}")
    public String remove(@PathVariable Integer id, RedirectAttributes redirectAttributes) {
        cartService.remove(id);
        redirectAttributes.addFlashAttribute("successKey", "cart.remove.success");
        return "redirect:/cart/index";
    }

    @PostMapping("/clear")
    public String clear(RedirectAttributes redirectAttributes) {
        cartService.clear();
        redirectAttributes.addFlashAttribute("successKey", "cart.clear.success");
        return "redirect:/cart/index";
    }
}
