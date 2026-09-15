package com.dollop.app.repository;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.dollop.app.entity.Sale;

public interface SaleRepository extends JpaRepository<Sale, Long> {

    Page<Sale> findByCompanyId(Long companyId, Pageable pageable);
    
    @Query("SELECT s FROM Sale s WHERE s.deal.assignedTo.id = :userId")
    Page<Sale> findByDealAssignedToId(@Param("userId") Long userId, Pageable pageable);
    
    @Query("SELECT SUM(s.saleAmount) FROM Sale s WHERE s.deal.assignedTo.id = :userId AND s.saleDate BETWEEN :start AND :end")
    Double sumSaleAmountByUserIdAndSaleDateBetween(@Param("userId") Long userId, @Param("start") LocalDateTime start, @Param("end") LocalDateTime end);
    
    @Query("SELECT SUM(s.saleAmount) FROM Sale s WHERE s.company.id = :companyId AND s.saleDate BETWEEN :start AND :end")
    Double sumSaleAmountByCompanyIdAndSaleDateBetween(@Param("companyId") Long companyId, @Param("start") LocalDateTime start, @Param("end") LocalDateTime end);
    
 // Sum sales amount per user
    @Query("SELECT s.deal.assignedTo.id, SUM(s.saleAmount) FROM Sale s GROUP BY s.deal.assignedTo.id")
    List<Object[]> sumSalesByUser();

    // Filter by sale date
    @Query("SELECT s.deal.assignedTo.id, SUM(s.saleAmount) FROM Sale s WHERE s.saleDate BETWEEN :start AND :end GROUP BY s.deal.assignedTo.id")
    List<Object[]> sumSalesByUserAndDateRange(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);
    
    // ✅ Monthly sales revenue (global, by month)
    @Query("SELECT MONTH(s.saleDate), SUM(s.saleAmount) FROM Sale s GROUP BY MONTH(s.saleDate)")
    List<Object[]> getMonthlySales();
    
    // ✅ Sales by company (top companies)
    @Query("SELECT c.name, SUM(s.saleAmount) FROM Sale s JOIN s.company c GROUP BY c.id ORDER BY SUM(s.saleAmount) DESC")
    List<Object[]> getSalesByCompany();
    
    // ✅ Global total sales amount
    @Query("SELECT COALESCE(SUM(s.saleAmount), 0) FROM Sale s")
    double sumAllSaleAmount();
    
    boolean existsByDealId(Long dealId);
}