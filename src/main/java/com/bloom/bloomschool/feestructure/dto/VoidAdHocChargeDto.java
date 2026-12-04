package com.bloom.bloomschool.feestructure.dto;

import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Builder
@Setter
@Getter

public class VoidAdHocChargeDto {
    public String voidReason;
}
