package vn.vnpost.map.mapsvc.auth;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import vn.vnpost.map.common.security.JwtService;
import vn.vnpost.map.common.security.Role;
import vn.vnpost.map.mapsvc.user.AppUser;
import vn.vnpost.map.mapsvc.user.AppUserRepository;
import vn.vnpost.map.mapsvc.user.MeController.UserDto;

/** Sign-in for map users: email + one-time code, or phone through Firebase. */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final OtpService otp;
    private final PhoneTokenVerifier phoneVerifier;
    private final RefreshTokenService refreshTokens;
    private final JwtService jwt;
    private final AppUserRepository users;

    public AuthController(OtpService otp, PhoneTokenVerifier phoneVerifier, RefreshTokenService refreshTokens,
                          JwtService jwt, AppUserRepository users) {
        this.otp = otp;
        this.phoneVerifier = phoneVerifier;
        this.refreshTokens = refreshTokens;
        this.jwt = jwt;
        this.users = users;
    }

    @PostMapping("/email/otp")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public void requestEmailCode(@Valid @RequestBody EmailRequest body) {
        otp.sendCode(body.email());
    }

    @PostMapping("/email/verify")
    @Transactional
    public TokenResponse verifyEmail(@Valid @RequestBody EmailVerifyRequest body) {
        if (!otp.verify(body.email(), body.code())) {
            throw new InvalidCredentialsException("Wrong or expired code");
        }
        String email = OtpService.normalizeEmail(body.email());
        AppUser user = users.findByEmail(email).orElseGet(() -> users.save(AppUser.withEmail(email)));
        return signIn(user);
    }

    @PostMapping("/phone/verify")
    @Transactional
    public TokenResponse verifyPhone(@Valid @RequestBody PhoneVerifyRequest body) {
        String phone = phoneVerifier.verifiedPhone(body.idToken());
        AppUser user = users.findByPhone(phone).orElseGet(() -> users.save(AppUser.withPhone(phone)));
        return signIn(user);
    }

    @PostMapping("/refresh")
    @Transactional
    public TokenResponse refresh(@Valid @RequestBody RefreshRequest body) {
        long userId = refreshTokens.consume(body.refreshToken());
        AppUser user = users.findById(userId).orElseThrow(() -> new InvalidCredentialsException("User no longer exists"));
        return signIn(user);
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(@Valid @RequestBody RefreshRequest body) {
        refreshTokens.revoke(body.refreshToken());
    }

    private TokenResponse signIn(AppUser user) {
        user.markLogin();
        String access = jwt.issueAccessToken(String.valueOf(user.getId()), List.of(Role.USER));
        return new TokenResponse(access, refreshTokens.issue(user.getId()), UserDto.of(user));
    }

    public record EmailRequest(@NotBlank @Email @Size(max = 190) String email) {
    }

    public record EmailVerifyRequest(@NotBlank @Email @Size(max = 190) String email,
                                     @NotBlank @Pattern(regexp = "\\d{6}") String code) {
    }

    public record PhoneVerifyRequest(@NotBlank String idToken) {
    }

    public record RefreshRequest(@NotBlank String refreshToken) {
    }

    public record TokenResponse(String accessToken, String refreshToken, UserDto user) {
    }
}
