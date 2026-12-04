package com.bloom.bloomschool.feestructure.entity;

import com.bloom.bloomschool.feestructure.enumerations.FeeCategory;
import com.bloom.bloomschool.student.entity.Student;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Setter
@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Table(name = "bloom_school_adhoc_charges")
public class AdHocCharges {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(nullable = false, unique = true, updatable = false)
    private UUID uuid;
    private UUID itemUuid;
    private String itemName;
    @Enumerated(EnumType.STRING)
    private FeeCategory feeCategory;
    private String grade;
    private String stream;
    private String description;
    private String term;
    private LocalDate dueDate;
    private LocalDateTime allocatedAt;
    @Builder.Default
    private boolean voided = false;
    private String voidReason;
    private LocalDateTime voidedAt;
    private String voidedByName;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private Student student;
    private double amount;
}
