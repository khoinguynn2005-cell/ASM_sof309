package poly.edu.controller.admin;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import poly.edu.dto.AdminForms.CategoryForm;
import poly.edu.entity.ConsultationCategory;
import poly.edu.service.CategoryService;

import java.util.Optional;

/**
 * Quản lý loại tư vấn (DATA-04) - chỉ ADMIN (AuthInterceptor chặn /admin/**).
 * Một trang: form ở trên (thêm / sửa), bảng danh sách ở dưới.
 *
 * | URL                          | Method | Việc                           |
 * |------------------------------|--------|--------------------------------|
 * | /admin/category/index        | GET    | Danh sách + form thêm mới      |
 * | /admin/category/edit/{id}    | GET    | Danh sách + form sửa loại {id} |
 * | /admin/category/create       | POST   | Thêm                           |
 * | /admin/category/update       | POST   | Cập nhật tên                   |
 * | /admin/category/delete/{id}  | POST   | Xóa (không xóa loại còn gói)   |
 */
@Controller
@RequestMapping("/admin/category")
@RequiredArgsConstructor
public class AdminCategoryController {

    private final CategoryService categoryService;

    @GetMapping({"", "/", "/index"})
    public String index(Model model) {
        model.addAttribute("categoryForm", new CategoryForm());
        model.addAttribute("editing", false);
        return showPage(model);
    }

    @GetMapping("/edit/{id}")
    public String edit(@PathVariable String id, Model model, RedirectAttributes redirectAttributes) {
        Optional<ConsultationCategory> category = categoryService.findById(id);
        if (category.isEmpty()) {
            redirectAttributes.addFlashAttribute("errorKey", "admin.notFound");
            return "redirect:/admin/category/index";
        }
        CategoryForm form = new CategoryForm();
        form.setId(category.get().getId());
        form.setName(category.get().getName());
        model.addAttribute("categoryForm", form);
        model.addAttribute("editing", true);
        return showPage(model);
    }

    @PostMapping("/create")
    public String create(@Valid @ModelAttribute("categoryForm") CategoryForm form, BindingResult result,
                         Model model, RedirectAttributes redirectAttributes) {
        if (!result.hasFieldErrors("id") && categoryService.idExists(form.getId())) {
            result.rejectValue("id", "admin.category.id.exists");
        }
        if (!result.hasFieldErrors("name") && categoryService.nameUsedByOther(form.getName(), null)) {
            result.rejectValue("name", "admin.category.name.exists");
        }
        if (result.hasErrors()) {
            model.addAttribute("editing", false);
            return showPage(model);
        }
        ConsultationCategory saved = categoryService.save(form);
        redirectAttributes.addFlashAttribute("successKey", "admin.saved");
        redirectAttributes.addFlashAttribute("messageArg", saved.getName());
        return "redirect:/admin/category/index";
    }

    @PostMapping("/update")
    public String update(@Valid @ModelAttribute("categoryForm") CategoryForm form, BindingResult result,
                         Model model, RedirectAttributes redirectAttributes) {
        if (!result.hasFieldErrors("id") && !categoryService.idExists(form.getId())) {
            redirectAttributes.addFlashAttribute("errorKey", "admin.notFound");
            return "redirect:/admin/category/index";
        }
        if (!result.hasFieldErrors("name") && categoryService.nameUsedByOther(form.getName(), form.getId())) {
            result.rejectValue("name", "admin.category.name.exists");
        }
        if (result.hasErrors()) {
            model.addAttribute("editing", true);
            return showPage(model);
        }
        ConsultationCategory saved = categoryService.save(form);
        redirectAttributes.addFlashAttribute("successKey", "admin.saved");
        redirectAttributes.addFlashAttribute("messageArg", saved.getName());
        return "redirect:/admin/category/index";
    }

    @PostMapping("/delete/{id}")
    public String delete(@PathVariable String id, RedirectAttributes redirectAttributes) {
        switch (categoryService.delete(id)) {
            case OK -> redirectAttributes.addFlashAttribute("successKey", "admin.deleted");
            case IN_USE -> redirectAttributes.addFlashAttribute("errorKey", "admin.category.inUse");
            case NOT_FOUND -> redirectAttributes.addFlashAttribute("errorKey", "admin.notFound");
        }
        return "redirect:/admin/category/index";
    }

    private String showPage(Model model) {
        model.addAttribute("categories", categoryService.findAll());
        model.addAttribute("packageCounts", categoryService.countPackages());
        return "admin/category/index";
    }
}
