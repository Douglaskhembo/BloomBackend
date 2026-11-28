package com.bloom.bloomschool.users.dto;

import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
@Builder
public class PasswordHistoryResponseDTO {
    private UUID uuid;
    private String passwordHash;
    private LocalDateTime changedAt;
}
