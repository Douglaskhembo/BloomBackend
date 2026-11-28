package com.bloom.bloomschool.notification.service;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class MailService {
    private final JavaMailSender javaMailSender;

    @Value("${app.mail.from.address}")
    private String mailUsername;

    public void sendOtp(String email, String firstName, String otp) throws MessagingException {
        MimeMessage mimeMessage = javaMailSender.createMimeMessage();
        MimeMessageHelper mimeMessageHelper = new MimeMessageHelper(mimeMessage, true, "UTF-8");

        mimeMessageHelper.setFrom(mailUsername);
        mimeMessageHelper.setTo(email);
        mimeMessageHelper.setSubject("OTP Verification");

        String content = "<html>" +
                "<body>" +
                "<h3>Dear " + firstName + ",</h3>" +
                "<p>Your One-Time Password (OTP) is: <strong>" + otp + "</strong></p>" +
                "<br>" +
                "<p>This OTP will expire in 5 minutes.</p>" +
                "<p>If you did not request this, please ignore this email.</p>" +
                "<p>Best Regards,</p>" +
                "<p><strong>System Admin</strong></p>" +
                "</body>" +
                "</html>";

        mimeMessageHelper.setText(content, true);
        javaMailSender.send(mimeMessage);
    }

    public void sendPasswordChangeConfirmation(String email, String firstName) throws MessagingException{
        MimeMessage mimeMessage = javaMailSender.createMimeMessage();
        MimeMessageHelper mimeMessageHelper = new MimeMessageHelper(mimeMessage, true, "UTF-8");

        mimeMessageHelper.setFrom(mailUsername);
        mimeMessageHelper.setTo(email);
        mimeMessageHelper.setSubject("Password changed confirmation");

        String content = "<html>" +
                "<body>" +
                "<h3>Dear " + firstName + ",</h3>" +
                "<p>Your account password has been successfully changed. </p>" +
                "<br>" +
                "<p>If you did not make this change, please contact admin or reset your password.</p>" +
                "<p>Best Regards,</p>" +
                "<p><strong>System Admin</strong></p>" +
                "</body>" +
                "</html>";
        mimeMessageHelper.setText(content, true);
        javaMailSender.send(mimeMessage);
    }

    private static String loginLinkHtml(String systemUrl) {
        if (systemUrl == null || systemUrl.isBlank()) return "";
        return "<p>You can log in at: <a href='" + systemUrl + "'>" + systemUrl + "</a></p>";
    }

    public void sendRegistrationEmail(String schoolName, String email, String firstName, String userName, String password, String systemUrl) throws MessagingException {
        MimeMessage mimeMessage = javaMailSender.createMimeMessage();
        MimeMessageHelper mimeMessageHelper = new MimeMessageHelper(mimeMessage, true);

        mimeMessageHelper.setFrom(mailUsername);
        mimeMessageHelper.setTo(email);
        mimeMessageHelper.setSubject(schoolName + " User Registration Confirmation");

        String content = "<html>" +
                "<body>" +
                "<h3>Dear " + firstName + "</h3>" +
                "<p>Welcome to " + schoolName +". Your account has been created successfully.</p>" +
                "<p>Your login credentials are as follows:</p>" +
                "<p><strong>Username:</strong> "+userName+"</p>" +
                "<p><strong>Password:</strong> "+password+"</p>" +
                loginLinkHtml(systemUrl) +
                "<br>" +
                "<p>Please make sure to change your password after first login.</p>" +
                "<p>Best Regards,</p>" +
                "<p>System Admin</p>" +
                "</body>" +
                "<html>";

        mimeMessageHelper.setText(content, true);
        javaMailSender.send(mimeMessage);
    }
}