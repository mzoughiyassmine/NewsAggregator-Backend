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

        List<String> categoryNames = categoryRepository
                .findAllById(user.getCategoryIds())
                .stream()
                .map(Category::getName)
                .toList();

        return new ReaderProfileResponse(
                user.getName(),
                user.getEmail(),
                user.getCategoryIds(),
                categoryNames,
                user.getLanguage()
        );
    }
}
