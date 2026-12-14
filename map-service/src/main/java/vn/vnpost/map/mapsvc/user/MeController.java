package vn.vnpost.map.mapsvc.user;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.transaction.annotation.Transactional;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
import vn.vnpost.map.common.web.NotFoundException;

@RestController
@RequestMapping("/api/me")
public class MeController {

    private final AppUserRepository users;
    private final CurrentUser currentUser;

    public MeController(AppUserRepository users, CurrentUser currentUser) {
        this.users = users;
        this.currentUser = currentUser;
    }

    @GetMapping
    public UserDto me() {
        return UserDto.of(load());
    }

    /** Updates the display name and/or the device token used for push notifications (FCM). */
    @PatchMapping
    @Transactional
    public UserDto update(@Valid @RequestBody UpdateMe body) {
        AppUser user = load();
        if (body.displayName() != null && !body.displayName().isBlank()) {
            user.setDisplayName(body.displayName().trim());
        }
        if (body.fcmToken() != null) {
            user.setFcmToken(body.fcmToken().isBlank() ? null : body.fcmToken());
        }
        return UserDto.of(user);
    }

    private AppUser load() {
        return users.findById(currentUser.requireId()).orElseThrow(() -> new NotFoundException("User not found"));
    }

    public record UpdateMe(@Size(max = 100) String displayName, @Size(max = 255) String fcmToken) {
    }

    public record UserDto(long id, String displayName, String email, String phone) {

        public static UserDto of(AppUser u) {
            return new UserDto(u.getId(), u.getDisplayName(), u.getEmail(), u.getPhone());
        }
    }
}
