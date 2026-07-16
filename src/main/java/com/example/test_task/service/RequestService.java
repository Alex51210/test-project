package com.example.test_task.service;

import com.example.test_task.dto.CreateRequestDto;
import com.example.test_task.dto.RequestDto;
import com.example.test_task.exception.EntityNotFoundException;
import com.example.test_task.exception.InvalidStatusTransitionException;
import com.example.test_task.model.Employee;
import com.example.test_task.model.Request;
import com.example.test_task.model.RequestStatus;
import com.example.test_task.repository.RequestRepository;
import jakarta.annotation.PostConstruct;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.concurrent.atomic.AtomicLong;

@Service
@Transactional
public class RequestService {

    private final RequestRepository requestRepository;
    private final EmployeeService employeeService;
    private final AtomicLong numberSequence = new AtomicLong(0);

    public RequestService(RequestRepository requestRepository, EmployeeService employeeService) {
        this.requestRepository = requestRepository;
        this.employeeService = employeeService;
    }

    @PostConstruct
    public void initSequence() {
        long maxId = requestRepository.findMaxId();
        numberSequence.set(maxId);
    }

    @Transactional(readOnly = true)
    public Page<RequestDto> findAll(RequestStatus status, Long performerId,
                                     String department, Boolean overdueOnly,
                                     int page, int size) {
        return requestRepository.findWithFilters(status, performerId, department,
                        overdueOnly != null ? overdueOnly : false,
                        PageRequest.of(page, size))
                .map(RequestDto::fromEntity);
    }

    @Transactional(readOnly = true)
    public RequestDto findById(Long id) {
        Request request = requestRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Request not found: " + id));
        return RequestDto.fromEntity(request);
    }

    public RequestDto create(CreateRequestDto dto) {
        Employee author = employeeService.getEntity(dto.authorId());
        Employee performer = employeeService.getEntity(dto.performerId());

        Request request = new Request(
                generateNumber(),
                author,
                performer,
                dto.description(),
                dto.deadline()
        );
        return RequestDto.fromEntity(requestRepository.save(request));
    }

    public RequestDto updateStatus(Long id, RequestStatus newStatus) {
        Request request = requestRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Request not found: " + id));

        if (!request.getStatus().canTransitionTo(newStatus)) {
            throw new InvalidStatusTransitionException(request.getStatus(), newStatus);
        }

        request.setStatus(newStatus);
        return RequestDto.fromEntity(requestRepository.save(request));
    }

    public RequestDto updatePerformer(Long id, Long newPerformerId) {
        Request request = requestRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Request not found: " + id));
        Employee performer = employeeService.getEntity(newPerformerId);

        request.setPerformer(performer);
        return RequestDto.fromEntity(requestRepository.save(request));
    }

    @Transactional(readOnly = true)
    public long countOverdueByPerformerAndStatus(Long performerId, RequestStatus status) {
        return requestRepository.countOverdueByPerformerAndStatus(performerId, status);
    }

    private String generateNumber() {
        return String.format("REQ-%07d", numberSequence.incrementAndGet());
    }

    public void resetSequence(long value) {
        numberSequence.set(value);
    }
}
