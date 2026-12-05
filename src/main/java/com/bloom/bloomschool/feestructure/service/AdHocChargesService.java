package com.bloom.bloomschool.feestructure.service;

import com.bloom.bloomschool.calender.entity.TermPeriod;
import com.bloom.bloomschool.calender.repository.TermPeriodRepository;
import com.bloom.bloomschool.feestructure.dto.AdHocChargesRequestDto;
import com.bloom.bloomschool.feestructure.dto.AdHocChargesResponseDto;
import com.bloom.bloomschool.feestructure.dto.VoidAdHocChargeDto;
import com.bloom.bloomschool.feestructure.entity.AdHocCharges;
import com.bloom.bloomschool.feestructure.entity.FeeItemEntity;
import com.bloom.bloomschool.feestructure.enumerations.FeeCategory;
import com.bloom.bloomschool.feestructure.repository.AdHocChargesRepository;
import com.bloom.bloomschool.feestructure.repository.FeeItemRepository;
import com.bloom.bloomschool.student.entity.Student;
import com.bloom.bloomschool.student.repository.StudentRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AdHocChargesService {
    private final AdHocChargesRepository repo;
    public final StudentRepository studentRepository;
    public final TermPeriodRepository termPeriodRepo;
    public final FeeItemRepository feeItemRepo;

    private List<AdHocChargesResponseDto> getAll(){
        return repo.findAllCharges().stream().map(this::convertToDto).toList();
    }

    public List<AdHocChargesResponseDto> getAdHocCharges(String admissionNumber){
        return admissionNumber != null ? repo.findByAdmissionNumber(admissionNumber).stream().map(this::convertToDto).toList() :
                getAll();
    }

    private AdHocChargesResponseDto convertToDto(AdHocCharges body){
        return AdHocChargesResponseDto.builder()
                .uuid(body.getUuid())
                .itemUuid(body.getItemUuid())
                .itemName(body.getItemName())
                .feeCategory(body.getFeeCategory())
                .grade(body.getGrade())
                .stream(body.getStream())
                .description(body.getDescription())
                .term(body.getTerm())
                .dueDate(body.getDueDate())
                .allocatedAt(body.getAllocatedAt())
                .voided(body.isVoided())
                .voidReason(body.getVoidReason())
                .voidedAt(body.getVoidedAt())
                .voidedByName(body.getVoidedByName())
                .student(body.getStudent())
                .build();
    }

    private LocalDate joinDateOf(Student student){
        if (student.getJoinDate() != null) return student.getJoinDate();
        return student.getCreatedAt() != null
                ? student.getCreatedAt().toLocalDate()
                : LocalDate.MIN;
    }

    private Optional<LocalDate> periodStartDate(int academicYear, String term){
        return termPeriodRepo.findByAcademicYearAndTerm(academicYear, term)
                .map(TermPeriod::getStartDate);
    }

    private Optional<LocalDate> periodEndDate(int academicYear, String term) {
        return termPeriodRepo.findByAcademicYearAndTerm(academicYear, term)
                .map(TermPeriod::getEndDate);}

    private boolean periodHasStarted(int academicYear, String term){
        return periodStartDate(academicYear, term)
                .map(start -> !start.isAfter(LocalDate.now())).orElse(false);
    }

    @Transactional
    public AdHocCharges allocateAdHocCharge(AdHocChargesRequestDto req){
        Student s = studentRepository.findByUuid(req.getStudent().getUuid())
                .orElseThrow(() -> new EntityNotFoundException("Student not found"));

        if (!periodHasStarted(req.getAcademicYear(), req.getTerm()))
            throw new IllegalArgumentException(req.getTerm() + " " + req.getAcademicYear()
                    + " has not started yet — cannot allocate a charge to a future term");

        LocalDate periodEnd = periodEndDate(req.getAcademicYear(), req.getTerm()).orElse(null);
        if (periodEnd == null)
            throw new IllegalArgumentException("No Term Period is configured for " + req.getTerm() + " " + req.getAcademicYear()
                    + " — set it up under Academic Calendar first");

        if (joinDateOf(s).isAfter(periodEnd))
            throw new IllegalArgumentException(s.getFirstName() + " " + s.getLastName()
                    + " had not yet joined by " + req.getTerm() + " " + req.getAcademicYear());

        String itemName = req.getItemName();
        FeeCategory category = req.getFeeCategory();
        if (req.getItemUuid() != null) {
            FeeItemEntity item = feeItemRepo.findByUuid(req.getItemUuid())
                    .orElseThrow(() -> new EntityNotFoundException("Fee Item not found"));
            if (itemName == null || itemName.isBlank()) itemName = item.getName();
            if (category == null) category = item.getFeeCategory();
        }
        if (itemName == null || itemName.isBlank())
            throw new IllegalArgumentException("Item name is required");
        if (req.getAmount() <= 0)
            throw new IllegalArgumentException("Amount must be greater than zero");

        AdHocCharges charge = AdHocCharges.builder()
                .student(s)
                .grade(req.getGrade())
                .stream(req.getStream())
                .itemUuid(req.getItemUuid())
                .itemName(itemName)
                .feeCategory(category)
                .amount(req.getAmount())
//                .academicYear(req.getAcademicYear()) Not in AdHocCharge
                .term(req.getTerm())
                .dueDate(req.getDueDate())
                .description(req.getDescription())
//                .allocatedByName(currentUser().getUserName()) Current User??
                .allocatedAt(LocalDateTime.now())
                .build();
        return repo.save(charge);

    }

    @Transactional
    public AdHocCharges voidAdHocCharge(UUID uuid, VoidAdHocChargeDto req) {
        AdHocCharges charge = repo.findByUuid(uuid)
                .orElseThrow(() -> new EntityNotFoundException("Charge not found"));

        if(charge.isVoided()) throw new IllegalStateException("Charge already voided");
        charge.setVoided(true);
        charge.setVoidReason(req.getVoidReason());
        charge.setVoidedAt(LocalDateTime.now());
//        charge.setVoidedByName(req.getVoidedByName());
        return repo.save(charge);
    }

}

