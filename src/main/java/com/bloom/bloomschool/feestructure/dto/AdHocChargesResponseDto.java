package com.bloom.bloomschool.feestructure.dto;

import com.bloom.bloomschool.feestructure.enumerations.FeeCategory;
import com.bloom.bloomschool.student.dto.StudentResponseDTO;
import com.bloom.bloomschool.student.entity.Student;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor

public class AdHocChargesResponseDto {
    private UUID uuid;
    private UUID itemUuid;
    private String itemName;
    private FeeCategory feeCategory;
    private String grade;
    private String stream;
    private String description;
    private String term;
    private LocalDate dueDate;
    private LocalDateTime allocatedAt;
    private boolean voided = false;
    private String voidReason;
    private LocalDateTime voidedAt;
    private String voidedByName;
    private Student student;
}
