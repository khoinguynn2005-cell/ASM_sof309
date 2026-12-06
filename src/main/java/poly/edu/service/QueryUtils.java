package poly.edu.service;

import java.util.Locale;

/**
 * Hàm hỗ trợ dựng tham số cho câu truy vấn.
 */
public final class QueryUtils {

    private QueryUtils() {
    }

    /**
     * Mẫu tìm "chứa từ khóa" cho câu "lower(cot) like :keyword escape '!'".
     *   "Phỏng Vấn"  -> "%phỏng vấn%"
     *   "50%_off"    -> "%50!%!_off%"   (% và _ người dùng gõ được tìm đúng nghĩa đen, không thành ký tự đại diện)
     * Trả null khi từ khóa rỗng -> điều kiện bị bỏ qua.
     *
     * Vì sao không viết concat('%', :keyword, '%') trong JPQL: Hibernate dịch thành
     * cast(? as varchar(max)) trên SQL Server -> mất dấu tiếng Việt, "phỏng vấn" không ra kết quả.
     */
    public static String likePattern(String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return null;
        }
        String escaped = keyword.trim().toLowerCase(Locale.ROOT)
                .replace("!", "!!")
                .replace("%", "!%")
                .replace("_", "!_");
        return "%" + escaped + "%";
    }
}
