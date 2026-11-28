package com.example.news_agg_backend.repository;

import com.example.news_agg_backend.model.RegistrationCode;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface RegistrationCodeRepository extends JpaRepository<RegistrationCode, String> {
    Optional<RegistrationCode> findByEmail(String email);
    void deleteByEmail(String email);
}