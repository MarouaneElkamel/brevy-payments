package com.brevy.payments.repository;

import com.brevy.payments.domain.InstallmentPlan;
import org.springframework.data.jpa.repository.*;
import org.springframework.stereotype.Repository;

/**
 * Spring Data JPA repository for the InstallmentPlan entity.
 */
@SuppressWarnings("unused")
@Repository
public interface InstallmentPlanRepository extends JpaRepository<InstallmentPlan, Long> {}
