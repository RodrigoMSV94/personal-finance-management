package com.personalfinancemanagement.infrastructure.persistence;

import com.personalfinancemanagement.domain.movement.MovementType;
import com.personalfinancemanagement.domain.movement.ExpenseType;
import com.personalfinancemanagement.domain.movement.PaymentMethod;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public interface FinancialMovementJpaRepository extends JpaRepository<FinancialMovementJpaEntity, Long> {
    java.util.Optional<FinancialMovementJpaEntity> findByIdAndUserId(long id, long userId);

    @Query("""
        select m from FinancialMovementJpaEntity m
        where m.user.id = :userId
          and m.movementDate >= :from and m.movementDate < :until
          and (:type is null or m.movementType = :type)
        """)
    Page<FinancialMovementJpaEntity> findOwned(@Param("userId") long userId, @Param("from") LocalDate from,
                                               @Param("until") LocalDate until, @Param("type") MovementType type,
                                               Pageable pageable);

    @Query("""
        select coalesce(sum(m.amount), 0) from FinancialMovementJpaEntity m
        where m.user.id = :userId and m.movementType = :type
          and m.movementDate >= :from and m.movementDate < :until
        """)
    BigDecimal sumOwned(@Param("userId") long userId, @Param("type") MovementType type,
                        @Param("from") LocalDate from, @Param("until") LocalDate until);

    @Query("""
        select coalesce(sum(m.amount), 0) from FinancialMovementJpaEntity m
        where m.user.id = :userId and m.movementType = :type and m.paymentMethod = :paymentMethod
          and m.movementDate >= :from and m.movementDate < :until
        """)
    BigDecimal sumOwnedByPaymentMethod(@Param("userId") long userId, @Param("type") MovementType type,
                                       @Param("paymentMethod") PaymentMethod paymentMethod,
                                       @Param("from") LocalDate from, @Param("until") LocalDate until);

    @Query("""
        select coalesce(sum(m.amount), 0) from FinancialMovementJpaEntity m
        where m.user.id = :userId and m.movementType = com.personalfinancemanagement.domain.movement.MovementType.EXPENSE
          and m.expenseType = :classification
          and m.movementDate >= :from and m.movementDate < :until
        """)
    BigDecimal sumExpensesByClassification(@Param("userId") long userId, @Param("classification") ExpenseType classification,
                                          @Param("from") LocalDate from, @Param("until") LocalDate until);

    @Query("""
        select coalesce(sum(m.amount), 0) from FinancialMovementJpaEntity m
        where m.user.id = :userId and m.movementType = com.personalfinancemanagement.domain.movement.MovementType.EXPENSE
          and m.antExpense = true and m.movementDate >= :from and m.movementDate < :until
        """)
    BigDecimal sumAntExpenses(@Param("userId") long userId, @Param("from") LocalDate from, @Param("until") LocalDate until);

    @Query("""
        select coalesce(c.name, 'Sin categoría') as categoryName, coalesce(sum(m.amount), 0) as amount
        from FinancialMovementJpaEntity m left join m.category c
        where m.user.id = :userId and m.movementType = :type
          and m.movementDate >= :from and m.movementDate < :until
        group by c.name order by sum(m.amount) desc
        """)
    List<CategoryAggregate> aggregateByCategory(@Param("userId") long userId, @Param("type") MovementType type,
                                               @Param("from") LocalDate from, @Param("until") LocalDate until);

    @Query("""
        select count(m) from FinancialMovementJpaEntity m
        where m.user.id = :userId and m.movementDate >= :from and m.movementDate < :until
        """)
    long countOwned(@Param("userId") long userId, @Param("from") LocalDate from, @Param("until") LocalDate until);

    interface CategoryAggregate {
        String getCategoryName();
        BigDecimal getAmount();
    }
}
