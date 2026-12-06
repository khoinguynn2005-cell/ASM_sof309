package poly.edu.controller.admin;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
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
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import poly.edu.dto.AdminForms.PackageForm;
import poly.edu.dto.PackageSearch;
import poly.edu.dto.PageLink;
import poly.edu.entity.ConsultationPackage;
import poly.edu.service.CategoryService;
import poly.edu.service.ConsultantService;
import poly.edu.service.ConsultationService;
import poly.edu.service.FileStorageService;

import java.io.IOException;

/**
 * Quản lý gói tư vấn (DATA-04) - chỉ ADMIN.
 *
 * | URL                          | Method | Việc                                               |
 * |------------------------------|--------|----------------------------------------------------|
 * | /admin/package/index, /page  | GET    | Danh sách: lọc, sắp xếp, phân trang                |
 * | /admin/package/create        | GET    | Form thêm                                          |
 * | /admin/package/create        | POST   | Lưu gói mới (có upload ảnh)                        |
 * | /admin/package/edit/{id}     | GET    | Form sửa                                           |
 * | /admin/package/update        | POST   | Lưu thay đổi                                       |
 * | /admin/package/delete/{id}   | POST   | Xóa (gói đã có người đặt thì không xóa được)       |
 */
@Slf4j
@Controller
@RequestMapping("/admin/package")
@RequiredArgsConstructor
public class AdminPackageController {

    private final ConsultationService consultationService;
    private final CategoryService categoryService;
    private final ConsultantService consultantService;
    private final FileStorageService fileStorageService;

    /** status: all | active | inactive. Dùng lại PackageSearch + câu JPQL tìm kiếm nâng cao của trang người dùng. */
    @GetMapping({"", "/", "/index", "/page"})
    public String index(@RequestParam(required = false) String keyword,
                        @RequestParam(required = false) String category,
                        @RequestParam(defaultValue = "all") String status,
                        @RequestParam(defaultValue = "newest") String sort,
                        @RequestParam(defaultValue = "1") int page,
                        Model model, HttpServletRequest request) {
        PackageSearch criteria = new PackageSearch();
        criteria.setKeyword(keyword);
        criteria.setCategoryId(category == null || category.isBlank() ? null : category);
        criteria.setActive("active".equals(status) ? Boolean.TRUE : "inactive".equals(status) ? Boolean.FALSE : null);
        criteria.setSort(PackageSearch.SORTS.contains(sort) ? sort : "newest");
        criteria.setPage(page);

        Page<ConsultationPackage> result = consultationService.search(criteria);
        model.addAttribute("page", result);
        model.addAttribute("packages", result.getContent());
        model.addAttribute("pageLinks", PageLink.build(result, request));
        model.addAttribute("criteria", criteria);
        model.addAttribute("status", status);
        model.addAttribute("categories", categoryService.findAll());
        model.addAttribute("sorts", PackageSearch.SORTS);
        return "admin/package/index";
    }

    @GetMapping("/create")
    public String createForm(Model model) {
        model.addAttribute("packageForm", new PackageForm());
        return showForm(model);
    }

    @GetMapping("/edit/{id}")
    public String editForm(@PathVariable Integer id, Model model, RedirectAttributes redirectAttributes) {
        return consultationService.findById(id)
                .map(pkg -> {
                    model.addAttribute("packageForm", ConsultationService.toForm(pkg));
                    return showForm(model);
                })
                .orElseGet(() -> {
                    redirectAttributes.addFlashAttribute("errorKey", "admin.notFound");
                    return "redirect:/admin/package/index";
                });
    }

    @PostMapping("/create")
    public String create(@Valid @ModelAttribute("packageForm") PackageForm form, BindingResult result,
                         Model model, RedirectAttributes redirectAttributes) {
        form.setId(null);   // thêm mới: không nhận id từ form (chống sửa HTML để ghi đè gói khác)
        return save(form, result, model, redirectAttributes);
    }

    @PostMapping("/update")
    public String update(@Valid @ModelAttribute("packageForm") PackageForm form, BindingResult result,
                         Model model, RedirectAttributes redirectAttributes) {
        if (form.getId() == null || consultationService.findById(form.getId()).isEmpty()) {
            redirectAttributes.addFlashAttribute("errorKey", "admin.notFound");
            return "redirect:/admin/package/index";
        }
        return save(form, result, model, redirectAttributes);
    }

    @PostMapping("/delete/{id}")
    public String delete(@PathVariable Integer id, RedirectAttributes redirectAttributes) {
        switch (consultationService.delete(id)) {
            case OK -> redirectAttributes.addFlashAttribute("successKey", "admin.deleted");
            case IN_USE -> redirectAttributes.addFlashAttribute("errorKey", "admin.package.inUse");
            case NOT_FOUND -> redirectAttributes.addFlashAttribute("errorKey", "admin.notFound");
        }
        return "redirect:/admin/package/index";
    }

    /** Phần chung của thêm và sửa: kiểm tra thêm -> lưu ảnh -> lưu gói -> PRG. */
    private String save(PackageForm form, BindingResult result, Model model, RedirectAttributes redirectAttributes) {
        if (!result.hasFieldErrors("categoryId") && form.getCategoryId() != null
                && categoryService.findById(form.getCategoryId()).isEmpty()) {
            result.rejectValue("categoryId", "admin.package.category.invalid");
        }
        if (form.getConsultantId() != null && consultantService.findById(form.getConsultantId()).isEmpty()) {
            result.rejectValue("consultantId", "booking.consultant.invalid");
        }
        MultipartFile file = form.getImageFile();
        boolean hasFile = file != null && !file.isEmpty();
        if (hasFile && !fileStorageService.isImage(file)) {
            result.rejectValue("imageFile", "admin.image.type");
        } else if (hasFile && fileStorageService.isTooLarge(file)) {
            result.rejectValue("imageFile", "booking.attachment.size");
        }
        if (result.hasErrors()) {
            return showForm(model);
        }

        String image = form.getImage();
        if (hasFile) {
            try {
                image = fileStorageService.storePublicImage(file, FileStorageService.PACKAGES);   // ảnh mới thay ảnh cũ
            } catch (IOException e) {
                log.error("Không lưu được ảnh gói tư vấn", e);
                result.rejectValue("imageFile", "booking.attachment.saveError");
                return showForm(model);
            }
        }
        ConsultationPackage saved = consultationService.save(form, image);
        redirectAttributes.addFlashAttribute("successKey", "admin.saved");
        redirectAttributes.addFlashAttribute("messageArg", saved.getName());
        return "redirect:/admin/package/edit/" + saved.getId();
    }

    private String showForm(Model model) {
        model.addAttribute("categories", categoryService.findAll());
        model.addAttribute("consultants", consultantService.findAll());
        return "admin/package/form";
    }
}
