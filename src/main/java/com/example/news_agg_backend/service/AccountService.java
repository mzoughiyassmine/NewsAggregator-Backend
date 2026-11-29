package com.example.news_agg_backend.service;

import com.example.news_agg_backend.dto.ReaderProfileResponse;
import com.example.news_agg_backend.model.Category;
import com.example.news_agg_backend.model.User;
import com.example.news_agg_backend.repository.CategoryRepository;
import com.example.news_agg_backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AccountService {

    private final UserRepository userRepository;
    private final CategoryRepository categoryRepository;


    public ReaderProfileResponse getProfile(String email) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Utilisateur introuvable."
                ));

        // Récupérer les catégories de la base
        List<Category> foundCategories =
                categoryRepository.findAllById(user.getCategoryIds());

        // Associer chaque catégorie à son identifiant
        Map<String, Category> categoriesById = foundCategories.stream()
                .collect(Collectors.toMap(Category::getId, category -> category));

        // Reconstituer les deux listes dans le même ordre
        List<String> validCategoryIds = user.getCategoryIds().stream()
                .filter(categoriesById::containsKey)
                .toList();

        List<String> categoryNames = validCategoryIds.stream()
                .map(id -> categoriesById.get(id).getName())
                .toList();

        return new ReaderProfileResponse(
                user.getName(),
                user.getEmail(),
                validCategoryIds,
                categoryNames,
                user.getLanguage()
        );
    }

}
