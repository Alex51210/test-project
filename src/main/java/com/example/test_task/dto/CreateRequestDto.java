package com.example.test_task.dto;

import java.time.LocalDate;

public record CreateRequestDto(
        Long authorId,
        Long performerId,
        String description,
        LocalDate deadline
) {}
