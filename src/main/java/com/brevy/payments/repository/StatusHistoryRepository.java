package com.brevy.payments.repository;

import com.brevy.payments.domain.StatusHistory;
import org.springframework.data.jpa.repository.*;
import org.springframework.stereotype.Repository;

/**
 * Spring Data JPA repository for the StatusHistory entity.
 */
@SuppressWarnings("unused")
@Repository
public interface StatusHistoryRepository extends JpaRepository<StatusHistory, Long> {}
