package com.dollop.app.service.impl;


import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.dollop.app.dto.reponse.AchievementRankingDTO;
import com.dollop.app.dto.reponse.DealStageDTO;
import com.dollop.app.dto.reponse.FunnelStageDTO;
import com.dollop.app.dto.reponse.LeadTrendDTO;
import com.dollop.app.dto.reponse.MonthlySalesDTO;
import com.dollop.app.dto.reponse.SalesByCompanyDTO;
import com.dollop.app.dto.reponse.UserPerformanceDTO;
import com.dollop.app.entity.User;
import com.dollop.app.repository.DealRepository;
import com.dollop.app.repository.LeadRepository;
import com.dollop.app.repository.SaleRepository;
import com.dollop.app.repository.TargetRepository;
import com.dollop.app.repository.UserRepository;
import com.dollop.app.service.AnalyticsService;

@Service
public class AnalyticsServiceImpl implements AnalyticsService {

    @Autowired
    private LeadRepository leadRepository;
    @Autowired
    private DealRepository dealRepository;
    @Autowired
    private SaleRepository saleRepository;
    @Autowired
    private TargetRepository targetRepository;
    @Autowired
    private UserRepository userRepository;

    private final String[] MONTH_NAMES = {"Jan","Feb","Mar","Apr","May","Jun","Jul","Aug","Sep","Oct","Nov","Dec"};

    @Override
    public List<LeadTrendDTO> getMonthlyLeadTrend() {
        List<Object[]> results = leadRepository.getMonthlyLeadCount();
        // Prepare all months with zero leads, then fill
        Map<Integer, Long> map = new HashMap<>();
        for (Object[] row : results) {
            int month = ((Number) row[0]).intValue();
            long count = ((Number) row[1]).longValue();
            map.put(month, count);
        }
        List<LeadTrendDTO> list = new ArrayList<>();
        for (int i = 1; i <= 12; i++) {
            list.add(new LeadTrendDTO(MONTH_NAMES[i-1], map.getOrDefault(i, 0L)));
        }
        return list;
    }

    @Override
    public List<DealStageDTO> getDealStageDistribution() {
        List<Object[]> results = dealRepository.getDealStageCounts();
        return results.stream()
            .map(row -> new DealStageDTO((String) row[0], ((Number) row[1]).longValue()))
            .collect(Collectors.toList());
    }

    @Override
    public List<MonthlySalesDTO> getMonthlySalesRevenue() {
        List<Object[]> results = saleRepository.getMonthlySales();
        Map<Integer, Double> map = new HashMap<>();
        for (Object[] row : results) {
            int month = ((Number) row[0]).intValue();
            double amount = ((Number) row[1]).doubleValue();
            map.put(month, amount);
        }
        List<MonthlySalesDTO> list = new ArrayList<>();
        for (int i = 1; i <= 12; i++) {
            list.add(new MonthlySalesDTO(MONTH_NAMES[i-1], map.getOrDefault(i, 0.0)));
        }
        return list;
    }

    @Override
    public List<SalesByCompanyDTO> getSalesByCompany() {
        List<Object[]> results = saleRepository.getSalesByCompany();
        return results.stream()
            .limit(5) // top 5 companies
            .map(row -> new SalesByCompanyDTO((String) row[0], ((Number) row[1]).doubleValue()))
            .collect(Collectors.toList());
    }

    @Override
    public List<FunnelStageDTO> getLeadConversionFunnel() {
        long totalLeads = leadRepository.count();
        long contacted = leadRepository.countByStatus("CONTACTED");
        long qualified = leadRepository.countByStatus("QUALIFIED");
        long dealsWon = dealRepository.countByDealStage("CLOSED_WON"); // you may need to add this method
        return List.of(
            new FunnelStageDTO("Leads Created", totalLeads),
            new FunnelStageDTO("Contacted", contacted),
            new FunnelStageDTO("Qualified", qualified),
            new FunnelStageDTO("Deal Won", dealsWon)
        );
    }
    
