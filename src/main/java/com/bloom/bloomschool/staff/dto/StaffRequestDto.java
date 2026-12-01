package com.bloom.bloomschool.staff.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import com.bloom.bloomschool.staff.enums.EmploymentType;
import com.bloom.bloomschool.staff.enums.StaffType;
import lombok.*;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
public class StaffRequestDto {
    @NotBlank(message = "First name is required")
    private String firstName;
    @NotBlank(message = "Last name is required")
    private String lastName;
    @NotBlank(message = "Email is required")
    @Email(message = "Email is not a valid email address")
    private String email;
    @NotBlank(message = "Phone number is required")
    private String phoneNumber;
    private String gender;
    private UUID role;
    private EmploymentType employmentType;
    private Boolean isActive;
    private List<UUID> subjectUuids;
    private List<UUID> gradeUuids;
    private LocalDate dateOfBirth;
    private String idNumber;
    private String address;
    private String practiceNumber;
    private StaffType staffType;
    private String qualification;
    private String experience;
    private LocalDate joinedDate;
    private String emergencyContactName;
    private String emergencyContactPhone;
    private String emergencyContactRelationship;
    private List<String> documents = new ArrayList<>();
}
