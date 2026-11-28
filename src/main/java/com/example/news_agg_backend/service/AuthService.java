package com.example.news_agg_backend.service;

import com.example.news_agg_backend.dto.ChangePasswordRequest;
import com.example.news_agg_backend.dto.LoginRequest;
import com.example.news_agg_backend.dto.LoginResponse;
import com.example.news_agg_backend.dto.RegisterRequest;
import com.example.news_agg_backend.model.AccountStatus;
import com.example.news_agg_backend.model.Category;
import com.example.news_agg_backend.model.Role;
import com.example.news_agg_backend.model.User;
import com.example.news_agg_backend.repository.CategoryRepository;
import com.example.news_agg_backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final CategoryRepository categoryRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    // Connexion Admin
    @Transactional
    public LoginResponse login(LoginRequest request) {

        String email = request.email().trim().toLowerCase();

        User user = userRepository.findByEmail(email)
                .orElseThrow(this::invalidCredentials);

        if (!passwordEncoder.matches(request.password(), user.getPassword())) {
            throw invalidCredentials();
        }

        if (user.getRole() != Role.ADMIN) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Accès réservé aux administrateurs"
            );
        }

        if (user.getStatus() != AccountStatus.ACTIVE) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Compte bloqué"
            );
        }

        String token = jwtService.generateToken(user);

        return new LoginResponse(
                token, user.getName(), user.getEmail(), user.getRole()
        );
    }

    @Transactional
    // Finalisation de l'inscription Reader
    public LoginResponse register(RegisterRequest request) {

        String email = request.email().trim().toLowerCase();

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Aucune inscription en attente pour cette adresse e-mail."
                ));

        if (user.getRole() != Role.READER) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Cette adresse e-mail ne peut pas être utilisée pour une inscription Reader."
            );
        }

        if (!user.isEmailVerified()) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Veuillez d'abord vérifier votre adresse e-mail."
            );
        }

        if (user.getStatus() != AccountStatus.PENDING) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Cette inscription a déjà été finalisée."
            );
        }

        // Vérification des catégories sélectionnées
        if (request.categoryIds() == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Veuillez sélectionner au moins 3 catégories."
            );
        }

        List<String> categoryIds = request.categoryIds().stream()
                .filter(id -> id != null && !id.isBlank())
                .map(String::trim)
                .distinct()
                .collect(Collectors.toCollection(ArrayList::new));

        if (categoryIds.size() < 3) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Sélectionnez au moins 3 catégories."
            );
        }

        List<Category> existingCategories =
                categoryRepository.findAllById(categoryIds);

        Set<String> existingIds = existingCategories.stream()
                .map(Category::getId)
                .collect(Collectors.toSet());

        if (!existingIds.containsAll(categoryIds)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Une ou plusieurs catégories sélectionnées sont invalides."
            );
        }

        // Vérification de la langue
        if (request.language() == null || request.language().isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Veuillez sélectionner une langue."
            );
        }

        String language = request.language().trim().toLowerCase();

        if (!Set.of("fr", "ar", "en").contains(language)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Langue non prise en charge."
            );
        }

        // Enregistrement des préférences
        user.getCategoryIds().clear();
        user.getCategoryIds().addAll(categoryIds);
        user.setLanguage(language);
        user.setStatus(AccountStatus.ACTIVE);

        userRepository.save(user);

        String token = jwtService.generateToken(user);

        return new LoginResponse(
                token, user.getName(), user.getEmail(), user.getRole()
        );
    }

    // Connexion Reader
    public LoginResponse readerLogin(LoginRequest request) {

        String email = request.email().trim().toLowerCase();

        User user = userRepository.findByEmail(email)
                .orElseThrow(this::invalidCredentials);

        if (!passwordEncoder.matches(request.password(), user.getPassword())) {
            throw invalidCredentials();
        }

        if (user.getRole() != Role.READER) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Accès réservé aux lecteurs"
            );
        }

        if (!user.isEmailVerified()) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Veuillez vérifier votre adresse e-mail avant de vous connecter."
            );
        }

        if (user.getStatus() == AccountStatus.PENDING) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Veuillez terminer votre inscription."
            );
        }

        if (user.getStatus() != AccountStatus.ACTIVE) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Votre compte est bloqué"
            );
        }

        String token = jwtService.generateToken(user);

        return new LoginResponse(
                token, user.getName(), user.getEmail(), user.getRole()
        );
    }

    // Changement du mot de passe
    public void changePassword(String email, ChangePasswordRequest request) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Utilisateur introuvable"
                ));

        if (!passwordEncoder.matches(request.oldPassword(), user.getPassword())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Ancien mot de passe incorrect"
            );
        }

        validateNewPassword(request.newPassword());

        if (passwordEncoder.matches(request.newPassword(), user.getPassword())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Le nouveau mot de passe doit être différent de l'ancien"
            );
        }

        user.setPassword(passwordEncoder.encode(request.newPassword()));

        userRepository.save(user);
    }

    private void validateNewPassword(String password) {

        boolean tooWeak = password.length() < 8
                || !password.matches(".*\\p{L}.*")
                || !password.matches(".*\\d.*");

        if (tooWeak) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Mot de passe trop faible : 8 caractères minimum, avec au moins une lettre et un chiffre"
            );
        }
    }

    private ResponseStatusException invalidCredentials() {
        return new ResponseStatusException(
                HttpStatus.UNAUTHORIZED,
                "Email ou mot de passe incorrect"
        );
    }
}
