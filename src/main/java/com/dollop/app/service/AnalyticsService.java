package com.dollop.app.service;

import java.time.LocalDate;
import java.util.List;

import com.dollop.app.dto.reponse.AchievementRankingDTO;
import com.dollop.app.dto.reponse.DealStageDTO;
import com.dollop.app.dto.reponse.FunnelStageDTO;
import com.dollop.app.dto.reponse.LeadTrendDTO;
import com.dollop.app.dto.reponse.MonthlySalesDTO;
import com.dollop.app.dto.reponse.SalesByCompanyDTO;
import com.dollop.app.dto.reponse.UserPerformanceDTO;

public interface AnalyticsService {
    List<LeadTrendDTO> getMonthlyLeadTrend();
    List<DealStageDTO> getDealStageDistribution();
    List<MonthlySalesDTO> getMonthlySalesRevenue();
    List<SalesByCompanyDTO> getSalesByCompany();
    List<FunnelStageDTO> getLeadConversionFunnel();
    List<UserPerformanceDTO> getUserPerformanceForPeriod(LocalDate startDate, LocalDate endDate);
    List<AchievementRankingDTO> getAchievementRankingForPeriod(LocalDate startDate, LocalDate endDate);
}
