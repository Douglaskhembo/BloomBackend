package com.bloom.bloomschool.feestructure.service;


import com.bloom.bloomschool.calender.dto.CurrentTermResponse;
import com.bloom.bloomschool.calender.service.TermPeriodService;
import com.bloom.bloomschool.feestructure.dto.FeeArrearsResponse;
import com.bloom.bloomschool.feestructure.dto.FeePaymentRequestDto;
import com.bloom.bloomschool.feestructure.dto.FeePaymentResponseDto;
import com.bloom.bloomschool.feestructure.entity.AdHocCharges;
import com.bloom.bloomschool.feestructure.entity.FeePayment;
import com.bloom.bloomschool.feestructure.entity.StudentFeeCharge;
import com.bloom.bloomschool.feestructure.enumerations.FeePaymentMethod;
import com.bloom.bloomschool.feestructure.enumerations.FeeVerificationStatus;
import com.bloom.bloomschool.feestructure.repository.AdHocChargesRepository;
import com.bloom.bloomschool.feestructure.repository.FeePaymentRepository;
import com.bloom.bloomschool.feestructure.repository.StudentFeeChargeRepository;
import com.bloom.bloomschool.setup.service.ServiceGenerator;
import com.bloom.bloomschool.student.dto.StudentSummaryDto;
import com.bloom.bloomschool.student.entity.Admissions;
import com.bloom.bloomschool.student.entity.Student;
import com.bloom.bloomschool.student.enums.StudentStatus;
import com.bloom.bloomschool.student.repository.AdmissionsRepository;
import com.bloom.bloomschool.student.repository.StudentRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class FeePaymentService{
    private final FeePaymentRepository repo;
    private final ServiceGenerator serviceGenerator;
    private final StudentRepository studentRepository;
    private final AdmissionsRepository admissionsRepository;
    private final StudentRepository studentRepo;
    private final TermPeriodService termPeriodService;
    private final StudentFeeChargeRepository studentFeeChargeRepository;
    private final AdHocChargesRepository adHocChargesRepository;
    private static final Map<String, Integer> TERM_RANK = Map.of(
            "Term 1", 1, "Term 2", 2, "Term 3", 3, "Full Year", Integer.MAX_VALUE);



    public List<FeePaymentResponseDto> getAll(){
        List<FeePayment> feePayments = repo.findAllByOrderByPaymentDateDesc();
        return feePayments.stream().map(this::convertToDto).toList();
    }


    public Double getTotalPaid(UUID studentUuid){
        if(studentRepo.existsByUuid(studentUuid)){
            throw new RuntimeException("Student not found");
        }
        return repo.sumConfirmedPayments(studentUuid);
    }

    private FeePaymentResponseDto convertToDto(FeePayment body){
        Student student = body.getStudent();
        StudentSummaryDto studentRequestDTO = null;
        if (student != null) {
            studentRequestDTO = StudentSummaryDto.builder()
                    .admissionNumber(student.getAdmissionNumber())
                    .fullName(student.getFirstName()+" "+student.getLastName())
                    .build();
        }

        return FeePaymentResponseDto.builder()
                .uuid(body.getUuid())
                .grade(body.getGrade())
                .stream(body.getStream())
                .account(body.getAccount())
                .expectedAmt(body.getExpectedAmt())
                .paymentMethod(body.getPaymentMethod())
                .reference(body.getReference())
                .paymentDate(body.getPaymentDate())
                .paymentSource(body.getPaymentSource())
                .verificationStatus(body.getVerificationStatus())
                .rejectReason(body.getRejectReason())
                .chequeNo(body.getChequeNo())
                .notes(body.getNotes())
                .bankName(body.getBankName())
                .student(studentRequestDTO)
                .amount(body.getAmount())
                .receiptNo(body.getReceiptNo())
                .admissionUuid(body.getAdmissions() != null ? body.getAdmissions().getUuid() : null)
                .build();
    }

    public void create(FeePaymentRequestDto req){
        if(req.getStudentUuid() == null && req.getAdmissionUuid() == null){
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Fee payment must be attached to a student");
        }
        Student student = null;
        if (req.getStudentUuid() != null) {
            student = studentRepository.findByUuid(req.getStudentUuid())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Student not found"));
        }
        Admissions admission = null;
        if (req.getAdmissionUuid() != null) {
            admission = admissionsRepository.findByUuid(req.getAdmissionUuid())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Admission not found"));
        }

        boolean isCash = req.getPaymentMethod() == FeePaymentMethod.CASH;
        String reference;
        if(isCash){
            reference = serviceGenerator.generateReference("CASH");
        }
        else {
            if(req.getReference() == null || req.getReference().isBlank()){
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Reference is required for "
                        + req.getPaymentMethod());
            }
            reference = req.getReference();
            if(repo.existsByReference(reference)){
                throw new IllegalArgumentException("Payment reference " + reference + " already exists");
            }
        }

        FeePayment feePayment = FeePayment.builder()
                .grade(req.getGrade())
                .stream(req.getStream())
                .account(req.getAccount())
                .expectedAmt(req.getExpectedAmt() != null ? req.getExpectedAmt() : 0)
                .paymentMethod(req.getPaymentMethod())
                .reference(reference)
                .paymentDate(req.getPaymentDate() != null ? req.getPaymentDate() : LocalDateTime.now())
                .paymentSource(req.getPaymentSource())
                .verificationStatus(req.getVerificationStatus())
                .rejectReason(req.getRejectReason())
                .chequeNo(req.getChequeNo())
                .notes(req.getNotes())
                .bankName(req.getBankName())
                .student(student)
                .receiptNo(serviceGenerator.generateReference("RCPT"))
                .amount(req.getAmount())
                .admissions(admission)
                .build();

        repo.save(feePayment);
    }


    public void delete(UUID uuid){
        FeePayment existingPayment = repo.findByUuid(uuid)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Fee payment not found"));
        repo.delete(existingPayment);
    }

    public boolean hasConfirmedPayment(UUID uuid){
        return repo.existsByAdmissionsUuidAndVerificationStatus(uuid, FeeVerificationStatus.CONFIRMED);
    }

    public List<FeePaymentResponseDto> getPendingVerifications(){
        List<FeePayment> feePayments = repo.getPendingFeePayments();
        return feePayments.stream().map(this::convertToDto).toList();
    }

    public FeePaymentResponseDto verifyPayment(UUID uuid){
        FeePayment existingPayment = repo.findByUuid(uuid)
                .orElseThrow(() -> new EntityNotFoundException("Fee payment not found"));

        if (existingPayment.getVerificationStatus() != FeeVerificationStatus.PENDING) {
            throw new IllegalArgumentException("Only payments pending verification can be verified");
        }
        existingPayment.setVerificationStatus(FeeVerificationStatus.CONFIRMED);
        existingPayment.setVerifiedAt(LocalDateTime.now());
        return convertToDto(repo.save(existingPayment));
    }

    public FeePaymentResponseDto rejectPayment(UUID uuid, String reason){
        FeePayment existingPayment = repo.findByUuid(uuid)
                .orElseThrow(() -> new EntityNotFoundException("Fee payment not found"));

        if (existingPayment.getVerificationStatus() != FeeVerificationStatus.PENDING) {
            throw new IllegalArgumentException("Only payments pending verification can be rejected");
        }
        existingPayment.setVerificationStatus(FeeVerificationStatus.REJECTED);
        existingPayment.setVerifiedAt(LocalDateTime.now());
        existingPayment.setRejectReason(reason);
        return convertToDto(repo.save(existingPayment));    }


    //Test phone number
    public List<FeeArrearsResponse> getFeeArrears(Integer academicYear, String term, String grade, String stream){
        if (term != null && !term.isBlank()) {
            termRank(term);
        }

        if(academicYear == null || isFuturePeriod(academicYear, term)){
            return List.of();
        }

        List<Student> roster = studentRepo.findRoster(StudentStatus.ACTIVE, grade, stream);
        if (roster.isEmpty()) return List.of();

        Map<String, List<StudentFeeCharge>> chargesByAdmission = chargesFor(roster);
        Map<String, Double> paidByAdmission = paidFor(roster);

        List<FeeArrearsResponse> rows = new ArrayList<>();
        for (Student student : roster){
            Admissions admissions = admissionsRepository.findByStudent(student);
            List<StudentFeeCharge> charges = chargesByAdmission.get(student.getAdmissionNumber());
            if (charges == null) continue;

            double billed = cumulativeBilledThrough(charges, academicYear, term);
            if (billed <= 0) continue;
            double paid = Math.min(paidByAdmission.getOrDefault(student.getAdmissionNumber(), 0.0), billed);
            double balance = billed - paid;
            if (balance <= 0) continue;
            rows.add(FeeArrearsResponse.builder()
                    .admissionNo(student.getAdmissionNumber())
                    .studentName(student.getFirstName() + " " + student.getLastName())
                    .grade(student.getGradeEntity().getName())
                    .stream(student.getStream())
                    .parentName(admissions.getParentName())
                    .parentNumber(admissions.getParentPhoneNumber())
                    .billed(billed)
                    .paid(paid)
                    .balance(balance)
                    .build());
        }
        rows.sort(Comparator.comparingDouble(FeeArrearsResponse::getBalance).reversed());
        return rows;

    }
    private Map<String, Double> paidFor(List<Student> roster){
        if (roster.isEmpty()) return Map.of();
        List<String> admissionNumbers = roster.stream().map(Student::getAdmissionNumber).toList();
        Map<String, Double> paid = new HashMap<>();
        for (Object[] row : repo.sumAmountByStudentIds(admissionNumbers)){
            paid.put((String) row[0], ((Number) row[1]).doubleValue());
        }
        return paid;
    }

    private Map<String, List<StudentFeeCharge>> chargesFor(List<Student> roster) {
        if (roster.isEmpty()) return Map.of();

        List<String> admissionNumbers = roster.stream()
                .map(Student::getAdmissionNumber)
                .toList();

        Map<String, List<StudentFeeCharge>> byAdmission = new HashMap<>(
                studentFeeChargeRepository.findByAdmissionNumberIn(admissionNumbers).stream()
                        .collect(Collectors.groupingBy(StudentFeeCharge::getAdmissionNumber))
        );

        for (AdHocCharges a : adHocChargesRepository.findByStudentAdmissionNumberInAndVoidedFalse(admissionNumbers)) {
            String admNo = a.getStudent().getAdmissionNumber();
            byAdmission.computeIfAbsent(admNo, k -> new ArrayList<>())
                    .add(toTransientCharge(a, admNo));
        }

        return byAdmission;
    }

    private StudentFeeCharge toTransientCharge(AdHocCharges a, String admissionNumber) {
        int year = a.getDueDate() != null
                ? a.getDueDate().getYear()
                : (a.getAllocatedAt() != null ? a.getAllocatedAt().getYear() : LocalDate.now().getYear());

        return StudentFeeCharge.builder()
                .admissionNumber(admissionNumber)
                .academicYear(year)
                .period(a.getTerm())
                .amount(a.getAmount())
                .build();
    }



    private double cumulativeBilledThrough(List<StudentFeeCharge> charges, Integer cutoffYear, String cutoffTerm){
        return charges.stream()
                .filter(c ->isThroughCutOff(c.getAcademicYear(), c.getPeriod(), cutoffYear, cutoffTerm))
                .mapToDouble(StudentFeeCharge::getAmount)
                .sum();
    }
    private boolean isThroughCutOff(int academicYear, String period, Integer cutOffYear, String cutOffTerm){
        if (cutOffYear == null) return true;
        if (academicYear < cutOffYear) return true;
        if(academicYear>cutOffYear) return false;
        if (cutOffTerm == null || cutOffTerm.isBlank()) return true;
        return termRank(period) <= termRank(cutOffTerm);
    }
    private int termRank(String term) {
        if (term == null) throw new IllegalArgumentException("Term is required");
        return switch (term.trim().toUpperCase()) {
            case "TERM_1", "TERM 1", "1" -> 1;
            case "TERM_2", "TERM 2", "2" -> 2;
            case "TERM_3", "TERM 3", "3" -> 3;
            default -> throw new IllegalArgumentException("Unknown term: " + term);
        };
    }

    private boolean isFuturePeriod(int requestedYear, String requestedTerm) {
        CurrentTermResponse current = termPeriodService.getCurrentTerm();
        if (current.getAcademicYear() == null) return false; // calendar not configured — don't block
        if (requestedYear > current.getAcademicYear()) return true;
        if (requestedYear < current.getAcademicYear()) return false;
        if ("Full Year".equals(requestedTerm)) return false;
        return TERM_RANK.getOrDefault(requestedTerm, 3) > TERM_RANK.getOrDefault(current.getTerm(), 3);
    }
}
