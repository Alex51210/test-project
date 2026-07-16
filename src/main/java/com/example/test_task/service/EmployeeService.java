package com.example.test_task.service;

import com.example.test_task.dto.CreateEmployeeDto;
import com.example.test_task.dto.EmployeeDto;
import com.example.test_task.exception.EntityNotFoundException;
import com.example.test_task.model.Employee;
import com.example.test_task.repository.EmployeeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class EmployeeService {

    private final EmployeeRepository employeeRepository;

    public EmployeeService(EmployeeRepository employeeRepository) {
        this.employeeRepository = employeeRepository;
    }

    public List<EmployeeDto> findAll() {
        return employeeRepository.findAll().stream()
                .map(EmployeeDto::fromEntity)
                .toList();
    }

    public EmployeeDto findById(Long id) {
        Employee employee = employeeRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Employee not found: " + id));
        return EmployeeDto.fromEntity(employee);
    }

    public EmployeeDto create(CreateEmployeeDto dto) {
        Employee employee = new Employee(dto.fullName(), dto.department(), dto.position());
        return EmployeeDto.fromEntity(employeeRepository.save(employee));
    }

    public EmployeeDto update(Long id, CreateEmployeeDto dto) {
        Employee employee = employeeRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Employee not found: " + id));
        employee.setFullName(dto.fullName());
        employee.setDepartment(dto.department());
        employee.setPosition(dto.position());
        return EmployeeDto.fromEntity(employeeRepository.save(employee));
    }

    public void delete(Long id) {
        if (!employeeRepository.existsById(id)) {
            throw new EntityNotFoundException("Employee not found: " + id);
        }
        employeeRepository.deleteById(id);
    }

    public Employee getEntity(Long id) {
        return employeeRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Employee not found: " + id));
    }
}
