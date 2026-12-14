package vn.vnpost.map.mapsvc.auth;

/** Checks a Firebase ID token from phone sign-in and returns the verified phone number. */
public interface PhoneTokenVerifier {

    /** @throws InvalidCredentialsException when the token is invalid or has no phone number */
    String verifiedPhone(String idToken);
}
