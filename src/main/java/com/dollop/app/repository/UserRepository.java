package com.dollop.app.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.dollop.app.entity.User;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmail(String email);
    boolean existsByEmail(String email);

    @EntityGraph(attributePaths = {"company", "roles"})
    @Query("SELECT u FROM User u WHERE NOT EXISTS (SELECT r FROM u.roles r WHERE r.roleName = 'SUPER_ADMIN')")
    Page<User> findAllWithCompany(Pageable pageable);

    @Query("SELECT DISTINCT u FROM User u " +
           "LEFT JOIN FETCH u.company " +
           "LEFT JOIN FETCH u.roles r " +
           "LEFT JOIN FETCH r.permissions " +
           "LEFT JOIN FETCH u.permissions " +
           "WHERE u.email = :email")
    Optional<User> findByEmailWithCompanyAndRoles(@Param("email") String email);

    @Query("SELECT DISTINCT u FROM User u " +
    	       "LEFT JOIN FETCH u.company " +
    	       "LEFT JOIN FETCH u.roles r " +
    	       "WHERE NOT EXISTS (SELECT r2 FROM u.roles r2 WHERE r2.roleName = 'SUPER_ADMIN')")
    	List<User> findAllExcludingSuperAdmin();
   
    
    @Query("SELECT DISTINCT u FROM User u " +
    	       "LEFT JOIN FETCH u.company " +
    	       "LEFT JOIN FETCH u.roles r " +
    	       "WHERE u.company.id = :companyId " +
    	       "AND r.roleName IN ('SALES_EXECUTIVE', 'SALES_MANAGER')")
    Page<User> findSalesUsersByCompanyId(@Param("companyId") Long companyId, Pageable pageable);
    
    @EntityGraph(attributePaths = {"roles", "permissions"})
    @Query("SELECT u FROM User u WHERE u.company.id = :companyId AND NOT EXISTS (SELECT r FROM u.roles r WHERE r.roleName = 'SUPER_ADMIN')")
    Page<User> findByCompanyId(@Param("companyId") Long companyId, Pageable pageable);
    
    @Query("SELECT DISTINCT u FROM User u " +
    	       "LEFT JOIN u.roles r " +
    	       "WHERE u.company.id = :companyId " +
    	       "AND (r.roleName NOT IN ('COMPANY_ADMIN', 'SUPER_ADMIN') OR r IS NULL)")
    	Page<User> findByCompanyIdExcludingAdmins(@Param("companyId") Long companyId, Pageable pageable);
}