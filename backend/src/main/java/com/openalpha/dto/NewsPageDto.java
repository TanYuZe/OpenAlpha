package com.openalpha.dto;

import java.util.List;

public record NewsPageDto(
        List<NewsItemDto> content,
        int page,
        int size,
        long totalElements,
        int totalPages
) {}
