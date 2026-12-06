package poly.edu.controller.admin;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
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
import poly.edu.dto.AdminForms.AccountAdminForm;
import poly.edu.dto.PageLink;
import poly.edu.entity.Account;
import poly.edu.service.AccountService;
import poly.edu.service.SessionService;

/**
 * Quản lý tài khoản (DATA-04) - chỉ ADMIN: tìm theo username / email / role, thêm, sửa, phân quyền,
 * khóa / mở, xóa. Không hiển thị mật khẩu (kể cả dạng mã hóa).
 *
 * | URL                             | Method   |
 * |---------------------------------|----------|
 * | /admin/account/index            | GET      |
 * | /admin/account/create           | GET/POST |
 * | /admin/account/edit/{username}  | GET      |
 * | /admin/account/update           | POST     |
 * | /admin/account/toggle/{username}| POST     |
 * | /admin/account/delete/{username}| POST     |
 */
@Controller
@RequestMapping("/admin/account")
@RequiredArgsConstructor
public class AdminAccountController {

    private final AccountService accountService;
    private final SessionService sessionService;

    @GetMapping({"", "/", "/index"})
    public String index(@RequestParam(required = false) String keyword,
                        @RequestParam(required = false) String role,
                        @RequestParam(defaultValue = "1") int page,
                        Model model, HttpServletRequest request) {
        Page<Account> result = accountService.search(keyword, role, page);
        model.addAttribute("page", result);
        model.addAttribute("accounts", result.getContent());
        model.addAttribute("pageLinks", PageLink.build(result, request));
        model.addAttribute("keyword", keyword);
        model.addAttribute("role", role);
        model.addAttribute("roles", AccountService.ROLES);
        return "admin/account/index";
    }

    @GetMapping("/create")
    public String createForm(Model model) {
        model.addAttribute("accountForm", new AccountAdminForm());
        model.addAttribute("roles", AccountService.ROLES);
        return "admin/account/form";
    }

    @GetMapping("/edit/{username}")
    public String editForm(@PathVariable String username, Model model, RedirectAttributes redirectAttributes) {
        return accountService.findById(username).map(a -> {
            model.addAttribute("accountForm", AccountService.toAdminForm(a));
            model.addAttribute("roles", AccountService.ROLES);
            return "admin/account/form";
        }).orElseGet(() -> {
            redirectAttributes.addFlashAttribute("errorKey", "admin.notFound");
            return "redirect:/admin/account/index";
        });
    }

    @PostMapping("/create")
    public String create(@Valid @ModelAttribute("accountForm") AccountAdminForm form, BindingResult result,
                         Model model, RedirectAttributes redirectAttributes) {
        form.setEditing(false);
        if (!result.hasFieldErrors("username") && accountService.usernameExists(form.getUsername())) {
            result.rejectValue("username", "account.username.exists");
        }
        if (form.getPassword() == null || form.getPassword().isBlank()) {
            result.rejectValue("password", "account.password.NotBlank");   // thêm mới: bắt buộc có mật khẩu
        }
        return save(form, result, model, redirectAttributes);
    }

    @PostMapping("/update")
    public String update(@Valid @ModelAttribute("accountForm") AccountAdminForm form, BindingResult result,
                         Model model, RedirectAttributes redirectAttributes) {
        form.setEditing(true);
        if (accountService.findById(form.getUsername()).isEmpty()) {
            redirectAttributes.addFlashAttribute("errorKey", "admin.notFound");
            return "redirect:/admin/account/index";
        }
        // Admin sửa chính mình: không tự hạ quyền / tự khóa (tránh mất quyền quản trị)
        if (form.getUsername().equalsIgnoreCase(currentUsername())) {
            form.setRole(Account.ROLE_ADMIN);
            form.setActive(true);
        }
        return save(form, result, model, redirectAttributes);
    }

    @PostMapping("/toggle/{username}")
    public String toggle(@PathVariable String username, RedirectAttributes redirectAttributes) {
        switch (accountService.toggleActive(username, currentUsername())) {
            case OK -> redirectAttributes.addFlashAttribute("successKey", "admin.account.toggled");
            case SELF -> redirectAttributes.addFlashAttribute("errorKey", "admin.account.self");
            default -> redirectAttributes.addFlashAttribute("errorKey", "admin.notFound");
        }
        return "redirect:/admin/account/index";
    }

    @PostMapping("/delete/{username}")
    public String delete(@PathVariable String username, RedirectAttributes redirectAttributes) {
        switch (accountService.delete(username, currentUsername())) {
            case OK -> redirectAttributes.addFlashAttribute("successKey", "admin.deleted");
            case SELF -> redirectAttributes.addFlashAttribute("errorKey", "admin.account.self");
            case IN_USE -> redirectAttributes.addFlashAttribute("errorKey", "admin.account.inUse");
            case NOT_FOUND -> redirectAttributes.addFlashAttribute("errorKey", "admin.notFound");
        }
        return "redirect:/admin/account/index";
    }

    private String save(AccountAdminForm form, BindingResult result, Model model, RedirectAttributes redirectAttributes) {
        if (form.getPassword() != null && !form.getPassword().isBlank() && form.getPassword().length() < 6) {
            result.rejectValue("password", "account.password.Size");
        }
        if (!result.hasFieldErrors("email") && form.getEmail() != null
                && (form.isEditing() ? accountService.emailUsedByOther(form.getEmail(), form.getUsername())
                                     : accountService.emailExists(form.getEmail()))) {
            result.rejectValue("email", "account.email.exists");
        }
        if (!AccountService.ROLES.contains(form.getRole())) {
            result.rejectValue("role", "admin.account.role.NotBlank");
        }
        if (result.hasErrors()) {
            form.setPassword(null);
            model.addAttribute("roles", AccountService.ROLES);
            return "admin/account/form";
        }
        Account saved = accountService.saveByAdmin(form);
        redirectAttributes.addFlashAttribute("successKey", "admin.saved");
        redirectAttributes.addFlashAttribute("messageArg", saved.getUsername());
        return "redirect:/admin/account/index";
    }

    private String currentUsername() {
        return sessionService.getUser().orElseThrow().getUsername();
    }
}
