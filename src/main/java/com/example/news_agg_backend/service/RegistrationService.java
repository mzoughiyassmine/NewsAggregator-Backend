package com.example.news_agg_backend.service;

import com.example.news_agg_backend.model.AccountStatus;
import com.example.news_agg_backend.model.RegistrationCode;
import com.example.news_agg_backend.model.Role;
import com.example.news_agg_backend.model.User;
import com.example.news_agg_backend.repository.RegistrationCodeRepository;
import com.example.news_agg_backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Service
@RequiredArgsConstructor
@Slf4j
public class RegistrationService {

    private static final int CODE_VALIDITY_MINUTES = 10;
    private static final int VERIFIED_VALIDITY_MINUTES = 30;
    private static final int MAX_ATTEMPTS = 3;

    private final SecureRandom random = new SecureRandom();

    private final UserRepository userRepository;
    private final RegistrationCodeRepository codeRepository;
    private final PasswordEncoder passwordEncoder;
    private final EmailService emailService;


    @Transactional
    public void sendCode(String name, String rawEmail, String rawPassword) {

        String email = normalize(rawEmail);

        User user = userRepository.findByEmail(email).orElse(null);

        if (user != null) {

            if (user.getRole() != Role.READER
                    || user.getStatus() != AccountStatus.PENDING
                    || user.isEmailVerified()) {

                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Un compte existe déjà avec cet e-mail."
                );
            }

            // Mise à jour du compte Reader en attente
            user.setName(name.trim());
            user.setPassword(passwordEncoder.encode(rawPassword));

        } else {

            // Création du nouveau compte en attente
            user = User.builder()
                    .name(name.trim())
                    .email(email)
                    .password(passwordEncoder.encode(rawPassword))
                    .role(Role.READER)
                    .status(AccountStatus.PENDING)
                    .emailVerified(false)
                    .build();
        }

        userRepository.save(user);

        // Génération d'un code à 6 chiffres
        String code = String.format(
                "%06d",
                random.nextInt(1_000_000)
        );

        // Remplacement de l'ancien code
        codeRepository.deleteByEmail(email);

        RegistrationCode registrationCode = RegistrationCode.builder()
                .email(email)
                .codeHash(passwordEncoder.encode(code))
                .expiresAt(
                        Instant.now().plus(
                                CODE_VALIDITY_MINUTES,
                                ChronoUnit.MINUTES
                        )
                )
                .attempts(0)
                .verified(false)
                .build();

        codeRepository.save(registrationCode);

        // Envoi du code par e-mail
        try {
            emailService.sendRegistrationCode(email, code);

        } catch (RuntimeException e) {

            codeRepository.deleteByEmail(email);

            log.error("Échec de l'envoi du code à {}", email);

            throw e;
        }
    }

    @Transactional
    // Deuxième étape : vérification du code
    public void verifyCode(String rawEmail, String code) {

        String email = normalize(rawEmail);

        RegistrationCode registrationCode = codeRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Aucun code demandé pour cet e-mail."
                ));

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Compte en attente introuvable."
                ));

        if (user.getRole() != Role.READER
                || user.getStatus() != AccountStatus.PENDING) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Ce compte ne peut pas être vérifié."
            );
        }

        if (registrationCode.isVerified() && user.isEmailVerified()) {
            return;
        }

        if (registrationCode.getExpiresAt().isBefore(Instant.now())) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Le code a expiré. Demandez un nouveau code."
            );
        }

        if (registrationCode.getAttempts() >= MAX_ATTEMPTS) {

            throw new ResponseStatusException(
                    HttpStatus.TOO_MANY_REQUESTS,
                    "Trop de tentatives. Demandez un nouveau code."
            );
        }

        if (!passwordEncoder.matches(
                code.trim(),
                registrationCode.getCodeHash()
        )) {

            registrationCode.setAttempts(
                    registrationCode.getAttempts() + 1
            );

            codeRepository.save(registrationCode);

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Code incorrect."
            );
        }

        // Confirmation de l'adresse e-mail
        registrationCode.setVerified(true);
        registrationCode.setExpiresAt(
                Instant.now().plus(
                        VERIFIED_VALIDITY_MINUTES,
                        ChronoUnit.MINUTES
                )
        );

        codeRepository.save(registrationCode);

        user.setEmailVerified(true);

        // Le compte reste PENDING jusqu'au choix des catégories
        userRepository.save(user);

    }

    private String normalize(String email) {
        return email.trim().toLowerCase();
    }
}
