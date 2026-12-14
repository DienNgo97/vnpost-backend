package vn.vnpost.map.common.security;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Security settings shared by every service. Secrets come from environment variables,
 * never from files committed to git.
 */
@ConfigurationProperties(prefix = "app.security")
public class AppSecurityProperties {

    private final Jwt jwt = new Jwt();
    private final Cors cors = new Cors();
    private final RateLimit rateLimit = new RateLimit();

    public Jwt getJwt() {
        return jwt;
    }

    public Cors getCors() {
        return cors;
    }

    public RateLimit getRateLimit() {
        return rateLimit;
    }

    public static class Jwt {
        /** Base64-encoded HMAC key, at least 256 bits. Set with APP_JWT_SECRET. */
        private String secret;
        private String issuer = "vnpost-map";
        private Duration accessTokenTtl = Duration.ofMinutes(15);
        private Duration refreshTokenTtl = Duration.ofDays(30);

        public String getSecret() {
            return secret;
        }

        public void setSecret(String secret) {
            this.secret = secret;
        }

        public String getIssuer() {
            return issuer;
        }

        public void setIssuer(String issuer) {
            this.issuer = issuer;
        }

        public Duration getAccessTokenTtl() {
            return accessTokenTtl;
        }

        public void setAccessTokenTtl(Duration accessTokenTtl) {
            this.accessTokenTtl = accessTokenTtl;
        }

        public Duration getRefreshTokenTtl() {
            return refreshTokenTtl;
        }

        public void setRefreshTokenTtl(Duration refreshTokenTtl) {
            this.refreshTokenTtl = refreshTokenTtl;
        }
    }

    public static class Cors {
        private List<String> allowedOrigins = new ArrayList<>(List.of("http://localhost:4200"));

        public List<String> getAllowedOrigins() {
            return allowedOrigins;
        }

        public void setAllowedOrigins(List<String> allowedOrigins) {
            this.allowedOrigins = allowedOrigins;
        }
    }

    public static class RateLimit {
        private boolean enabled = true;
        /** Requests per minute for anonymous callers, keyed by client IP. */
        private long guestPerMinute = 120;
        /** Requests per minute for signed-in callers, keyed by user id. */
        private long userPerMinute = 300;

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }

        public long getGuestPerMinute() {
            return guestPerMinute;
        }

        public void setGuestPerMinute(long guestPerMinute) {
            this.guestPerMinute = guestPerMinute;
        }

        public long getUserPerMinute() {
            return userPerMinute;
        }

        public void setUserPerMinute(long userPerMinute) {
            this.userPerMinute = userPerMinute;
        }
    }
}
