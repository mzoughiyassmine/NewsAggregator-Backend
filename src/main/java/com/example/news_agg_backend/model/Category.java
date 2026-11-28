package com.example.news_agg_backend.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "categories", uniqueConstraints = {@UniqueConstraint(columnNames = "name_key")})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Category {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(nullable = false)
    private String name;

    @Column(name = "name_key", nullable = false, unique = true)
    private String nameKey;

    @ElementCollection
    @CollectionTable(
            name = "category_keywords",
            joinColumns = @JoinColumn(name = "category_id")
    )
    @Column(name = "keyword")
    @Builder.Default
    private List<String> keywords = new ArrayList<>();

    private LocalDateTime createdAt;
}
