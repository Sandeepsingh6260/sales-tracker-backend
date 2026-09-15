package com.dollop.app.service.impl;

import com.dollop.app.dto.reponse.ConversionRateDTO;
import com.dollop.app.dto.reponse.SalesSummaryDTO;
import com.dollop.app.dto.reponse.UserProgressResponseDTO;
import com.dollop.app.entity.Target;
import com.dollop.app.entity.User;
import com.dollop.app.repository.*;
import com.dollop.app.security.JwtTokenProvider;
import com.dollop.app.service.ReportService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import jakarta.servlet.http.HttpServletRequest;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.*;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class ReportServiceImpl implements ReportService {

    @Autowired private UserRepository userRepository;
    @Autowired private LeadRepository leadRepository;
    @Autowired private DealRepository dealRepository;
    @Autowired private SaleRepository saleRepository;
    @Autowired private TargetRepository targetRepository;
    @Autowired private JwtTokenProvider jwtTokenProvider;

    private Long getCurrentCompanyId() {
        HttpServletRequest request = ((ServletRequestAttributes) RequestContextHolder.getRequestAttributes()).getRequest();
        String token = request.getHeader("Authorization").substring(7);
        return jwtTokenProvider.getCompanyIdFromToken(token);
    }

//    @Override
//    public Page<UserProgressResponseDTO> getUserPerformance(YearMonth month, Pageable pageable) {
//        Long companyId = getCurrentCompanyId();
//        Page<User> users = userRepository.findByCompanyIdExcludingAdmins(companyId, pageable);        
//        List<User> nonAdminUsers = users.getContent().stream()
//                .filter(user -> {
//                    if (user.getRoles() == null || user.getRoles().isEmpty()) {
//                        return true;
//                    }
//                    return user.getRoles().stream()
//                            .noneMatch(role -> {
//                                String roleName = role.getRoleName();
//                                return roleName != null && 
//                                       (roleName.equalsIgnoreCase("ADMIN") || 
//                                        roleName.equalsIgnoreCase("SUPER_ADMIN") ||
//                                        roleName.equalsIgnoreCase("ROLE_ADMIN") ||
//                                        roleName.equalsIgnoreCase("ROLE_SUPER_ADMIN"));
//                            });
//                })
//                .collect(Collectors.toList());
//        
//        List<UserProgressResponseDTO> dtos = nonAdminUsers.stream()
//                .map(user -> buildUserProgress(user, month))
//                .collect(Collectors.toList());
//        
//        return new PageImpl<>(dtos, pageable, nonAdminUsers.size());
//    }

    @Override
    public Page<UserProgressResponseDTO> getUserPerformance(YearMonth month, Pageable pageable) {
        Long companyId = getCurrentCompanyId();
        Page<User> users = userRepository.findSalesUsersByCompanyId(companyId, pageable);
        List<UserProgressResponseDTO> dtos = users.getContent().stream()
                .map(user -> buildUserProgress(user, month))
                .collect(Collectors.toList());
        return new PageImpl<>(dtos, pageable, users.getTotalElements());
    }
    
    
    private UserProgressResponseDTO buildUserProgress(User user, YearMonth month) {
        LocalDate start = month.atDay(1);
        LocalDate end = month.atEndOfMonth();
        LocalDateTime startDateTime = start.atStartOfDay();
        LocalDateTime endDateTime = end.atTime(23, 59, 59);

        Long leadsCreated = leadRepository.countByAssignedToIdAndCreatedAtBetween(user.getId(), startDateTime, endDateTime);
        Long leadsConverted = leadRepository.countConvertedToDealByUser(user.getId(), startDateTime, endDateTime);
        
        Long dealsWon = dealRepository.countByAssignedToIdAndDealStageAndClosingDateBetween(user.getId(), "CLOSED_WON", startDateTime, endDateTime);
        Double totalSales = saleRepository.sumSaleAmountByUserIdAndSaleDateBetween(user.getId(), startDateTime, endDateTime);

        Optional<Target> targetOpt = targetRepository.findByUserIdAndTargetMonthAndTargetYear(user.getId(), month.getMonthValue(), month.getYear());
        Double targetAmount = targetOpt.map(Target::getTargetAmount).orElse(0.0);
        Double achievement = (targetAmount > 0 && totalSales != null) ? (totalSales / targetAmount) * 100 : 0.0;

        UserProgressResponseDTO dto = new UserProgressResponseDTO();
        dto.setUserId(user.getId());
        dto.setUserName(user.getName());
        dto.setLeadsCreated(leadsCreated);
        dto.setLeadsConvertedToDeals(leadsConverted);
        dto.setDealsWon(dealsWon);
        dto.setTotalSalesAmount(totalSales != null ? totalSales : 0.0);
        dto.setTargetAmount(targetAmount);
        dto.setAchievementPercentage(achievement);
        return dto;
    }

    @Override
    public List<ConversionRateDTO> getLeadConversionRates() {
        Long companyId = getCurrentCompanyId();
        long totalLeads = leadRepository.countByCompanyId(companyId);
        long contacted = leadRepository.countByCompanyIdAndStatus(companyId, "CONTACTED");
        long qualified = leadRepository.countByCompanyIdAndStatus(companyId, "QUALIFIED");
        long lost = leadRepository.countByCompanyIdAndStatus(companyId, "LOST");
        long dealsWon = dealRepository.countByCompanyIdAndDealStage(companyId, "CLOSED_WON");

        List<ConversionRateDTO> list = new ArrayList<>();
        list.add(new ConversionRateDTO("Total Leads", totalLeads, 100.0));
        list.add(new ConversionRateDTO("Contacted", contacted, totalLeads == 0 ? 0 : (contacted * 100.0 / totalLeads)));
        list.add(new ConversionRateDTO("Qualified", qualified, totalLeads == 0 ? 0 : (qualified * 100.0 / totalLeads)));
        list.add(new ConversionRateDTO("Lost", lost, totalLeads == 0 ? 0 : (lost * 100.0 / totalLeads)));
        list.add(new ConversionRateDTO("Deals Won", dealsWon, totalLeads == 0 ? 0 : (dealsWon * 100.0 / totalLeads)));
        return list;
    }

    @Override
    public SalesSummaryDTO getSalesSummary(LocalDate startDate, LocalDate endDate) {
        Long companyId = getCurrentCompanyId();
        LocalDateTime startDateTime = startDate.atStartOfDay();
        LocalDateTime endDateTime = endDate.atTime(23, 59, 59);
        
        Long totalLeads = leadRepository.countByCompanyIdAndCreatedAtBetween(companyId, startDateTime, endDateTime);
        Long totalDeals = dealRepository.countByCompanyIdAndClosingDateBetween(companyId, startDateTime, endDateTime);
        Double totalRevenue = saleRepository.sumSaleAmountByCompanyIdAndSaleDateBetween(companyId, startDateTime, endDateTime);

        double conversionRate = (totalLeads == 0 || totalDeals == null) ? 0 : (totalDeals * 100.0 / totalLeads);

        System.out.println("Company ID: " + companyId);
        System.out.println("StartDate: " + startDate + ", EndDate: " + endDate);
        System.out.println("Total leads from repo: " + totalLeads);
        System.out.println("Total deals from repo: " + totalDeals);
        System.out.println("Total revenue from repo: " + totalRevenue);
        
        SalesSummaryDTO dto = new SalesSummaryDTO();
        dto.setPeriodStart(startDate);
        dto.setPeriodEnd(endDate);
        dto.setTotalDeals(totalDeals != null ? totalDeals : 0L);
        dto.setTotalRevenue(totalRevenue != null ? totalRevenue : 0.0);
        dto.setTotalLeads(totalLeads != null ? totalLeads : 0L);
        dto.setConversionRate(conversionRate);
        return dto;
    }

    @Override
    public Page<UserProgressResponseDTO> getAchievementReport(YearMonth month, Pageable pageable) {
        Page<UserProgressResponseDTO> page = getUserPerformance(month, pageable);
        List<UserProgressResponseDTO> sorted = page.getContent().stream()
                .sorted(Comparator.comparing(UserProgressResponseDTO::getAchievementPercentage).reversed())
                .collect(Collectors.toList());
        return new PageImpl<>(sorted, pageable, page.getTotalElements());
    }
}