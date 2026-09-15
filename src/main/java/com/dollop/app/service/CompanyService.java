package com.dollop.app.service;


import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import com.dollop.app.dto.reponse.CompanyResponseDTO;
import com.dollop.app.dto.reponse.UserResponseDTO;
import com.dollop.app.dto.request.CreateCompanyRequestDTO;
import com.dollop.app.dto.request.CreateUserRequestDTO;
import com.dollop.app.dto.request.UpdateCompanyRequestDTO;

public interface CompanyService {
    CompanyResponseDTO createCompany(CreateCompanyRequestDTO request);
    UserResponseDTO createCompanyAdmin(Long companyId, CreateUserRequestDTO request);
    Page<CompanyResponseDTO> getAllCompanies(Pageable pageable);
	
	CompanyResponseDTO updateCompany(Long id, UpdateCompanyRequestDTO request);
	void deleteCompany(Long id);
	CompanyResponseDTO toggleStatus(Long id);

}