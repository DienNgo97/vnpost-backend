package vn.vnpost.map.mapsvc.auth;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import com.google.auth.oauth2.GoogleCredentials;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthException;
import com.google.firebase.auth.FirebaseToken;

/**
 * Verifies phone sign-in with Firebase Admin. Needs the service account JSON at
 * FIREBASE_CREDENTIALS_FILE (kept outside git). Without it, phone sign-in answers 503.
 */
@Component
public class FirebasePhoneTokenVerifier implements PhoneTokenVerifier {

    private static final Logger log = LoggerFactory.getLogger(FirebasePhoneTokenVerifier.class);

    private final FirebaseAuth auth;

    public FirebasePhoneTokenVerifier(@Value("${app.firebase.credentials-file:}") String credentialsFile) {
        this.auth = init(credentialsFile);
    }

    private static FirebaseAuth init(String credentialsFile) {
        if (credentialsFile == null || credentialsFile.isBlank()) {
            log.info("Firebase not configured (FIREBASE_CREDENTIALS_FILE empty): phone sign-in disabled");
            return null;
        }
        try (InputStream in = new FileInputStream(credentialsFile)) {
            FirebaseOptions options = FirebaseOptions.builder()
                    .setCredentials(GoogleCredentials.fromStream(in))
                    .build();
            FirebaseApp app = FirebaseApp.getApps().isEmpty() ? FirebaseApp.initializeApp(options) : FirebaseApp.getInstance();
            return FirebaseAuth.getInstance(app);
        } catch (IOException ex) {
            log.error("Could not read Firebase credentials file: {}", ex.getMessage());
            return null;
        }
    }

    @Override
    public String verifiedPhone(String idToken) {
        if (auth == null) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Phone sign-in is not configured");
        }
        try {
            FirebaseToken token = auth.verifyIdToken(idToken, true);
            Object phone = token.getClaims().get("phone_number");
            if (phone == null) {
                throw new InvalidCredentialsException("Token has no verified phone number");
            }
            return phone.toString();
        } catch (FirebaseAuthException ex) {
            throw new InvalidCredentialsException("Invalid phone sign-in token");
        }
    }
}
