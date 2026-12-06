package poly.edu.controller.admin;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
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
import poly.edu.dto.AdminForms.ConsultantForm;
import poly.edu.entity.Account;
import poly.edu.entity.Consultant;
import poly.edu.service.AccountService;
import poly.edu.service.ConsultantService;
import poly.edu.service.FileStorageService;

import java.io.IOException;

/**
 * Quản lý chuyên viên (DATA-04) - chỉ ADMIN.
 *
 * | URL                              | Method | Việc                                    |
 * |----------------------------------|--------|-----------------------------------------|
 * | /admin/consultant/index          | GET    | Danh sách, lọc theo chuyên môn          |
 * | /admin/consultant/create         | GET/POST | Thêm                                  |
 * | /admin/consultant/edit/{id}      | GET    | Form sửa                                |
 * | /admin/consultant/update         | POST   | Lưu sửa                                 |
 * | /admin/consultant/toggle/{id}    | POST   | Khóa / mở                               |
 * | /admin/consultant/delete/{id}    | POST   | Xóa (đã có lịch / gói thì không xóa)    |
 */
@Slf4j
@Controller
@RequestMapping("/admin/consultant")
@RequiredArgsConstructor
public class AdminConsultantController {

    private final ConsultantService consultantService;
    private final AccountService accountService;
    private final FileStorageService fileStorageService;

    @GetMapping({"", "/", "/index"})
    public String index(@RequestParam(required = false) String specialty, Model model) {
        model.addAttribute("consultants", consultantService.filterBySpecialty(specialty));
        model.addAttribute("specialties", consultantService.findSpecialties());
        model.addAttribute("specialty", specialty);
        return "admin/consultant/index";
    }

    @GetMapping("/create")
    public String createForm(Model model) {
        model.addAttribute("consultantForm", new ConsultantForm());
        return showForm(model);
    }

    @GetMapping("/edit/{id}")
    public String editForm(@PathVariable Integer id, Model model, RedirectAttributes redirectAttributes) {
        return consultantService.findById(id).map(c -> {
            model.addAttribute("consultantForm", ConsultantService.toForm(c));
            return showForm(model);
        }).orElseGet(() -> {
            redirectAttributes.addFlashAttribute("errorKey", "admin.notFound");
            return "redirect:/admin/consultant/index";
        });
    }

    @PostMapping("/create")
    public String create(@Valid @ModelAttribute("consultantForm") ConsultantForm form, BindingResult result,
                         Model model, RedirectAttributes redirectAttributes) {
        form.setId(null);
        return save(form, result, model, redirectAttributes);
    }

    @PostMapping("/update")
    public String update(@Valid @ModelAttribute("consultantForm") ConsultantForm form, BindingResult result,
                         Model model, RedirectAttributes redirectAttributes) {
        if (form.getId() == null || consultantService.findById(form.getId()).isEmpty()) {
            redirectAttributes.addFlashAttribute("errorKey", "admin.notFound");
            return "redirect:/admin/consultant/index";
        }
        return save(form, result, model, redirectAttributes);
    }

    @PostMapping("/toggle/{id}")
    public String toggle(@PathVariable Integer id, RedirectAttributes redirectAttributes) {
        consultantService.toggleActive(id).ifPresentOrElse(
                active -> redirectAttributes.addFlashAttribute("successKey", active ? "admin.unlocked" : "admin.locked"),
                () -> redirectAttributes.addFlashAttribute("errorKey", "admin.notFound"));
        return "redirect:/admin/consultant/index";
    }

    @PostMapping("/delete/{id}")
    public String delete(@PathVariable Integer id, RedirectAttributes redirectAttributes) {
        switch (consultantService.delete(id)) {
            case OK -> redirectAttributes.addFlashAttribute("successKey", "admin.deleted");
            case IN_USE -> redirectAttributes.addFlashAttribute("errorKey", "admin.consultant.inUse");
            case NOT_FOUND -> redirectAttributes.addFlashAttribute("errorKey", "admin.notFound");
        }
        return "redirect:/admin/consultant/index";
    }

    private String save(ConsultantForm form, BindingResult result, Model model, RedirectAttributes redirectAttributes) {
        if (!result.hasFieldErrors("email") && consultantService.emailUsedByOther(form.getEmail(), form.getId())) {
            result.rejectValue("email", "account.email.exists");
        }
        // Tài khoản gắn kèm: phải tồn tại, có vai trò CONSULTANT và chưa gắn với chuyên viên khác
        if (form.getUsername() != null && !form.getUsername().isBlank()) {
            boolean validAccount = accountService.findById(form.getUsername())
                    .filter(a -> Account.ROLE_CONSULTANT.equals(a.getRole())).isPresent();
            if (!validAccount) {
                result.rejectValue("username", "admin.consultant.account.invalid");
            } else if (consultantService.accountLinkedToOther(form.getUsername(), form.getId())) {
                result.rejectValue("username", "admin.consultant.account.linked");
            }
        }
        MultipartFile file = form.getAvatarFile();
        boolean hasFile = file != null && !file.isEmpty();
        if (hasFile && !fileStorageService.isImage(file)) {
            result.rejectValue("avatarFile", "admin.image.type");
        } else if (hasFile && fileStorageService.isTooLarge(file)) {
            result.rejectValue("avatarFile", "booking.attachment.size");
        }
        if (result.hasErrors()) {
            return showForm(model);
        }
        String avatar = form.getAvatar();
        if (hasFile) {
            try {
                avatar = fileStorageService.storePublicImage(file, FileStorageService.CONSULTANTS);
            } catch (IOException e) {
                log.error("Không lưu được ảnh chuyên viên", e);
                result.rejectValue("avatarFile", "booking.attachment.saveError");
                return showForm(model);
            }
        }
        Consultant saved = consultantService.save(form, avatar);
        redirectAttributes.addFlashAttribute("successKey", "admin.saved");
        redirectAttributes.addFlashAttribute("messageArg", saved.getFullName());
        return "redirect:/admin/consultant/index";
    }

    private String showForm(Model model) {
        model.addAttribute("consultantAccounts", accountService.findConsultantAccounts());
        return "admin/consultant/form";
    }
}
