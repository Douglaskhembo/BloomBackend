package com.bloom.bloomschool.auth.dto;

import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.NotBlank;
import lombok.*;

@NoArgsConstructor
@AllArgsConstructor
@Builder
@Getter
@Setter

public class TwoFactorVerificationDTO {
    @NotBlank(message = "Username is required")
    private String username;

    @NotBlank(message = "Verification code is required")
    @Size(min = 6, max = 6, message = "A 6 digit verification code is required")
    private String otpCode;
}
