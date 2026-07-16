package com.example.test_task.controller;

import com.example.test_task.dto.CreateRequestDto;
import com.example.test_task.dto.PageResponse;
import com.example.test_task.dto.RequestDto;
import com.example.test_task.dto.UpdatePerformerDto;
import com.example.test_task.dto.UpdateStatusDto;
import com.example.test_task.model.RequestStatus;
import com.example.test_task.service.RequestService;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/requests")
public class RequestController {

    private final RequestService requestService;

    public RequestController(RequestService requestService) {
        this.requestService = requestService;
    }

    @GetMapping
    public PageResponse<RequestDto> findAll(
            @RequestParam(required = false) RequestStatus status,
            @RequestParam(required = false) Long performerId,
            @RequestParam(required = false) String department,
            @RequestParam(required = false) Boolean overdue,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        Page<RequestDto> result = requestService.findAll(status, performerId, department, overdue, page, size);
        return PageResponse.from(result);
    }

    @GetMapping("/{id}")
    public RequestDto findById(@PathVariable Long id) {
        return requestService.findById(id);
    }

    @PostMapping
    public ResponseEntity<RequestDto> create(@RequestBody CreateRequestDto dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(requestService.create(dto));
    }

    @PatchMapping("/{id}/status")
    public RequestDto updateStatus(@PathVariable Long id, @RequestBody UpdateStatusDto dto) {
        return requestService.updateStatus(id, dto.status());
    }

    @PatchMapping("/{id}/performer")
    public RequestDto updatePerformer(@PathVariable Long id, @RequestBody UpdatePerformerDto dto) {
        return requestService.updatePerformer(id, dto.performerId());
    }
}
