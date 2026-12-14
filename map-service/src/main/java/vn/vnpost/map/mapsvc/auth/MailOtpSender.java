package vn.vnpost.map.mapsvc.auth;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.mail.MailProperties;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

/**
 * Sends codes through Gmail SMTP. When GMAIL_USERNAME is not set and app.auth.log-otp=true
 * (profiles local and dev), the code is written to the log so the flow can be tried without Gmail.
 */
@Component
public class MailOtpSender implements OtpSender {

    private static final Logger log = LoggerFactory.getLogger(MailOtpSender.class);

    private final ObjectProvider<JavaMailSender> mailSender;
    private final MailProperties mailProperties;
    private final AuthProperties props;

    public MailOtpSender(ObjectProvider<JavaMailSender> mailSender, MailProperties mailProperties, AuthProperties props) {
        this.mailSender = mailSender;
        this.mailProperties = mailProperties;
        this.props = props;
    }

    @Override
    public void send(String email, String code) {
        boolean mailConfigured = mailProperties.getUsername() != null && !mailProperties.getUsername().isBlank();
        if (!mailConfigured) {
            if (props.logOtp()) {
                log.info("[OTP chưa gửi mail vì thiếu GMAIL_USERNAME] {} -> {}", email, code);
                return;
            }
            throw new IllegalStateException("Email sending is not configured");
        }
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(props.mailFrom() == null || props.mailFrom().isBlank() ? mailProperties.getUsername() : props.mailFrom());
        message.setTo(email);
        message.setSubject("Mã đăng nhập VNPOST Map: " + code);
        message.setText("Mã đăng nhập của bạn là " + code + ". Mã có hiệu lực trong "
                + props.otpTtl().toMinutes() + " phút. Không chia sẻ mã này với ai.");
        mailSender.getObject().send(message);
    }
}
