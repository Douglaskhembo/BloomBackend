package com.bloom.bloomschool.users.repository;

import com.bloom.bloomschool.users.entity.PasswordHistory;
import com.bloom.bloomschool.users.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface PasswordHistoryRepository extends JpaRepository<PasswordHistory, Long> {
    Optional<PasswordHistory> findByUuid(UUID uuid);

    List<PasswordHistory> findTop5ByUserOrderByChangedAtDesc(User user);

    List<PasswordHistory> findByUserOrderByChangedAtDesc(User user);
}
