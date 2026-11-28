package com.bloom.bloomschool.auth.dto;

import lombok.*;
import jakarta.validation.constraints.NotBlank;

@NoArgsConstructor
@AllArgsConstructor
@Builder
@Getter
@Setter
public class OtpResendRequestDTO {
    @NotBlank(message = "Username or email is required")
    private String username;
}