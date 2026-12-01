package com.bloom.bloomschool.common.utils;

import com.bloom.bloomschool.users.entity.Permissions;
import com.bloom.bloomschool.users.entity.Roles;
import com.bloom.bloomschool.users.entity.User;
import com.bloom.bloomschool.users.entity.UserPermissions;
import com.bloom.bloomschool.users.repository.RoleRepository;
import com.bloom.bloomschool.users.repository.UserPermissionsRepository;
import com.bloom.bloomschool.users.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

@Component
@Slf4j
@RequiredArgsConstructor
@Order(2)
public class SystemBootLoader implements CommandLineRunner {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final UserPermissionsRepository userPermissionsRepository;
    private final PasswordEncoder passwordEncoder;
    private final TransactionTemplate transactionTemplate;

    private static final String DEFAULT_PASSWORD = "Password@2026";

    @Override
    public void run(String... args) {
        seedSafely("Admin001",   "School", "Admin",   "admin@bloomschool.com",   "0700000001", DEFAULT_PASSWORD, "ADMIN");
        seedSafely("Teacher001", "Demo",   "Teacher", "teacher@bloomschool.com", "0700000002", DEFAULT_PASSWORD, "TEACHER");
    }

    // Test accounts must never stop the API from starting: each one runs in its own transaction
    private void seedSafely(String username, String firstName, String otherNames, String email,
                            String phoneNumber, String rawPassword, String roleName) {
        User created;
        try {
            created = transactionTemplate.execute(status ->
                    seedUser(username, firstName, otherNames, email, phoneNumber, rawPassword, roleName));
        } catch (Exception e) {
            log.error("Could not seed shared account '{}': {}", username, e.getMessage());
            return;
        }
        if (created != null) copyRolePermissions(created);
    }

    /** Returns the account only when it was newly created. */
    protected User seedUser(String username, String firstName, String otherNames, String email,
                            String phoneNumber, String rawPassword, String roleName) {
        if (rawPassword == null || rawPassword.isBlank()) {
            log.info("No password configured for shared account '{}', skipping", username);
            return null;
        }

        User existing = userRepository.findByUsername(username).orElse(null);
        if (existing != null) {
            keepUsable(existing, rawPassword);
            log.info("Shared account '{}' already exists, refreshed", username);
            return null;
        }

        Roles role = roleRepository.findByName(roleName)
                .orElseGet(() -> roleRepository.save(Roles.builder().name(roleName).build()));

        Set<Roles> roles = new HashSet<>();
        roles.add(role);

        User saved = userRepository.save(User.builder()
                .username(username)
                .firstName(firstName)
                .otherNames(otherNames)
                .email(email)
                .phoneNumber(phoneNumber)
                .password(passwordEncoder.encode(rawPassword))
                .active(true)
                .firstLogin(false)
                .enable2FA(false)
                .passwordExpiry(farFuture())
                .roles(roles)
                .build());

        log.info("Shared account '{}' with role '{}' created", username, roleName);
        return saved;
    }

    // Same rows UserService.createUser writes; runs after the account is committed so a failure here keeps it
    private void copyRolePermissions(User user) {
        Set<Permissions> permissions = new HashSet<>();
        user.getRoles().forEach(role -> permissions.addAll(role.getPermissions()));
        if (permissions.isEmpty()) return;
        try {
            transactionTemplate.executeWithoutResult(status -> {
                for (Permissions permission : permissions) {
                    userPermissionsRepository.save(UserPermissions.builder()
                            .user(user)
                            .permission(permission)
                            .overrideType(null)
                            .build());
                }
            });
        } catch (Exception e) {
            log.warn("Shared account '{}' created without its role permissions: {}", user.getUsername(), e.getMessage());
        }
    }

    private void keepUsable(User user, String rawPassword) {
        if (!passwordEncoder.matches(rawPassword, user.getPassword())) {
            user.setPassword(passwordEncoder.encode(rawPassword));
        }
        user.setActive(true);
        user.setFirstLogin(false);
        user.setEnable2FA(false);
        user.setAccountLocked(false);
        user.setFailedLoginAttempts(0);
        user.setPasswordExpiry(farFuture());
        userRepository.save(user);
    }

    private static LocalDateTime farFuture() {
        return LocalDateTime.now().plusYears(10);
    }
}
