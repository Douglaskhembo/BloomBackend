package com.bloom.bloomschool.feestructure.controller;


import com.bloom.bloomschool.common.dto.ApiResponse;
import com.bloom.bloomschool.feestructure.dto.AdHocChargesRequestDto;
import com.bloom.bloomschool.feestructure.dto.VoidAdHocChargeDto;
import com.bloom.bloomschool.feestructure.service.AdHocChargesService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/adHocCharges")
@RequiredArgsConstructor
public class AdHocChargesController {
    public final AdHocChargesService service;

    @GetMapping("/get-adhoc-charges")
    public ResponseEntity<ApiResponse<?>> getAdHocCharges(@RequestParam(required = false) String admissionNumber){
        return ResponseEntity.ok(ApiResponse.ok(service.getAdHocCharges(admissionNumber)));
    }

    @PostMapping("/create-adhoc-charges")
    public ResponseEntity<ApiResponse<?>> createAdHocCharge(@Valid @RequestBody AdHocChargesRequestDto body){
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Charge allocated", service.allocateAdHocCharge(body)));
    }

    @PatchMapping("/update-adhoc-charges")
    public ResponseEntity<ApiResponse<?>> voidAdHocCharge(@RequestParam UUID uuid, @RequestBody VoidAdHocChargeDto body){
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(ApiResponse.ok("Charge voided", service.voidAdHocCharge(uuid, body)));
    }
}