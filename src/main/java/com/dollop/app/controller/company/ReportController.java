package com.dollop.app.controller.company;

import com.dollop.app.dto.reponse.ConversionRateDTO;
import com.dollop.app.dto.reponse.SalesSummaryDTO;
import com.dollop.app.dto.reponse.UserProgressResponseDTO;
import com.dollop.app.service.ReportService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

@RestController
@RequestMapping("/api/company/reports")
@PreAuthorize("hasAnyRole('COMPANY_ADMIN', 'SALES_MANAGER')")
public class ReportController {

    @Autowired
    private ReportService reportService;

    /**
     * Get performance report for all users of the company for a specific month/year.
     * Sorted by user name (actual database column 'name').
     */
    @GetMapping("/user-performance")
    @PreAuthorize("hasAuthority('REPORT_VIEW')")
    public ResponseEntity<Page<UserProgressResponseDTO>> getUserPerformance(
            @RequestParam int year,
            @RequestParam int month,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        YearMonth yearMonth = YearMonth.of(year, month);
        // ✅ Sort by the real column "name" in the User entity
        PageRequest pageable = PageRequest.of(page, size, Sort.by("name").ascending());
        return ResponseEntity.ok(reportService.getUserPerformance(yearMonth, pageable));
    }

    /**
     * Get lead-to-deal conversion rates (overall for the company).
     */
    @GetMapping("/conversion-rates")
    @PreAuthorize("hasAuthority('REPORT_VIEW')")
    public ResponseEntity<List<ConversionRateDTO>> getLeadConversionRates() {
        return ResponseEntity.ok(reportService.getLeadConversionRates());
    }

    /**
     * Get sales summary for a given date range.
     * Dates are passed as LocalDate (ISO format).
     */
    @GetMapping("/sales-summary")
    @PreAuthorize("hasAuthority('REPORT_VIEW')")
    public ResponseEntity<SalesSummaryDTO> getSalesSummary(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        return ResponseEntity.ok(reportService.getSalesSummary(startDate, endDate));
    }

    /**
     * Get achievement report (target vs actual) sorted by highest achievement.
     * No database sort – sorting is performed in memory after DTO conversion.
     */
    @GetMapping("/achievement-report")
    @PreAuthorize("hasAuthority('REPORT_VIEW')")
    public ResponseEntity<Page<UserProgressResponseDTO>> getAchievementReport(
            @RequestParam int year,
            @RequestParam int month,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        YearMonth yearMonth = YearMonth.of(year, month);
        // ✅ No sort on the database query – we sort in memory inside the service
        PageRequest pageable = PageRequest.of(page, size);
        return ResponseEntity.ok(reportService.getAchievementReport(yearMonth, pageable));
    }
}