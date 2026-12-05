package com.bloom.bloomschool.supplier.controller;

import com.bloom.bloomschool.supplier.dto.SupplierRequestDTO;
import com.bloom.bloomschool.supplier.dto.SupplierResponseDTO;
import com.bloom.bloomschool.supplier.service.SupplierService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/supplier")
public class SupplierController {
    private final SupplierService suppService;

    @GetMapping
    public ResponseEntity<List<SupplierResponseDTO>> getSuppliers(){
        return ResponseEntity.ok(suppService.getSuppliers());
    }

    @GetMapping("/{uuid}")
    public ResponseEntity<SupplierResponseDTO> getSupplierByUuid(@PathVariable UUID uuid){
        return ResponseEntity.ok(suppService.getSupplierByUuid(uuid));
    }

    @GetMapping("/name")
    public ResponseEntity<SupplierResponseDTO> getSupplierByName(@RequestParam String name){
        return ResponseEntity.ok(suppService.getSupplierByName(name));
    }

    @PostMapping
    public ResponseEntity<?> createSupplier(@RequestBody SupplierRequestDTO req){
        suppService.createSupplier(req);
        return new ResponseEntity<>(HttpStatus.CREATED);
    }

    @PutMapping("/{uuid}")
    public ResponseEntity<?> updateSupplier(@PathVariable UUID uuid, @RequestBody SupplierRequestDTO req){
        suppService.updateSupplier(uuid, req);
        return new ResponseEntity<>(HttpStatus.ACCEPTED);
    }

    @DeleteMapping("/{uuid}")
    public ResponseEntity<?> deleteSupplier(@PathVariable UUID uuid){
        suppService.deleteSupplier(uuid);
        return ResponseEntity.noContent().build();
    }

}
