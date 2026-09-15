package com.dollop.app.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.dollop.app.entity.Target;

public interface TargetRepository extends JpaRepository<Target,Long> {
	    Page<Target> findByCompanyId(Long companyId, Pageable pageable);
	    Page<Target> findByUserId(Long userId, Pageable pageable);
	    Optional<Target> findByUserIdAndTargetMonthAndTargetYear(Long userId, int month, int year);

	    @Query("SELECT t.user.id, t.targetAmount FROM Target t WHERE t.targetYear = :year AND t.targetMonth = :month")
	    List<Object[]> findTargetsForMonth(@Param("year") int year, @Param("month") int month);
}
