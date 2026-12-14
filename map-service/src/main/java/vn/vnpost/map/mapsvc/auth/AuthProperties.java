package vn.vnpost.map.mapsvc.auth;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * @param otpTtl           how long an email code stays valid
 * @param otpMaxAttempts   wrong guesses allowed per code
 * @param otpMaxSends      codes that can be sent to one address per send window
 * @param otpSendWindow    window for otpMaxSends
 * @param logOtp           write codes to the log instead of failing when Gmail is not configured (local/dev only)
 */
@ConfigurationProperties(prefix = "app.auth")
public record AuthProperties(Duration otpTtl, int otpMaxAttempts, int otpMaxSends, Duration otpSendWindow,
                             boolean logOtp, String mailFrom) {

    public AuthProperties {
        otpTtl = otpTtl == null ? Duration.ofMinutes(5) : otpTtl;
        otpMaxAttempts = otpMaxAttempts <= 0 ? 5 : otpMaxAttempts;
        otpMaxSends = otpMaxSends <= 0 ? 3 : otpMaxSends;
        otpSendWindow = otpSendWindow == null ? Duration.ofMinutes(15) : otpSendWindow;
    }
}
