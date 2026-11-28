package com.bloom.bloomschool.auth.dto;

import lombok.*;

import java.time.LocalDateTime;
import java.util.Set;
import java.util.UUID;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LoginResponse {
    private UUID uuid;
    private String token;
    private String username;
    private String firstName;
    private String otherNames;
    private String email;
    private String phoneNumber;
    private String role;
    private String profileRef;
    private Set<String> permissions;
    private boolean firstLogin;
    private boolean requiresOtp;
    private boolean enable2FA;
    private LocalDateTime passwordExpiry;
    private String redirectPath;
    private Integer passwordExpiresInDays;
    //private LocalDateTime createdAt;
    //private LocalDateTime updatedAt;
    private String ticket;

}