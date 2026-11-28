
package com.example.news_agg_backend.repository;

import com.example.news_agg_backend.model.SourceRSS;
import com.example.news_agg_backend.model.SourceStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SourceRSSRepository extends JpaRepository<SourceRSS, String> {
    Optional<SourceRSS> findByUrl(String url);

    boolean existsByUrl(String url);

    boolean existsByUrlAndIdNot(String url, String id);

    List<SourceRSS> findByStatus(SourceStatus status);
}
