package poly.edu.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

/**
 * Bảng Accounts: tài khoản đăng nhập.
 * Role: ADMIN / CONSULTANT / STUDENT. Một tài khoản có nhiều lịch đặt (1 - n).
 */
@Entity
@Table(name = "Accounts")
@Getter
@Setter
@NoArgsConstructor
public class Account {

    public static final String ROLE_ADMIN = "ADMIN";
    public static final String ROLE_CONSULTANT = "CONSULTANT";
    public static final String ROLE_STUDENT = "STUDENT";

    @Id
    @Column(name = "Username", length = 50)
    private String username;

    @Column(name = "Password", nullable = false, length = 100)
    private String password;

    @Column(name = "Fullname", nullable = false, length = 100)
    private String fullname;

    @Column(name = "Email", nullable = false, length = 100)
    private String email;

    @Column(name = "Role", nullable = false, length = 20)
    private String role = ROLE_STUDENT;

    @Column(name = "Active", nullable = false)
    private Boolean active = true;

    @OneToMany(mappedBy = "account")
    private List<Booking> bookings = new ArrayList<>();
}
