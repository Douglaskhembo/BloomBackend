package com.bloom.bloomschool.feestructure.repository;

import com.bloom.bloomschool.feestructure.entity.StudentFeeCharge;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface StudentFeeChargeRepository extends JpaRepository<StudentFeeCharge, UUID> {
    Optional<StudentFeeCharge> findByUuid(UUID uuid);

    List<StudentFeeCharge> findByAdmissionNumberIn(List<String> admissionNumbers);

}
