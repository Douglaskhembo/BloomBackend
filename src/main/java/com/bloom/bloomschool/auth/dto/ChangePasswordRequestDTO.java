package com.bloom.bloomschool.auth.dto;

import lombok.*;
import jakarta.validation.constraints.NotBlank;

@NoArgsConstructor
@AllArgsConstructor
@Builder
@Getter
@Setter
public class ChangePasswordRequestDTO {
    @NotBlank(message = "Username is required")
    private String username;

    @NotBlank(message = "Current password is required")
    private String currentPassword;

    private String newPassword;
}