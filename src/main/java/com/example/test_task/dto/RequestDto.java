package com.example.test_task.dto;

import com.example.test_task.model.Request;
import com.example.test_task.model.RequestStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record RequestDto(
        Long id,
        String number,
        LocalDateTime createdAt,
        Long authorId,
        String authorName,
        Long performerId,
        String performerName,
        String description,
        LocalDate deadline,
        RequestStatus status
) {
    public static RequestDto fromEntity(Request r) {
        return new RequestDto(
                r.getId(),
                r.getNumber(),
                r.getCreatedAt(),
                r.getAuthor().getId(),
                r.getAuthor().getFullName(),
                r.getPerformer().getId(),
                r.getPerformer().getFullName(),
                r.getDescription(),
                r.getDeadline(),
                r.getStatus()
        );
    }
}
