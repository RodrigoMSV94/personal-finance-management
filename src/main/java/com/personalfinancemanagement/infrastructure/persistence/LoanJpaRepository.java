package com.personalfinancemanagement.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface LoanJpaRepository extends JpaRepository<LoanJpaEntity, Long> {
    List<LoanJpaEntity> findByUserIdOrderByLoanDateDescIdDesc(long userId);

    Optional<LoanJpaEntity> findByIdAndUserId(long id, long userId);
}
