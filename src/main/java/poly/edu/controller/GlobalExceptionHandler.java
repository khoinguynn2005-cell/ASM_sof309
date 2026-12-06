package poly.edu.controller;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.support.RequestContextUtils;

/**
 * Xử lý lỗi chung cho mọi Controller (Controller nào tự có @ExceptionHandler thì cái đó được ưu tiên).
 * FlashMap: dữ liệu sống qua 1 lần redirect -> layout hiện thông báo errorKey.
 */
@ControllerAdvice
public class GlobalExceptionHandler {

    /**
     * File vượt spring.servlet.multipart.max-request-size (10MB): lỗi xảy ra lúc Spring đọc request,
     * TRƯỚC khi vào Controller, nên không bắt bằng BindingResult được.
     */
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public String handleMaxUploadSize(HttpServletRequest request) {
        RequestContextUtils.getOutputFlashMap(request).put("errorKey", "booking.attachment.size");
        return "redirect:/booking/form";
    }

    /**
     * Mã trên URL sai kiểu (vd /booking/detail/abc, /admin/package/edit/xyz): Spring không đổi được
     * sang số -> thay vì trang lỗi 400, quay về trang chủ kèm thông báo.
     */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public String handleTypeMismatch(HttpServletRequest request) {
        RequestContextUtils.getOutputFlashMap(request).put("errorKey", "common.invalidParam");
        return "redirect:/home/index";
    }
}
