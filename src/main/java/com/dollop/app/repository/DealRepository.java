package com.dollop.app.repository;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.dollop.app.entity.Deal;

public interface DealRepository extends JpaRepository<Deal, Long> {

    Page<Deal> findByCompanyId(Long companyId, Pageable pageable);
    Page<Deal> findByAssignedToId(Long userId, Pageable pageable);
    boolean existsByLeadId(Long leadId);
    
    long countByCompanyIdAndDealStage(Long companyId, String dealStage);
 // Count won deals per user
    @Query("SELECT d.assignedTo.id, COUNT(d) FROM Deal d WHERE d.dealStage = 'CLOSED_WON' GROUP BY d.assignedTo.id")
    List<Object[]> countWonDealsByUser();

    // Filter by closing date
    @Query("SELECT d.assignedTo.id, COUNT(d) FROM Deal d WHERE d.dealStage = 'CLOSED_WON' AND d.closingDate BETWEEN :start AND :end GROUP BY d.assignedTo.id")
    List<Object[]> countWonDealsByUserAndDateRange(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);
    //  Global count by deal stage (across all companies)
    long countByDealStage(String dealStage);
    
    //  Deal stage distribution (global)
    @Query("SELECT d.dealStage, COUNT(d) FROM Deal d GROUP BY d.dealStage")
    List<Object[]> getDealStageCounts();
    
    long countByCompanyIdAndClosingDateBetween(Long companyId, LocalDateTime start, LocalDateTime end);
    
    long countByAssignedToIdAndDealStageAndClosingDateBetween(Long userId, String dealStage, LocalDateTime start, LocalDateTime end);
}