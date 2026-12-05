package com.bloom.bloomschool.supplier.repository;

import com.bloom.bloomschool.supplier.entity.Supplier;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface SupplierRepository extends JpaRepository<Supplier, Long> {
    @Query(value = """
            SELECT * FROM bloom_school_supplier s WHERE s.uuid = :uuid
            """, nativeQuery = true)
    Optional<Supplier> findByUuid(@Param("uuid") UUID uuid);

    @Query(value = """
            SELECT * FROM bloom_school_supplier s WHERE s.name = :name
            """, nativeQuery = true)
    Optional<Supplier> findByName(@Param("name") String name);

    @Query(value = """
            SELECT count(*) > 0 FROM bloom_school_supplier s WHERE s.email = :email
            """, nativeQuery = true)
    boolean existsByEmail(@Param("email") String email);

    @Query(value = """
            SELECT count(*) > 0 FROM bloom_school_supplier s WHERE s.name = :name
            """, nativeQuery = true)
    boolean existsByName(@Param("name") String  name);
}
