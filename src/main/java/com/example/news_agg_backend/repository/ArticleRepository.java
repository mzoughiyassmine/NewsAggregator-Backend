
package com.example.news_agg_backend.repository;

import com.example.news_agg_backend.model.Article;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ArticleRepository extends JpaRepository<Article, String> {
    Optional<Article> findByLink(String link);

    boolean existsByLink(String link);

    List<Article> findByCategoryId(String categoryId);

    Page<Article> findByCategoryIdIn(Collection<String> categoryIds, Pageable pageable);
}
