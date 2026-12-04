package com.bloom.bloomschool.feestructure.repository;

import com.bloom.bloomschool.feestructure.entity.AdHocCharges;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface AdHocChargesRepository extends JpaRepository<AdHocCharges, UUID> {

    @Query("SELECT adc FROM AdHocCharges adc WHERE adc.student.admissionNumber = :admissionNumber " +
            "ORDER BY adc.allocatedAt DESC")
    List<AdHocCharges> findByAdmissionNumber(@Param("admissionNumber") String admissionNumber);

    @Query("SELECT adc FROM AdHocCharges adc ORDER BY adc.allocatedAt DESC")
    List<AdHocCharges> findAllCharges();

    Optional<AdHocCharges> findByUuid(UUID uuid);

    List<AdHocCharges> findByStudentAdmissionNumberInAndVoidedFalse(List<String> admissionNumbers);
}
