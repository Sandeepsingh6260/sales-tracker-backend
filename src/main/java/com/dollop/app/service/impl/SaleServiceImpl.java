package com.dollop.app.service.impl;

import com.dollop.app.dto.reponse.SaleResponseDTO;
import com.dollop.app.dto.request.SaleRequestDTO;
import com.dollop.app.entity.Company;
import com.dollop.app.entity.Deal;
import com.dollop.app.entity.Sale;
import com.dollop.app.repository.CompanyRepository;
import com.dollop.app.repository.DealRepository;
import com.dollop.app.repository.SaleRepository;
import com.dollop.app.security.JwtTokenProvider;
import com.dollop.app.service.SaleService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import jakarta.servlet.http.HttpServletRequest;

@Service
@Transactional
public class SaleServiceImpl implements SaleService {

    @Autowired private SaleRepository saleRepository;
    @Autowired private DealRepository dealRepository;
    @Autowired private CompanyRepository companyRepository;
    @Autowired private JwtTokenProvider jwtTokenProvider;

    private Long getCurrentCompanyId() {
        HttpServletRequest request = ((ServletRequestAttributes) RequestContextHolder.getRequestAttributes()).getRequest();
        String token = request.getHeader("Authorization").substring(7);
        return jwtTokenProvider.getCompanyIdFromToken(token);
    }

    private Long getCurrentUserId() {
        HttpServletRequest request = ((ServletRequestAttributes) RequestContextHolder.getRequestAttributes()).getRequest();
        String token = request.getHeader("Authorization").substring(7);
        return jwtTokenProvider.getUserIdFromToken(token);
    }

    @Override
    public SaleResponseDTO createSale(SaleRequestDTO request) {
        Long companyId = getCurrentCompanyId();
        Company company = companyRepository.findById(companyId)
                .orElseThrow(() -> new RuntimeException("Company not found"));
        Deal deal = dealRepository.findById(request.getDealId())
                .orElseThrow(() -> new RuntimeException("Deal not found"));
        if (!deal.getCompany().getId().equals(companyId)) {
            throw new RuntimeException("Access denied: deal does not belong to your company");
        }
        Sale sale = new Sale();
        sale.setCompany(company);
        sale.setDeal(deal);
        sale.setSaleAmount(request.getSaleAmount());
        sale.setPaymentStatus(request.getPaymentStatus() != null ? request.getPaymentStatus() : "PENDING");
        sale.setInvoiceNumber(request.getInvoiceNumber());
        sale = saleRepository.save(sale);
        return convertToDTO(sale);
    }

    @Override
    public SaleResponseDTO updateSale(Long id, SaleRequestDTO request) {
        Sale sale = saleRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Sale not found"));
        if (!sale.getCompany().getId().equals(getCurrentCompanyId())) {
            throw new RuntimeException("Access denied");
        }
        sale.setSaleAmount(request.getSaleAmount());
        sale.setPaymentStatus(request.getPaymentStatus());
        sale.setInvoiceNumber(request.getInvoiceNumber());
        sale = saleRepository.save(sale);
        return convertToDTO(sale);
    }

    @Override
    public void deleteSale(Long id) {
        Sale sale = saleRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Sale not found"));
        if (!sale.getCompany().getId().equals(getCurrentCompanyId())) {
            throw new RuntimeException("Access denied");
        }
        saleRepository.delete(sale);
    }

    @Override
    public SaleResponseDTO getSaleById(Long id) {
        Sale sale = saleRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Sale not found"));
        if (!sale.getCompany().getId().equals(getCurrentCompanyId())) {
            throw new RuntimeException("Access denied");
        }
        return convertToDTO(sale);
    }

    @Override
    public Page<SaleResponseDTO> getAllSales(Pageable pageable) {
        return saleRepository.findByCompanyId(getCurrentCompanyId(), pageable)
                .map(this::convertToDTO);
    }

    @Override
    public Page<SaleResponseDTO> getSalesAssignedToMe(Pageable pageable) {
        // Sales are linked to deals, and deals have assignedTo user
        return saleRepository.findByDealAssignedToId(getCurrentUserId(), pageable)
                .map(this::convertToDTO);
    }

    private SaleResponseDTO convertToDTO(Sale sale) {
        SaleResponseDTO dto = new SaleResponseDTO();
        dto.setId(sale.getId());
        dto.setDealId(sale.getDeal().getId());
        dto.setDealTitle(sale.getDeal().getLead() != null ? sale.getDeal().getLead().getName() : "Deal #" + sale.getDeal().getId());
        dto.setSaleAmount(sale.getSaleAmount());
        dto.setPaymentStatus(sale.getPaymentStatus());
        dto.setInvoiceNumber(sale.getInvoiceNumber());
        dto.setSaleDate(sale.getSaleDate());
        return dto;
    }
}