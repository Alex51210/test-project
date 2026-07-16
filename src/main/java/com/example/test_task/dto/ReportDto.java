package com.example.test_task.dto;

import com.example.test_task.model.RequestStatus;

import java.util.Map;

public record ReportDto(
        Map<RequestStatus, Long> statusCounts,
        long overdueCount,
        Map<String, Long> completedByPerformer
) {}
