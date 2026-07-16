package com.example.test_task.controller;

import com.example.test_task.service.TestDataGenerationService;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api")
public class PerformanceController {

    private final TestDataGenerationService testDataService;
    private final JdbcTemplate jdbcTemplate;

    public PerformanceController(TestDataGenerationService testDataService, JdbcTemplate jdbcTemplate) {
        this.testDataService = testDataService;
        this.jdbcTemplate = jdbcTemplate;
    }

    @PostMapping("/test-data/generate")
    public Map<String, Object> generateTestData(
            @RequestParam(defaultValue = "1000") int employees,
            @RequestParam(defaultValue = "1000000") int requests) {
        String result = testDataService.generate(employees, requests);
        return Map.of("message", result);
    }

    @GetMapping("/performance/benchmark")
    public Map<String, Object> benchmark(@RequestParam Long performerId) {
        jdbcTemplate.execute("DROP INDEX IF EXISTS idx_requests_performer_status_deadline");

        String countSql = "SELECT COUNT(*) FROM requests " +
                "WHERE performer_id = ? AND status = 'IN_PROGRESS' AND deadline < CURRENT_DATE";

        String selectSql = "SELECT id FROM requests " +
                "WHERE performer_id = ? AND status = 'IN_PROGRESS' AND deadline < CURRENT_DATE " +
                "ORDER BY deadline ASC LIMIT 100";

        long t1 = System.nanoTime();
        long countWithout = jdbcTemplate.queryForObject(countSql, Long.class, performerId);
        double countWithoutMs = (System.nanoTime() - t1) / 1_000_000.0;

        long t2 = System.nanoTime();
        long rowsWithout = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM (" + selectSql + ") sub", Long.class, performerId);
        double selectWithoutMs = (System.nanoTime() - t2) / 1_000_000.0;

        jdbcTemplate.execute(
                "CREATE INDEX idx_requests_performer_status_deadline " +
                "ON requests (performer_id, status, deadline)");

        long t3 = System.nanoTime();
        long countWith = jdbcTemplate.queryForObject(countSql, Long.class, performerId);
        double countWithMs = (System.nanoTime() - t3) / 1_000_000.0;

        long t4 = System.nanoTime();
        long rowsWith = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM (" + selectSql + ") sub", Long.class, performerId);
        double selectWithMs = (System.nanoTime() - t4) / 1_000_000.0;

        double speedupCount = countWithMs > 0 ? countWithoutMs / countWithMs : 0;
        double speedupSelect = selectWithMs > 0 ? selectWithoutMs / selectWithMs : 0;

        return Map.of(
                "performerId", performerId,
                "overdueInProgressCount", countWith,
                "withoutIndex", Map.of(
                        "countQueryMs", Math.round(countWithoutMs * 1000.0) / 1000.0,
                        "sortedQueryMs", Math.round(selectWithoutMs * 1000.0) / 1000.0
                ),
                "withIndex", Map.of(
                        "countQueryMs", Math.round(countWithMs * 1000.0) / 1000.0,
                        "sortedQueryMs", Math.round(selectWithMs * 1000.0) / 1000.0
                ),
                "speedupCount", Math.round(speedupCount * 100.0) / 100.0 + "x",
                "speedupSorted", Math.round(speedupSelect * 100.0) / 100.0 + "x",
                "optimizationApplied", "CREATE INDEX idx_requests_performer_status_deadline ON requests(performer_id, status, deadline)"
        );
    }

    @PostMapping("/performance/optimize")
    public Map<String, String> applyOptimization() {
        jdbcTemplate.execute(
                "CREATE INDEX IF NOT EXISTS idx_requests_performer_status_deadline " +
                "ON requests (performer_id, status, deadline)");
        return Map.of("message", "Composite index idx_requests_performer_status_deadline created");
    }
}
