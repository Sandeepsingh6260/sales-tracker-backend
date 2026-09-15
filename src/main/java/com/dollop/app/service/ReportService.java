package com.dollop.app.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import com.dollop.app.dto.reponse.ConversionRateDTO;
import com.dollop.app.dto.reponse.SalesSummaryDTO;
import com.dollop.app.dto.reponse.UserProgressResponseDTO;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

public interface ReportService {
    
    // User performance report for a given month/year
    Page<UserProgressResponseDTO> getUserPerformance(YearMonth month, Pageable pageable);
    
    // Lead-to-deal conversion rates (overall for the company)
    List<ConversionRateDTO> getLeadConversionRates();
    
    // Sales summary for a given date range
    SalesSummaryDTO getSalesSummary(LocalDate startDate, LocalDate endDate);
    
    // Achievement report for all users (target vs actual)
    Page<UserProgressResponseDTO> getAchievementReport(YearMonth month, Pageable pageable);
}