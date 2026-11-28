package com.example.news_agg_backend.repository;

import com.example.news_agg_backend.model.PasswordResetCode;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PasswordResetCodeRepository extends JpaRepository<PasswordResetCode, String> {
    Optional<PasswordResetCode> findByEmail(String email);
    void deleteByEmail(String email);
}