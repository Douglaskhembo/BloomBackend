package com.bloom.bloomschool.auth.dto;

import lombok.*;
import jakarta.validation.constraints.NotNull;

@NoArgsConstructor
@AllArgsConstructor
@Builder
@Getter
@Setter
public class ToggleTwoFactorRequestDTO {
    @NotNull(message = "Enable status is required")
    private Boolean enable;

    private String verificationCode;
}