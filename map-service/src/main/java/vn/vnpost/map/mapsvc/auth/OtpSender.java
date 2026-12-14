package vn.vnpost.map.mapsvc.auth;

/** Delivers a one-time code to an email address. */
public interface OtpSender {

    void send(String email, String code);
}
