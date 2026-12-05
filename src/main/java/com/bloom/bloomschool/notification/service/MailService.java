package com.bloom.bloomschool.notification.service;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.web.util.HtmlUtils;

@Service
@RequiredArgsConstructor
public class MailService {
    private final JavaMailSender javaMailSender;

    @Value("${app.mail.from.address}")
    private String mailUsername;

    public void sendOtp(String email, String firstName, String otp) throws MessagingException {
        String safeName = HtmlUtils.htmlEscape(firstName == null ? "User" : firstName);
        String safeOtp = HtmlUtils.htmlEscape(otp == null ? "" : otp);

        String content = """
                <html>
                <body>
                <h3>Dear %s,</h3>
                <p>Your One-Time Password (OTP) is: <strong>%s</strong></p>
                <br>
                <p>This OTP will expire in 5 minutes.</p>
                <p>If you did not request this, please ignore this email.</p>
                <p>Best Regards,</p>
                <p><strong>System Admin</strong></p>
                </body>
                </html>
                """.formatted(safeName, safeOtp);

        sendHtmlEmail(email, "OTP Verification", content);
    }

    public void sendPasswordChangeConfirmation(String email, String firstName) throws MessagingException {
        String safeName = HtmlUtils.htmlEscape(firstName == null ? "User" : firstName);

        String content = """
                <html>
                <body>
                <h3>Dear %s,</h3>
                <p>Your account password has been successfully changed.</p>
                <br>
                <p>If you did not make this change, please contact admin or reset your password.</p>
                <p>Best Regards,</p>
                <p><strong>System Admin</strong></p>
                </body>
                </html>
                """.formatted(safeName);

        sendHtmlEmail(email, "Password changed confirmation", content);
    }

    public void sendRegistrationEmail(
            String schoolName,
            String email,
            String firstName,
            String userName,
            String password,
            String systemUrl
    ) throws MessagingException {
        String safeSchool = HtmlUtils.htmlEscape(schoolName == null ? "Bloom School" : schoolName);
        String safeName = HtmlUtils.htmlEscape(firstName == null ? "User" : firstName);
        String safeUser = HtmlUtils.htmlEscape(userName == null ? "" : userName);
        String safePass = HtmlUtils.htmlEscape(password == null ? "" : password);

        String content = """
                <html>
                <body>
                <h3>Dear %s,</h3>
                <p>Welcome to %s. Your account has been created successfully.</p>
                <p>Your login credentials are as follows:</p>
                <p><strong>Username:</strong> %s</p>
                <p><strong>Password:</strong> %s</p>
                %s
                <br>
                <p>Please make sure to change your password after first login.</p>
                <p>Best Regards,</p>
                <p>System Admin</p>
                </body>
                </html>
                """.formatted(safeName, safeSchool, safeUser, safePass, loginLinkHtml(systemUrl));

        sendHtmlEmail(email, safeSchool + " User Registration Confirmation", content);
    }

    private static String loginLinkHtml(String systemUrl) {
        if (systemUrl == null || systemUrl.isBlank()) {
            return "";
        }
        String trimmed = systemUrl.trim();
        if (!trimmed.startsWith("https://") && !trimmed.startsWith("http://")) {
            return "";
        }
        String safeUrl = HtmlUtils.htmlEscape(trimmed);
        return "<p>You can log in at: <a href=\"%s\">%s</a></p>".formatted(safeUrl, safeUrl);
    }

    private void sendHtmlEmail(String to, String subject, String htmlContent) throws MessagingException {
        if (to == null || to.isBlank()) {
            throw new IllegalArgumentException("Recipient email must not be blank");
        }
        MimeMessage mimeMessage = javaMailSender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, true, "UTF-8");
        helper.setFrom(mailUsername);
        helper.setTo(to);
        helper.setSubject(subject);
        helper.setText(htmlContent, true);
        javaMailSender.send(mimeMessage);
    }
}