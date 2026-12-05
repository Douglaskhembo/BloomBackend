package com.bloom.bloomschool.feestructure.entity;


import com.bloom.bloomschool.feestructure.enumerations.FeeCategory;
import com.bloom.bloomschool.student.entity.Student;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

//relationship(fee structure, student, feeItem)

@Entity
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Setter
@Getter
@Table(name = "bloom_school_student_fee_charge")
public class StudentFeeCharge {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(nullable = false, unique = true, updatable = false)
    private UUID uuid;

    @Column(nullable = false)
    private String admissionNumber;
    @Column(nullable = false)
    private String grade;
    private String stream;
    @Column(nullable = false)
    private int structureVersion;
    @Column(nullable = false)
    private int academicYear;
    @Column(nullable = false)
    private String period;
    @Column(nullable = false)
    private String itemName;
    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    private FeeCategory feeCategory;
    @Column(nullable = false)
    private double amount;
    @Column(nullable = false)
    private LocalDate dueDate;
    @Column(nullable = false)
    private LocalDateTime generatedAt;

    @ManyToOne
    @JoinColumn(name = "fee_structure_id", nullable = false)
    private FeeStructureEntity feeStructureEntity;

    @ManyToOne
    @JoinColumn(name = "fee_student_id")
    private Student student;

    @ManyToOne
    @JoinColumn(name = "fee_item_id")
    private FeeItemEntity feeItemEntities;

}
