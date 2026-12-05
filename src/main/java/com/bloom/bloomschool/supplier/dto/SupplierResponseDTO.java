package com.bloom.bloomschool.supplier.dto;

import com.bloom.bloomschool.supplier.entity.SupplierStatus;
import lombok.*;

import java.util.UUID;

@NoArgsConstructor
@AllArgsConstructor
@Builder
@Getter
@Setter
public class SupplierResponseDTO {
    private UUID uuid;
    private String name;
    private String contactPerson;
    private String phoneNumber;
    private String email;
    private String category;
    private String kraPin;
    private SupplierStatus status;
}
