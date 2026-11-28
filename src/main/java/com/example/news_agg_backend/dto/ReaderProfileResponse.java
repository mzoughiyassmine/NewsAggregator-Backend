package com.example.news_agg_backend.dto;

import java.util.List;

public record ReaderProfileResponse(
        String name,
        String email,
        List<String> categoryIds,
        List<String> categories,
        String language
) {
}
