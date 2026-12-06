package poly.edu.service;

import org.springframework.stereotype.Service;
import org.springframework.web.context.annotation.SessionScope;
import poly.edu.dto.CartItem;
import poly.edu.entity.ConsultationPackage;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Giỏ đặt lịch (CART-01) - ví dụ về Spring Bean có phạm vi SESSION.
 *
 * @SessionScope: Spring tạo MỘT object CartService riêng cho MỖI session (mỗi người dùng một giỏ),
 * khác với @Service thường (singleton: cả ứng dụng dùng chung 1 object).
 * Controller (singleton) vẫn inject được vì Spring đưa vào một proxy: mỗi lần gọi method, proxy
 * tìm đúng object CartService nằm trong session của request hiện tại.
 *
 * Mỗi gói chỉ có mặt 1 lần trong giỏ (key = id gói); muốn đặt 2 buổi thì đặt 2 lần.
 */
@Service
@SessionScope
public class CartService implements Serializable {

    // LinkedHashMap: giữ đúng thứ tự người dùng thêm vào
    private final Map<Integer, CartItem> items = new LinkedHashMap<>();

    /** Thêm gói; trả false nếu gói đã có trong giỏ. */
    public boolean add(ConsultationPackage pkg) {
        if (items.containsKey(pkg.getId())) {
            return false;
        }
        CartItem item = new CartItem();
        item.setPackageId(pkg.getId());
        item.setPackageName(pkg.getName());
        item.setImageUrl(pkg.getImageUrl());
        item.setPrice(pkg.getPrice());
        item.setDuration(pkg.getDuration());
        // Gợi ý sẵn: chuyên viên phụ trách gói, ngày mai; khung giờ để người dùng tự chọn
        if (pkg.getConsultant() != null && Boolean.TRUE.equals(pkg.getConsultant().getActive())) {
            item.setConsultantId(pkg.getConsultant().getId());
        }
        item.setPreferredDate(LocalDate.now().plusDays(1));
        items.put(pkg.getId(), item);
        return true;
    }

    /** Cập nhật chuyên viên / ngày / giờ của một gói trong giỏ. */
    public void update(Integer packageId, Integer consultantId, LocalDate date, String time) {
        CartItem item = items.get(packageId);
        if (item != null) {
            item.setConsultantId(consultantId);
            item.setPreferredDate(date);
            item.setPreferredTime(time == null || time.isBlank() ? null : time);
        }
    }

    public void remove(Integer packageId) {
        items.remove(packageId);
    }

    public void clear() {
        items.clear();
    }

    public List<CartItem> getItems() {
        return new ArrayList<>(items.values());
    }

    public int getCount() {
        return items.size();
    }

    public boolean isEmpty() {
        return items.isEmpty();
    }

    /** Tổng tiền tạm tính theo giá lúc thêm vào giỏ. */
    public double getTotal() {
        return items.values().stream().mapToDouble(CartItem::getPrice).sum();
    }
}