    @Override
    public List<UserPerformanceDTO> getUserPerformanceForPeriod(LocalDate startDate, LocalDate endDate) {
        LocalDateTime start = startDate.atStartOfDay();
        LocalDateTime end = endDate.atTime(23, 59, 59);
        
        // Fetch aggregated data
        Map<Long, Long> leadsMap = leadRepository.countLeadsByUserAndDateRange(start, end)
                .stream().collect(Collectors.toMap(row -> (Long) row[0], row -> (Long) row[1]));
        Map<Long, Long> dealsMap = dealRepository.countWonDealsByUserAndDateRange(start, end)
                .stream().collect(Collectors.toMap(row -> (Long) row[0], row -> (Long) row[1]));
        Map<Long, Double> salesMap = saleRepository.sumSalesByUserAndDateRange(start, end)
                .stream().collect(Collectors.toMap(row -> (Long) row[0], row -> (Double) row[1]));
        
        List<User> users = userRepository.findAllExcludingSuperAdmin();
        
        List<UserPerformanceDTO> result = new ArrayList<>();
        for (User user : users) {
            UserPerformanceDTO dto = new UserPerformanceDTO();
            dto.setUserId(user.getId());
            dto.setUserName(user.getName());
            dto.setCompanyName(user.getCompany() != null ? user.getCompany().getName() : "N/A");
            dto.setLeadsCreated(leadsMap.getOrDefault(user.getId(), 0L));
            dto.setDealsWon(dealsMap.getOrDefault(user.getId(), 0L));
            dto.setTotalSalesAmount(salesMap.getOrDefault(user.getId(), 0.0));
            // Achievement % (optional) – requires target for this period
            // We can compute later or leave it for the ranking table
            dto.setAchievementPercentage(0.0); // placeholder
            result.add(dto);
        }
        return result;
    }

    @Override
    public List<AchievementRankingDTO> getAchievementRankingForPeriod(LocalDate startDate, LocalDate endDate) {
        // For simplicity, we'll use the same start/end for sales, and get target for the month of endDate
        int year = endDate.getYear();
        int month = endDate.getMonthValue();
        
        Map<Long, Double> targetMap = targetRepository.findTargetsForMonth(year, month)
                .stream().collect(Collectors.toMap(row -> (Long) row[0], row -> (Double) row[1]));
        
        // Get sales per user for the period
        LocalDateTime start = startDate.atStartOfDay();
        LocalDateTime end = endDate.atTime(23, 59, 59);
        Map<Long, Double> salesMap = saleRepository.sumSalesByUserAndDateRange(start, end)
                .stream().collect(Collectors.toMap(row -> (Long) row[0], row -> (Double) row[1]));
        
        List<User> users = userRepository.findAllExcludingSuperAdmin();
        
        List<AchievementRankingDTO> rankings = new ArrayList<>();
        for (User user : users) {
            double target = targetMap.getOrDefault(user.getId(), 0.0);
            double achieved = salesMap.getOrDefault(user.getId(), 0.0);
            double percentage = target > 0 ? (achieved / target) * 100 : 0.0;
            if (percentage == 0.0 && achieved == 0.0 && target == 0.0) continue; // skip users with no data
            
            AchievementRankingDTO dto = new AchievementRankingDTO();
            dto.setUserId(user.getId());
            dto.setUserName(user.getName());
            dto.setCompanyName(user.getCompany() != null ? user.getCompany().getName() : "N/A");
            dto.setTargetAmount(target);
            dto.setAchievedAmount(achieved);
            dto.setAchievementPercentage(percentage);
            rankings.add(dto);
        }
        
        // Sort by achievement percentage descending and assign ranks
        rankings.sort((a, b) -> Double.compare(b.getAchievementPercentage(), a.getAchievementPercentage()));
        for (int i = 0; i < rankings.size(); i++) {
            rankings.get(i).setRank(i + 1);
        }
        return rankings;
    }
    
}