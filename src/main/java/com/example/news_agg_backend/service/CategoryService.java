package com.example.news_agg_backend.service;

import com.example.news_agg_backend.config.CategoryInitializer;
import com.example.news_agg_backend.dto.CategoryRequest;
import com.example.news_agg_backend.dto.CategoryResponse;
import com.example.news_agg_backend.model.Article;
import com.example.news_agg_backend.model.Category;
import com.example.news_agg_backend.repository.ArticleRepository;
import com.example.news_agg_backend.repository.CategoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CategoryService {

    private final CategoryRepository categoryRepository;
    private final ArticleRepository articleRepository;

    public CategoryResponse create(CategoryRequest request) {
        String name = cleanName(request.name());
        String nameKey = name.toLowerCase(Locale.ROOT);

        if (categoryRepository.existsByNameKey(nameKey)) {
            throw alreadyExists();
        }

        Category category = Category.builder()
                .name(name)
                .nameKey(nameKey)
                .keywords(cleanKeywords(request.keywords()))
                .createdAt(LocalDateTime.now())
                .build();

        try {
            return CategoryResponse.from(categoryRepository.save(category));
        } catch (DataIntegrityViolationException e) {
            throw alreadyExists();
        }
    }

    public List<CategoryResponse> findAll() {
        return categoryRepository.findAll(
                        Sort.by(Sort.Direction.ASC, "nameKey"))
                .stream()
                .map(CategoryResponse::from)
                .toList();
    }

    @Transactional
    public CategoryResponse update(String id, CategoryRequest request) {
        Category category = getOrThrow(id);
        ensureNotDefault(category, "modifiée");

        String name = cleanName(request.name());
        String nameKey = name.toLowerCase(Locale.ROOT);

        if (categoryRepository.existsByNameKeyAndIdNot(nameKey, id)) {
            throw alreadyExists();
        }

        category.setName(name);
        category.setNameKey(nameKey);
        category.setKeywords(cleanKeywords(request.keywords()));

        Category saved;
        try {
            saved = categoryRepository.save(category);
        } catch (DataIntegrityViolationException e) {
            throw alreadyExists();
        }

        // Mettre à jour le nom de la catégorie dans les articles concernés.
        List<Article> articles = articleRepository.findByCategoryId(id);

        articles.forEach(article ->
                article.setCategoryName(saved.getName()));

        articleRepository.saveAll(articles);

        return CategoryResponse.from(saved);
    }

    @Transactional
    public void delete(String id) {
        Category category = getOrThrow(id);
        ensureNotDefault(category, "supprimée");

        Category fallback = categoryRepository.findByNameKey(
                        CategoryInitializer.DEFAULT_KEY)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.INTERNAL_SERVER_ERROR,
                        "Catégorie par défaut introuvable"));

        // Réaffecter les articles à la catégorie « Autres ».
        List<Article> articles = articleRepository.findByCategoryId(id);

        articles.forEach(article -> {
            article.setCategoryId(fallback.getId());
            article.setCategoryName(fallback.getName());
        });

        articleRepository.saveAll(articles);

        categoryRepository.delete(category);
    }

    private Category getOrThrow(String id) {
        return categoryRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Catégorie introuvable"));
    }

    private void ensureNotDefault(Category category, String action) {
        if (CategoryInitializer.DEFAULT_KEY.equals(category.getNameKey())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "La catégorie par défaut « "
                            + CategoryInitializer.DEFAULT_NAME
                            + " » ne peut pas être " + action);
        }
    }

    private String cleanName(String raw) {
        return raw.trim().replaceAll("\\s+", " ");
    }

    private List<String> cleanKeywords(List<String> raw) {
        if (raw == null) {
            return new ArrayList<>();
        }

        return raw.stream()
                .filter(Objects::nonNull)
                .map(k -> k.trim()
                        .replaceAll("\\s+", " ")
                        .toLowerCase(Locale.ROOT))
                .filter(k -> !k.isEmpty())
                .distinct()
                .collect(Collectors.toCollection(ArrayList::new));
    }

    private ResponseStatusException alreadyExists() {
        return new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Cette catégorie existe déjà");
    }
}
