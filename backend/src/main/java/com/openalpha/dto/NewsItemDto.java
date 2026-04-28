package com.openalpha.dto;

public record NewsItemDto(
        String uuid,
        String title,
        String publisher,
        String link,
        Long publishedAt,
        String thumbnail
) {}
