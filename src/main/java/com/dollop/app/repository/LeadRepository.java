package com.dollop.app.repository;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.dollop.app.entity.Lead;

public interface LeadRepository extends JpaRepository<Lead, Long> {

    Page<Lead> findByCompanyId(Long companyId, Pageable pageable);
    Page<Lead> findByAssignedToId(Long userId, Pageable pageable);

    long countByCompanyId(Long companyId);
    long countByCompanyIdAndStatus(Long companyId, String status);

    // ✅ Global count by status (across all companies)
    long countByStatus(String status);

    @Query("SELECT MONTH(l.createdAt) as month, COUNT(l) FROM Lead l GROUP BY MONTH(l.createdAt)")
    List<Object[]> getMonthlyLeadCount();
    
    @Query("SELECT COUNT(l) FROM Lead l WHERE l.assignedTo.id = :userId AND l.createdAt BETWEEN :start AND :end")
    long countByAssignedToIdAndCreatedAtBetween(@Param("userId") Long userId, @Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    @Query("SELECT COUNT(l) FROM Lead l WHERE l.company.id = :companyId AND l.createdAt BETWEEN :start AND :end")
    long countByCompanyIdAndCreatedAtBetween(@Param("companyId") Long companyId, @Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    @Query("SELECT COUNT(l) FROM Lead l " +
           "WHERE l.assignedTo.id = :userId " +
           "AND EXISTS (SELECT d FROM Deal d WHERE d.lead.id = l.id) " +
           "AND l.createdAt BETWEEN :start AND :end")
    long countConvertedToDealByUser(@Param("userId") Long userId,
                                    @Param("start") LocalDateTime start,
                                    @Param("end") LocalDateTime end);
    
   // Count leads created per user (global)
    @Query("SELECT l.assignedTo.id, COUNT(l) FROM Lead l GROUP BY l.assignedTo.id")
    List<Object[]> countLeadsByUser();

    // Optionally filter by date range
    @Query("SELECT l.assignedTo.id, COUNT(l) FROM Lead l WHERE l.createdAt BETWEEN :start AND :end GROUP BY l.assignedTo.id")
    List<Object[]> countLeadsByUserAndDateRange(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);
}