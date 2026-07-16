package com.example.test_task.repository;

import com.example.test_task.model.Request;
import com.example.test_task.model.RequestStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface RequestRepository extends JpaRepository<Request, Long> {

    @Query("SELECT r FROM Request r " +
           "LEFT JOIN FETCH r.author a " +
           "LEFT JOIN FETCH r.performer p " +
           "WHERE (:status IS NULL OR r.status = :status) " +
           "AND (:performerId IS NULL OR r.performer.id = :performerId) " +
           "AND (:department IS NULL OR p.department = :department) " +
           "AND (:overdueOnly = false OR (r.deadline < CURRENT_DATE AND r.status <> 'COMPLETED')) " +
           "ORDER BY r.deadline ASC")
    Page<Request> findWithFilters(
            @Param("status") RequestStatus status,
            @Param("performerId") Long performerId,
            @Param("department") String department,
            @Param("overdueOnly") Boolean overdueOnly,
            Pageable pageable);

    @Query("SELECT r FROM Request r " +
           "LEFT JOIN FETCH r.author a " +
           "LEFT JOIN FETCH r.performer p " +
           "WHERE r.performer.id = :performerId " +
           "AND r.status = :status " +
           "AND r.deadline < CURRENT_DATE " +
           "ORDER BY r.deadline ASC")
    List<Request> findOverdueByPerformerAndStatus(
            @Param("performerId") Long performerId,
            @Param("status") RequestStatus status);

    @Query("SELECT COUNT(r) FROM Request r WHERE r.performer.id = :performerId AND r.status = :status AND r.deadline < CURRENT_DATE")
    long countOverdueByPerformerAndStatus(
            @Param("performerId") Long performerId,
            @Param("status") RequestStatus status);

    @Query(value = "SELECT COALESCE(MAX(id), 0) FROM requests", nativeQuery = true)
    long findMaxId();
}
