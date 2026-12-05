package com.bloom.bloomschool.supplier.dto;

import com.bloom.bloomschool.supplier.entity.SupplierStatus;
import lombok.*;

@Builder
@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
public class SupplierRequestDTO {
    private String name;
    private String contactPerson;
    private String phoneNumber;
    private String email;
    private String category;
    private String kraPin;
    private SupplierStatus status;
}
