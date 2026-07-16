package com.example.test_task.service;

import com.example.test_task.dto.ReportDto;
import com.example.test_task.model.RequestStatus;
import com.example.test_task.repository.RequestRepository;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@Transactional(readOnly = true)
public class ReportService {

    private final JdbcTemplate jdbcTemplate;

    public ReportService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public ReportDto generateReport() {
        Map<RequestStatus, Long> statusCounts = getStatusCounts();
        long overdueCount = getOverdueCount();
        Map<String, Long> completedByPerformer = getCompletedByPerformer();

        return new ReportDto(statusCounts, overdueCount, completedByPerformer);
    }

    private Map<RequestStatus, Long> getStatusCounts() {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "SELECT status, COUNT(*) AS cnt FROM requests GROUP BY status");

        Map<RequestStatus, Long> counts = new HashMap<>();
        for (RequestStatus s : RequestStatus.values()) {
            counts.put(s, 0L);
        }
        for (Map<String, Object> row : rows) {
            RequestStatus status = RequestStatus.valueOf((String) row.get("status"));
            counts.put(status, (Long) row.get("cnt"));
        }
        return counts;
    }

    private long getOverdueCount() {
        Long count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM requests WHERE deadline < CURRENT_DATE AND status <> 'COMPLETED'",
                Long.class);
        return count != null ? count : 0L;
    }

    private Map<String, Long> getCompletedByPerformer() {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "SELECT e.full_name, COUNT(r.id) AS cnt " +
                "FROM requests r JOIN employees e ON r.performer_id = e.id " +
                "WHERE r.status = 'COMPLETED' " +
                "GROUP BY e.full_name ORDER BY cnt DESC");

        Map<String, Long> result = new HashMap<>();
        for (Map<String, Object> row : rows) {
            result.put((String) row.get("full_name"), (Long) row.get("cnt"));
        }
        return result;
    }
}
