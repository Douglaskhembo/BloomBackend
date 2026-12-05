package com.bloom.bloomschool.auth.service;

import com.bloom.bloomschool.auth.config.CustomUserDetails;
import com.bloom.bloomschool.auth.dto.*;
import com.bloom.bloomschool.notification.service.MailService;
import com.bloom.bloomschool.student.exceptions.BadRequestException;
import com.bloom.bloomschool.student.exceptions.ResourceNotFoundException;
import com.bloom.bloomschool.users.entity.PasswordHistory;
import com.bloom.bloomschool.users.entity.Roles;
import com.bloom.bloomschool.users.entity.User;
import com.bloom.bloomschool.users.repository.UserRepository;
import com.bloom.bloomschool.users.service.PasswordHistoryService;
import com.bloom.bloomschool.users.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import lombok.extern.slf4j.Slf4j;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.Set;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Transactional(readOnly = true)
@RequiredArgsConstructor
@Service
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final UserRepository userRepo;
    private final JwtService jwtService;
    private final OtpService otpService;
    private final MailService mailService;
    private final PasswordEncoder passwordEncoder;
    private final UserService userService;
    private static final int PASSWORD_EXPIRY_WARNING_DAYS = 3;
    private final PasswordHistoryService passwordHistoryService;

    private static final Map<String, String> REDIRECT = Map.of(
            "ADMIN",   "/admin",
            "TEACHER", "/teacher",
            "PARENT",  "/parent"
    );

    @Transactional(noRollbackFor = BadCredentialsException.class)
    public LoginResponse login(LoginRequestDTO req) {

        User user = userRepo.findByUsername(req.getUsername())
                .orElseThrow(() -> new BadCredentialsException("Invalid username or password"));

        if (!user.isActive() && !user.isFirstLogin())
            throw new RuntimeException("Account disabled please contact system administrator");

        if (user.isAccountLocked())
            throw new RuntimeException("Account locked please contact administrator");

        try {
            Authentication auth = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(req.getUsername(), req.getPassword())
            );
            user.setFailedLoginAttempts(0);
            userRepo.save(user);

            CustomUserDetails userDetails = (CustomUserDetails) auth.getPrincipal();
            user = userDetails.getUser();

            boolean expired = user.getPasswordExpiry() != null
                    && LocalDateTime.now().isAfter(user.getPasswordExpiry());

            //First time login password expired
            if (expired && user.isFirstLogin())
                throw new IllegalArgumentException("Temporary Password expired, contact admin");

            if (user.isFirstLogin() || expired)
                return issueOtpChallenge(user, OtpService.Purpose.SET_PASSWORD);

            if (user.isEnable2FA())
                return issueOtpChallenge(user,OtpService.Purpose.LOGIN);

            Set<String> permissions = extractPermissions(user);

            String token = issueSession(user);

            return buildLoginResponse(user, token, permissions);

        } catch (BadCredentialsException e) {
            int attempts = (user.getFailedLoginAttempts() == null ? 0 : user.getFailedLoginAttempts()) + 1;
            user.setFailedLoginAttempts(attempts);

            if (attempts >= 3) {
                user.setAccountLocked(true);
            }userRepo.save(user);

            throw new BadCredentialsException("Invalid username or password. Login attempt " + attempts + " of 3");
        }
    }

    private LoginResponse issueOtpChallenge(User user, OtpService.Purpose purpose) {
        sendOtpEmail(user, purpose);
        return new LoginResponse(
                user.getUuid(), null, user.getUsername(),
                user.getFirstName(), user.getOtherNames(),
                AuthService.maskEmail(user.getEmail()),user.getPhoneNumber(), null, null, Set.of(),
                user.isFirstLogin(), true, true, null, null, null, null
        );
    }

    private void sendOtpEmail(User user, OtpService.Purpose purpose) {
        String otp = otpService.generate(purpose, user.getUsername());

        try {
            mailService.sendOtp(user.getEmail(), user.getFirstName(), otp);
        } catch (Exception e) {
            log.error("Failed to send OTP to {}", user.getEmail(), e);
            throw new IllegalArgumentException("We could not send your verification code. Please try again or contact admin");
        }
    }

    private static String maskEmail(String email) {
        if (email == null || !email.contains("@")) {
            return "Your registered email";
        }
        int atIndex = email.indexOf("@");
        String namePart = email.substring(0, atIndex);
        String domainPart = email.substring(atIndex);

        if (namePart.length() <= 2) {
            return "***" + domainPart;
        }
        return namePart.charAt(0) + "***" + namePart.charAt(namePart.length() - 1) + domainPart;
    }

    public AuthResponse verify2FA(TwoFactorVerificationDTO req) {
        boolean isValid = otpService.validateOtp(OtpService.Purpose.LOGIN, req.getUsername(), req.getOtpCode());
        if (!isValid) {
            throw new BadRequestException("Invalid or expired otp code");
        }

        User user = userRepo.findByUsername(req.getUsername())
                .orElseThrow(() -> new ResourceNotFoundException("User Not Found"));

        String accessToken = jwtService.generateToken(user);

        return AuthResponse.builder()
                .status("SUCCESS")
                .accessToken(accessToken)
                .build();
    }

    public void resendOTP(OtpResendRequestDTO req) {
        String username = req.getUsername() == null ? "" : req.getUsername();
        User user = userRepo.findByUsername(username)
                .filter(u -> otpService.pendingPreSessionPurpose(u.getUsername()) != null)
                .orElseThrow(() -> new IllegalArgumentException("Your verification session has expired. Please sign in again."));

        OtpService.Purpose purpose = otpService.pendingPreSessionPurpose(user.getUsername());
        if (!otpService.canResend(purpose, user.getUsername()))
            throw new IllegalArgumentException("Please wait a few seconds before requesting another code.");

        sendOtpEmail(user, purpose);
    }

    public LoginResponse verifyOtp(OtpValidateRequestDTO req) {
        User user = userRepo.findByUsername(req.getUsername() == null ? "" : req.getUsername())
                .orElseThrow(() -> new IllegalArgumentException("Invalid or expired verification code."));

        if (!user.isActive() && !user.isFirstLogin() || user.isAccountLocked())
            throw new IllegalArgumentException("Account unavailable. Please contact the administrator.");

        OtpService.Purpose purpose = otpService.pendingPreSessionPurpose(user.getUsername());
        if (purpose == null || !otpService.validateOtp(purpose, user.getUsername(), req.getOtpCode()))
            throw new IllegalArgumentException("Invalid or expired verification code.");

        if (purpose == OtpService.Purpose.SET_PASSWORD) {
            String ticket = otpService.issueTicket(user.getUsername());
            return new LoginResponse(
                    user.getUuid(), null, user.getUsername(),
                    user.getFirstName(), user.getOtherNames(),
                    maskEmail(user.getEmail()), user.getPhoneNumber(),null, null, Set.of(),
                    user.isFirstLogin(), false, user.isEnable2FA(), null, null, null, ticket
            );
        }

        String token = issueSession(user);
        return buildLoginResponse(user,token, extractPermissions(user));
    }

    private String issueSession(User user) {
        user.setSessionToken(UUID.randomUUID().toString());
        userRepo.save(user);

        return jwtService.generateToken(user);
    }

    private Set<String> extractPermissions(User user) {
        List<PermissionsBean> effectivePerms = userService.getEffectiveUserPermissions(user.getUuid());

        return effectivePerms.stream()
                .filter(p -> !"REVOKE".equalsIgnoreCase(p.getOverrideType()))
                .map(PermissionsBean::getName)
                .collect(Collectors.toSet());
    }

    private LoginResponse buildLoginResponse(User user, String token, Set<String> permissions) {
        Set<String> roleNames = user.getRoles().stream().map(Roles::getName).collect(Collectors.toSet());
        String primaryRole = roleNames.stream().findFirst().orElse("UNKNOWN");
        String redirectPath = REDIRECT.getOrDefault(primaryRole, "/admin");
        return new LoginResponse(
                user.getUuid(), token, user.getUsername(),
                user.getFirstName(), user.getOtherNames(),
                user.getEmail(), user.getPhoneNumber(),
                roleNames.toString(), user.getProfileRef(),
                permissions, user.isFirstLogin(),false,
                 user.isEnable2FA(), user.getPasswordExpiry(),
                 redirectPath, passwordExpiresInDays(user), null
        );
    }

    private Integer passwordExpiresInDays(User user) {
        if (user.isFirstLogin() || user.getPasswordExpiry() == null){
            return null;
        }
        long remainingDays = ChronoUnit.DAYS.between(LocalDate.now(), user.getPasswordExpiry().toLocalDate());

        return remainingDays <= PASSWORD_EXPIRY_WARNING_DAYS ? (int) Math.max(remainingDays, 0) : null;
    }


    @Transactional
    public void changePassword(ChangePasswordRequestDTO req) {
        User user = userRepo.findByUsername(req.getUsername())
                .orElseThrow(() -> new RuntimeException("User Not Found!"));

        if (!passwordEncoder.matches(req.getCurrentPassword(), user.getPassword())) {
            throw new BadCredentialsException("Current password is incorrect");
        }

        savePassword(user, req.getNewPassword());
    }

    @Transactional
    public LoginResponse setPassword(SetPasswordRequestDTO req) {
        String username = req.getUsername() == null ? "" : req.getUsername();

        User user = userRepo.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User Not Found!"));

        if (!otpService.validateTicket(req.getUsername(), req.getTicket())) {
            throw new BadRequestException("Your verification has expired. Please sign in again.");
        }
        if (req.getNewPassword() == null || !req.getNewPassword().equals(req.getConfirmPassword())) {
            throw new IllegalArgumentException("Password do not match");
        }
        savePassword(user, req.getNewPassword());

        otpService.spendTicket(req.getTicket());

        try {
            mailService.sendPasswordChangeConfirmation(user.getEmail(), user.getFirstName());

        }catch (Exception e){
            log.error("Failed to send email to {}", user.getEmail() , e);
        }
        String token = issueSession(user);

        return buildLoginResponse(user,token, extractPermissions(user));

    }

    @Transactional
    protected void savePassword(User user, String newPassword){
        if (user.isFirstLogin()){
            user.setFirstLogin(false);
            user.setActive(true);
        }

        if (passwordEncoder.matches(newPassword, user.getPassword())){
            throw new IllegalArgumentException("You cannot reuse your current password.");
        }

        List<PasswordHistory> history = passwordHistoryService.getRecentHistory(user);

        for (PasswordHistory item : history){
            if (passwordEncoder.matches(newPassword, item.getPasswordHash())){
                throw new IllegalArgumentException("You cannot reuse your last 5 passwords.");
            }
        }

        if (user.getPassword() != null){
            passwordHistoryService.saveOldPassword(user, user.getPassword());
        }

        user.setPassword(passwordEncoder.encode(newPassword));

        user.setPasswordExpiry(LocalDateTime.now().plusDays(90));

        userRepo.save(user);

        passwordHistoryService.trimPasswordHistory(user);
    }

    public void requestChangePassword(ChangePasswordRequestDTO req){
        String username = req.getUsername() == null ? "" : req.getUsername();

        User user = userRepo.findByUsername(username)
                .orElseThrow(()-> new ResourceNotFoundException("User not found"));

        if (!user.isActive() || user.isAccountLocked())
            throw new IllegalArgumentException("Account is unavailable. Please contact admin");

        if (!passwordEncoder.matches(req.getCurrentPassword(), user.getPassword())){
            throw new BadCredentialsException("Password is incorrect");
        }

        OtpService.Purpose purpose = OtpService.Purpose.CHANGE_PASSWORD;

        if (!otpService.canResend(purpose, user.getUsername())){
            throw new IllegalArgumentException("Please wait for sometimes before requesting for another code");
        }

        sendOtpEmail(user, purpose);
    }

    @Transactional
    public void toggle2FA(String username) {
        User user = userRepo.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("User Not Found!"));

        user.setEnable2FA(!user.isEnable2FA());
        userRepo.save(user);
    }
}
