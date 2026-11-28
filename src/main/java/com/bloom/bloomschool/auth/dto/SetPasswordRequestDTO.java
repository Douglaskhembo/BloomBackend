package com.bloom.bloomschool.auth.dto;

import lombok.*;
import jakarta.validation.constraints.NotBlank;

@NoArgsConstructor
@AllArgsConstructor
@Builder
@Getter
@Setter
public class SetPasswordRequestDTO {
    private String username;

    private String newPassword;

    private String oldPassword;

    private String ticket;

    private String confirmPassword;
}