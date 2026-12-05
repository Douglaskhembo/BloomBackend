package com.bloom.bloomschool.supplier.service;

import com.bloom.bloomschool.student.exceptions.ResourceNotFoundException;
import com.bloom.bloomschool.supplier.dto.SupplierRequestDTO;
import com.bloom.bloomschool.supplier.dto.SupplierResponseDTO;
import com.bloom.bloomschool.supplier.entity.Supplier;
import com.bloom.bloomschool.supplier.repository.SupplierRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class SupplierService {
    private final SupplierRepository suppRepo;

    private Supplier findEntity(UUID uuid){
        return suppRepo.findByUuid(uuid)
                .orElseThrow(()-> new ResourceNotFoundException("Supplier Does Not Exist"));
    }

    private Supplier findEntity(String name){
        return suppRepo.findByName(name)
                .orElseThrow(()-> new ResourceNotFoundException("Supplier named " + name + " does not exist"));
    }

    public List<SupplierResponseDTO> getSuppliers() {
        return suppRepo.findAll().stream().map(this::mapToResponse).toList();
    }

    public SupplierResponseDTO getSupplierByUuid(UUID uuid) {
        return mapToResponse(findEntity(uuid));
    }

    public SupplierResponseDTO getSupplierByName(String name) {
        return mapToResponse(findEntity(name));
    }

    @Transactional
    public void createSupplier(SupplierRequestDTO req) {
        if (suppRepo.existsByEmail(req.getEmail())){
            throw new RuntimeException("Email already linked to an account");
        }

        if (suppRepo.existsByName(req.getName())){
            throw new RuntimeException("Supplier named " + req.getName() + " already exists");
        }

        suppRepo.save(Supplier.builder()
                .name(req.getName())
                .contactPerson(req.getContactPerson())
                .email(req.getEmail())
                .phoneNumber(req.getPhoneNumber())
                .category(req.getCategory())
                .kraPin(req.getKraPin())
                .status(req.getStatus())
                .build());

    }

    @Transactional
    public void updateSupplier(UUID uuid, SupplierRequestDTO req) {
        Supplier s = findEntity(uuid);

        if (req.getEmail() != null && !req.getEmail().equals(s.getEmail())){
            if (suppRepo.existsByEmail(req.getEmail())){
                throw new RuntimeException("This email already exists");
            }
            s.setEmail(req.getEmail());
        }

        if (req.getName() != null && !req.getName().equals(s.getName())){
            if (suppRepo.existsByName(req.getName())){
                throw new RuntimeException("This name already taken");
            }
            s.setName(req.getName());
        }

        if (req.getContactPerson() != null && !req.getContactPerson().equals(s.getContactPerson())){
            s.setContactPerson(req.getContactPerson());
        }

        if (req.getPhoneNumber() != null && !req.getPhoneNumber().equals(s.getPhoneNumber())){
            s.setPhoneNumber(req.getPhoneNumber());
        }

        if (req.getKraPin() != null && !req.getKraPin().equals(s.getKraPin())){
            s.setKraPin(req.getKraPin());
        }

        if (req.getCategory() != null && !req.getCategory().equals(s.getCategory())){
            s.setCategory(req.getCategory());
        }

        if (req.getStatus() != null && !req.getStatus().equals(s.getStatus())){
            s.setStatus(req.getStatus());
        }

        suppRepo.save(s);

    }

    @Transactional
    public void deleteSupplier(UUID uuid) {
        Supplier s = findEntity(uuid);
        suppRepo.delete(s);
    }

    private SupplierResponseDTO mapToResponse(Supplier s){
        return SupplierResponseDTO.builder()
                .uuid(s.getUuid())
                .name(s.getName())
                .contactPerson(s.getContactPerson())
                .phoneNumber(s.getPhoneNumber())
                .email(s.getEmail())
                .category(s.getCategory())
                .kraPin(s.getKraPin())
                .status(s.getStatus())
                .build();
    }
}
