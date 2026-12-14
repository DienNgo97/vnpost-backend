package vn.vnpost.map.mapsvc.auth;

import java.security.SecureRandom;
import java.util.Base64;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import vn.vnpost.map.common.security.AppSecurityProperties;

/** Opaque refresh tokens in Redis, rotated on every use so a stolen token works at most once. */
@Service
public class RefreshTokenService {

    private static final SecureRandom RANDOM = new SecureRandom();

    private final StringRedisTemplate redis;
    private final AppSecurityProperties security;

    public RefreshTokenService(StringRedisTemplate redis, AppSecurityProperties security) {
        this.redis = redis;
        this.security = security;
    }

    public String issue(long userId) {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        redis.opsForValue().set(key(token), String.valueOf(userId), security.getJwt().getRefreshTokenTtl());
        return token;
    }

    /** Consumes the token and returns its user id. */
    public long consume(String token) {
        String userId = redis.opsForValue().getAndDelete(key(token));
        if (userId == null) {
            throw new InvalidCredentialsException("Refresh token is invalid or expired");
        }
        return Long.parseLong(userId);
    }

    public void revoke(String token) {
        redis.delete(key(token));
    }

    private static String key(String token) {
        return "refresh:" + token;
    }
}
