document.querySelectorAll(".mobile-menu").forEach((button) => {
    button.addEventListener("click", () => {
        const nav = button.closest(".main-nav");
        const isOpen = nav.classList.toggle("menu-open");
        button.setAttribute("aria-expanded", String(isOpen));
    });
});

// Form đặt lịch: chọn gói tư vấn -> tự chọn chuyên viên phụ trách gói đó (đọc từ data-consultant).
// Chỉ là tiện ích giao diện; người dùng vẫn đổi được chuyên viên, server vẫn kiểm tra lại.
const packageSelect = document.getElementById("consultationPackageId");
const consultantSelect = document.getElementById("consultantId");
if (packageSelect && consultantSelect) {
    packageSelect.addEventListener("change", () => {
        const option = packageSelect.selectedOptions[0];
        const consultantId = option ? option.dataset.consultant : "";
        if (consultantId) {
            consultantSelect.value = consultantId;
        }
    });
}

// Nút / form có data-confirm="Câu hỏi?" -> hỏi lại trước khi gửi (xóa giỏ, xóa dữ liệu, hủy lịch...).
// Thymeleaf không cho chèn chữ vào onclick (chống XSS) nên dùng data-confirm + đoạn JS này.
document.querySelectorAll("[data-confirm]").forEach((el) => {
    const event = el.tagName === "FORM" ? "submit" : "click";
    el.addEventListener(event, (e) => {
        if (!window.confirm(el.dataset.confirm)) {
            e.preventDefault();
        }
    });
});
