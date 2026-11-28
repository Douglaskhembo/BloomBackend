package com.bloom.bloomschool.users.dto;

import lombok.*;

import java.time.LocalDateTime;

@Builder
@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
public class PasswordHistoryRequestDTO {
    private LocalDateTime changedAt;
}
