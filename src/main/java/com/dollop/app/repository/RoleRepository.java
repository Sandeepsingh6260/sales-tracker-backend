package com.dollop.app.repository;


import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.dollop.app.entity.Role;


@Repository
public interface RoleRepository extends JpaRepository<Role, Long> {
	Optional<Role> findByCompanyIdAndRoleName(Long companyId, String roleName);
    boolean existsByCompanyIdAndRoleName(Long companyId, String roleName);
    List<Role> findByCompanyIdOrCompanyIdIsNull(Long companyId);

}