package com.bloom.bloomschool.users.service;

import com.bloom.bloomschool.student.exceptions.ResourceNotFoundException;
import com.bloom.bloomschool.users.entity.PasswordHistory;
import com.bloom.bloomschool.users.entity.User;
import com.bloom.bloomschool.users.repository.PasswordHistoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class PasswordHistoryService {
    private final PasswordHistoryRepository passRepo;

    public List<PasswordHistory> getRecentHistory(User user){
        return passRepo.findTop5ByUserOrderByChangedAtDesc(user);
    }

    public void saveOldPassword(User user, String passwordHash){
        if (passwordHash != null){
            passRepo.save(
                    PasswordHistory.builder()
                            .user(user)
                            .passwordHash(passwordHash)
                            .changedAt(LocalDateTime.now())
                            .build()
            );

        }
    }

    public void trimPasswordHistory(User user){
        List<PasswordHistory> history = passRepo.findByUserOrderByChangedAtDesc(user);

        if (history.size() > 5){
            passRepo.deleteAll(history.subList(5, history.size()));

        }
    }
}
