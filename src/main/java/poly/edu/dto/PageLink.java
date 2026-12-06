package poly.edu.dto;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.data.domain.Page;
import org.springframework.web.util.UriComponentsBuilder;

import java.util.ArrayList;
import java.util.List;

/**
 * Một nút của thanh phân trang (QUERY-02): First, Previous, các số trang, Next, Last.
 *
 * url được dựng từ URL HIỆN TẠI, chỉ thay tham số ?page= -> chuyển trang vẫn GIỮ NGUYÊN
 * điều kiện tìm kiếm (keyword, category, min, max, sort...).
 *
 * @param type     first | prev | number | next | last (View dùng để chọn chữ hiển thị)
 * @param number   số trang (bắt đầu từ 1)
 * @param url      đường dẫn tới trang đó
 * @param active   đang ở trang này
 * @param disabled không bấm được (vd: đang ở trang đầu thì First/Previous mờ đi)
 */
public record PageLink(String type, int number, String url, boolean active, boolean disabled) {

    /** Số nút số trang hiển thị quanh trang hiện tại. */
    private static final int WINDOW = 5;

    public static List<PageLink> build(Page<?> page, HttpServletRequest request) {
        List<PageLink> links = new ArrayList<>();
        int total = Math.max(page.getTotalPages(), 1);
        int current = page.getNumber() + 1;   // Page của Spring đếm từ 0

        links.add(link("first", 1, request, false, current == 1));
        links.add(link("prev", Math.max(current - 1, 1), request, false, current == 1));

        int start = Math.max(1, Math.min(current - WINDOW / 2, total - WINDOW + 1));
        int end = Math.min(total, start + WINDOW - 1);
        for (int i = start; i <= end; i++) {
            links.add(link("number", i, request, i == current, false));
        }

        links.add(link("next", Math.min(current + 1, total), request, false, current == total));
        links.add(link("last", total, request, false, current == total));
        return links;
    }

    /**
     * Chép lại MỌI tham số của request hiện tại (keyword, category, min, max, sort, lang...) rồi thay page.
     * Đọc từ getParameterMap() (đã giải mã) và encode() lại -> từ khóa tiếng Việt vẫn đúng trên URL.
     */
    private static PageLink link(String type, int number, HttpServletRequest request, boolean active, boolean disabled) {
        UriComponentsBuilder builder = UriComponentsBuilder.fromPath(request.getRequestURI());
        request.getParameterMap().forEach((name, values) -> {
            if (!"page".equals(name)) {
                builder.queryParam(name, (Object[]) values);
            }
        });
        String url = builder.queryParam("page", number).build().encode().toUriString();
        return new PageLink(type, number, url, active, disabled);
    }
}
