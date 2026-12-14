package vn.vnpost.map.mapsvc.user;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** A map user who signed in with a verified email or phone number. */
@Entity
@Table(name = "app_user")
public class AppUser {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(length = 190)
    private String email;

    @Column(length = 20)
    private String phone;

    @Column(name = "display_name", nullable = false, length = 100)
    private String displayName;

    @Column(name = "fcm_token")
    private String fcmToken;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "last_login_at")
    private Instant lastLoginAt;

    protected AppUser() {
    }

    public static AppUser withEmail(String email) {
        AppUser u = new AppUser();
        u.email = email;
        u.displayName = email.substring(0, email.indexOf('@'));
        return u;
    }

    public static AppUser withPhone(String phone) {
        AppUser u = new AppUser();
        u.phone = phone;
        u.displayName = "Người dùng " + phone.substring(Math.max(0, phone.length() - 4));
        return u;
    }

    public void markLogin() {
        lastLoginAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public String getEmail() {
        return email;
    }

    public String getPhone() {
        return phone;
    }

    public String getDisplayName() {
        return displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    public String getFcmToken() {
        return fcmToken;
    }

    public void setFcmToken(String fcmToken) {
        this.fcmToken = fcmToken;
    }
}
