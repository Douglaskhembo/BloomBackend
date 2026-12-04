package com.bloom.bloomschool.feestructure.dto;

import lombok.Builder;
import lombok.Data;

@Builder
@Data
public class FeeArrearsResponse {
    private String admissionNo;
    private String studentName;
    private String grade;
    private String stream;
    private String parentNumber;
    private String parentName;
    private double billed;
    private double paid;
    private double balance;

}
