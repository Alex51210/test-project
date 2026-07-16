package com.example.test_task.dto;

import com.example.test_task.model.Employee;

public record EmployeeDto(
        Long id,
        String fullName,
        String department,
        String position
) {
    public static EmployeeDto fromEntity(Employee e) {
        return new EmployeeDto(e.getId(), e.getFullName(), e.getDepartment(), e.getPosition());
    }
}
