package poly.edu.controller;

import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.util.UriComponentsBuilder;
import poly.edu.service.CartService;
import poly.edu.service.SessionService;

/**
 * Dữ liệu dùng chung cho layout (header/menu), tự thêm vào Model của MỌI Controller.
 *
 * Vì sao cần: từ Thymeleaf 3.1 (Spring Boot 3+), View không còn đọc trực tiếp
 * #request / #session được nữa, nên Controller phải đưa dữ liệu vào Model.
 */
@ControllerAdvice
@RequiredArgsConstructor
public class GlobalModelAdvice {

    private final SessionService sessionService;
    private final CartService cartService;

    @ModelAttribute
    public void addLayoutAttributes(HttpServletRequest request, Model model) {
        // Dùng để tô màu menu đang chọn (th:classappend trong layout/header.html)
        model.addAttribute("currentPath", request.getRequestURI());
        // Link đổi ngôn ngữ giữ nguyên trang và tham số tìm kiếm hiện tại, chỉ thay ?lang=
        model.addAttribute("langUrlVi", buildLangUrl(request, "vi"));
        model.addAttribute("langUrlEn", buildLangUrl(request, "en"));
        // Người đang đăng nhập (null nếu là khách) -> header hiện menu theo vai trò
        model.addAttribute("currentUser", sessionService.getUser().orElse(null));
        // Số gói trong giỏ (giỏ lưu trong session)
        model.addAttribute("cartCount", cartService.getCount());
    }

    // /consultation/search?keyword=cv&lang=vi -> /consultation/search?keyword=cv&lang=en
    private String buildLangUrl(HttpServletRequest request, String lang) {
        return UriComponentsBuilder.fromPath(request.getRequestURI())
                .query(request.getQueryString())
                .replaceQueryParam("lang", lang)
                .build()
                .toUriString();
    }
}
