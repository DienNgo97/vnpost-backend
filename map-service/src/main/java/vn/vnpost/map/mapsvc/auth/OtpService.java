package vn.vnpost.map.mapsvc.auth;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.HexFormat;
import java.util.Locale;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

/**
 * Email one-time codes kept in Redis: only a SHA-256 hash of the code is stored, it expires
 * after app.auth.otp-ttl, and both sending and guessing are limited per address.
 */
@Service
public class OtpService {

    private static final SecureRandom RANDOM = new SecureRandom();

    private final StringRedisTemplate redis;
    private final OtpSender sender;
    private final AuthProperties props;

    public OtpService(StringRedisTemplate redis, OtpSender sender, AuthProperties props) {
        this.redis = redis;
        this.sender = sender;
        this.props = props;
    }

    public static String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    public void sendCode(String rawEmail) {
        String email = normalizeEmail(rawEmail);
        String sendsKey = "otp:sends:" + email;
        Long sends = redis.opsForValue().increment(sendsKey);
        if (sends != null && sends == 1) {
            redis.expire(sendsKey, props.otpSendWindow());
        }
        if (sends != null && sends > props.otpMaxSends()) {
            throw new TooManyRequestsException("Too many codes requested; try again later");
        }
        String code = String.format("%06d", RANDOM.nextInt(1_000_000));
        redis.opsForValue().set(codeKey(email), hash(email, code), props.otpTtl());
        redis.delete(attemptsKey(email));
        sender.send(email, code);
    }

    /** @return true when the code is right; a used or exhausted code is removed. */
    public boolean verify(String rawEmail, String code) {
        String email = normalizeEmail(rawEmail);
        String stored = redis.opsForValue().get(codeKey(email));
        if (stored == null) {
            return false;
        }
        Long attempts = redis.opsForValue().increment(attemptsKey(email));
        if (attempts != null && attempts == 1) {
            redis.expire(attemptsKey(email), props.otpTtl());
        }
        if (attempts != null && attempts > props.otpMaxAttempts()) {
            redis.delete(codeKey(email));
            throw new TooManyRequestsException("Too many wrong codes; request a new one");
        }
        boolean ok = MessageDigest.isEqual(stored.getBytes(StandardCharsets.UTF_8),
                hash(email, code).getBytes(StandardCharsets.UTF_8));
        if (ok) {
            redis.delete(codeKey(email));
            redis.delete(attemptsKey(email));
        }
        return ok;
    }

    private static String codeKey(String email) {
        return "otp:code:" + email;
    }

    private static String attemptsKey(String email) {
        return "otp:attempts:" + email;
    }

    private static String hash(String email, String code) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest((email + ":" + code).getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ex);
        }
    }
}
